using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Interop;
using System.Windows.Media;
using System.Windows.Media.Effects;
using System.Windows.Media.Imaging;
using System.Windows.Threading;

namespace PcDoctor
{
    internal sealed class DesktopGame : Window
    {
        private enum Stage { Escape, Catch, BasketBounce, Aim, Victory }

        private const int CatchGoal = 12;
        private const int AimGoal = 20;
        private const double HudHeight = 70;
        private readonly Canvas field = new Canvas { ClipToBounds = true };
        private readonly TextBlock score = Theme.Text("", 18, Brushes.White, true);
        private readonly TextBlock instructions = Theme.Text("", 13, Brushes.White);
        private readonly Random random = new Random();
        private readonly List<Monster> monsters = new List<Monster>();
        private readonly List<Burst> bursts = new List<Burst>();
        private readonly DispatcherTimer timer = new DispatcherTimer();
        private readonly Stopwatch clock = new Stopwatch();
        private readonly Art art;
        private readonly Image basket;
        private readonly Image pointer;
        private readonly Image basketCue;
        private readonly GameSounds sounds = new GameSounds();
        private readonly Point escape;
        private readonly ScaleTransform grip = new ScaleTransform();
        private readonly TranslateTransform bounce = new TranslateTransform();
        private readonly Effect targetGlow = new DropShadowEffect
        {
            Color = Colors.Gold, ShadowDepth = 0, BlurRadius = 17, Opacity = 1
        };

        private Stage stage;
        private Monster held;
        private Monster highlighted;
        private Vector grabOffset;
        private Rect basketOpening;
        private double previousTime;
        private double victoryTime;
        private double transitionTime;
        private int released;
        private int caught;
        private int hits;
        private bool started;

        internal bool Won { get; private set; }
        internal bool ReturnFocus { get; private set; }

        internal DesktopGame(Art art, System.Drawing.Rectangle workArea, Point escape)
        {
            this.art = art;
            this.escape = escape;
            Title = "PC DOCTOR";
            Icon = Art.Load("app");
            WindowStartupLocation = WindowStartupLocation.Manual;
            WindowStyle = WindowStyle.None;
            ResizeMode = ResizeMode.NoResize;
            AllowsTransparency = true;
            Background = Brushes.Transparent;
            Topmost = true;
            ShowInTaskbar = true;
            Focusable = true;
            FontFamily = new FontFamily("Segoe UI");
            UseLayoutRounding = true;
            ForceCursor = true;
            ReturnFocus = true;

            // A nonzero alpha lets the layered window receive input between sprites.
            field.Background = new SolidColorBrush(Color.FromArgb(1, 0, 0, 0));
            Content = field;

            basket = CreateImage(art.Basket, 174, 127, 10);
            basket.RenderTransform = bounce;
            basket.Visibility = Visibility.Hidden;
            basketCue = CreateImage(art.Basket, 174, 127, 9);
            basketCue.Effect = new DropShadowEffect
            {
                Color = Colors.Chartreuse, ShadowDepth = 0, BlurRadius = 32, Opacity = 1
            };
            basketCue.Visibility = Visibility.Hidden;
            pointer = CreateImage(art.Tongs, 112, 93, 40);
            pointer.RenderTransformOrigin = new Point(0.14, 0.33);
            pointer.RenderTransform = grip;
            pointer.Visibility = Visibility.Hidden;
            AddHud();

            SourceInitialized += (sender, args) => SetWindowPos(new WindowInteropHelper(this).Handle,
                IntPtr.Zero, workArea.X, workArea.Y, workArea.Width, workArea.Height, 0x14);
            Loaded += Start;
            PreviewKeyDown += HandleKey;
            Deactivated += (sender, args) =>
            {
                if (started)
                {
                    ReturnFocus = false;
                    Close();
                }
            };
            Closing += (sender, args) => started = false;
            Closed += (sender, args) =>
            {
                timer.Stop();
                if (field.IsMouseCaptured)
                    field.ReleaseMouseCapture();
                sounds.Dispose();
            };
            field.MouseMove += (sender, args) => UpdatePointer(args.GetPosition(field));
            field.MouseLeave += (sender, args) =>
            {
                if (held == null)
                    pointer.Visibility = Visibility.Hidden;
                Highlight(null);
            };
            field.MouseLeftButtonDown += Press;
            field.MouseLeftButtonUp += Release;
            field.LostMouseCapture += (sender, args) => DropHeld();
            timer.Interval = TimeSpan.FromMilliseconds(16);
            timer.Tick += Tick;
        }

        [DllImport("user32.dll")]
        private static extern bool SetWindowPos(IntPtr window, IntPtr after, int x, int y,
            int width, int height, uint flags);

        private void AddHud()
        {
            var text = new StackPanel();
            text.Children.Add(score);
            text.Children.Add(instructions);
            var quit = Theme.Button("Выйти · Esc", false);
            quit.MinHeight = 30;
            quit.Height = 30;
            quit.Padding = new Thickness(6, 2, 6, 2);
            quit.Width = 91;
            quit.FontSize = 12;
            quit.Margin = new Thickness(15, 2, 0, 0);
            quit.Click += (sender, args) => Close();
            var row = new StackPanel { Orientation = Orientation.Horizontal };
            row.Children.Add(text);
            row.Children.Add(quit);
            var hud = new Border
            {
                Background = Theme.Navy,
                Padding = new Thickness(15, 7, 12, 8),
                CornerRadius = new CornerRadius(10),
                Child = row
            };

            Canvas.SetRight(hud, 14);
            Canvas.SetTop(hud, 10);
            Panel.SetZIndex(hud, 30);
            field.Children.Add(hud);
        }

        private void Start(object sender, RoutedEventArgs args)
        {
            double basketX = Math.Max(0, field.ActualWidth - basket.Width - 25);
            double basketY = Math.Max(HudHeight, field.ActualHeight - basket.Height - 17);
            Place(basket, basketX, basketY);
            Place(basketCue, basketX, basketY);
            basketOpening = new Rect(basketX + 10, basketY + 3, basket.Width - 20, basket.Height * 0.7);
            SpawnNext(field.PointFromScreen(escape), false);
            UpdateScore();
            Focus();
            UpdatePointer(Mouse.GetPosition(field));
            started = true;
            clock.Start();
            timer.Start();
        }

        private Image CreateImage(BitmapSource source, double width, double height, int layer)
        {
            var image = new Image
            {
                Source = source,
                Width = width,
                Height = height,
                Stretch = Stretch.Fill,
                IsHitTestVisible = false
            };
            RenderOptions.SetBitmapScalingMode(image, BitmapScalingMode.HighQuality);
            Panel.SetZIndex(image, layer);
            field.Children.Add(image);
            return image;
        }

        private void SpawnNext(Point origin, bool secondWave)
        {
            double size = Math.Max(40, Math.Min(88, field.ActualWidth / 13));
            int kind = released % art.Monsters.Length;
            var sprite = art.Monsters[kind];
            double height = size * sprite.PixelHeight / sprite.PixelWidth;
            var image = CreateImage(sprite, size, height, 5);
            double maxX = Math.Max(0, field.ActualWidth - size);
            double maxY = Math.Max(0, field.ActualHeight - height);
            double x = Clamp(origin.X, 0, maxX);
            double y = Clamp(origin.Y, Math.Min(HudHeight, maxY), maxY);
            double angle = released * 2.39996 + random.NextDouble() * 0.4;
            var velocity = new Vector(Math.Cos(angle), Math.Sin(angle)) * (secondWave ? 200 : 125);
            if (secondWave)
                velocity.Y = -Math.Abs(velocity.Y) - 105;
            var monster = new Monster(image, new Point(x, y), velocity, kind, clock.Elapsed.TotalSeconds);
            monsters.Add(monster);
            released++;
            Place(image, x, y);
        }

        private void Tick(object sender, EventArgs args)
        {
            double now = clock.Elapsed.TotalSeconds;
            double seconds = Math.Min(0.05, now - previousTime);
            previousTime = now;
            AdvanceStage(now);

            foreach (var monster in monsters)
            {
                if (monster != held)
                    Move(monster, seconds, now);
            }

            if (stage == Stage.Catch && held == null && field.IsMouseOver)
                Highlight(TargetAt(Mouse.GetPosition(field)));
            for (int index = bursts.Count - 1; index >= 0; index--)
            {
                var burst = bursts[index];
                double remaining = (burst.EndTime - now) / 0.27;
                if (remaining > 0)
                    burst.Image.Opacity = Math.Min(1, remaining * 1.7);
                else
                {
                    field.Children.Remove(burst.Image);
                    bursts.RemoveAt(index);
                }
            }

            if (stage == Stage.Victory && now >= victoryTime)
            {
                Won = true;
                Close();
            }
        }

        private void AdvanceStage(double now)
        {
            if (stage == Stage.Escape)
            {
                if (now < 0.45)
                    return;

                stage = Stage.Catch;
                Cursor = Cursors.None;
                basket.Visibility = Visibility.Visible;
                UpdatePointer(Mouse.GetPosition(field));
                UpdateScore();
            }

            if (stage == Stage.Catch && released < CatchGoal && now >= released * 0.07 + 0.45)
                SpawnNext(field.PointFromScreen(escape), false);

            if (stage == Stage.BasketBounce)
            {
                double progress = Math.Min(1, (now - transitionTime) / 0.66);
                bounce.Y = -42 * Math.Abs(Math.Sin(progress * 2 * Math.PI)) * (1 - progress);
                if (progress < 1)
                    return;

                stage = Stage.Aim;
                transitionTime = now;
                released = 0;
                pointer.Source = art.Crosshair;
                pointer.Width = pointer.Height = 52;
                UpdatePointer(Mouse.GetPosition(field));
                UpdateScore();
            }

            if (stage == Stage.Aim && released < AimGoal && now >= transitionTime + released * 0.045)
            {
                SpawnNext(new Point(basketOpening.X + 40, basketOpening.Y - 31), true);
                if (released == AimGoal)
                    basket.Visibility = Visibility.Hidden;
            }
        }

        private void Move(Monster monster, double seconds, double now)
        {
            Vector v = monster.Velocity;
            double age = now - monster.SpawnedAt;
            double speed = 1;
            if (stage == Stage.Escape)
                speed = 0;
            if (stage == Stage.Aim)
            {
                switch (monster.Kind)
                {
                    case 0: speed = age % 0.83 < 0.22 ? 1.65 : 0.62; break;
                    case 1: v = Turn(v, Math.Sin(age * 8) * seconds * 5); break;
                    case 2: speed = age % 1.25 < 0.36 && age > 0.46 ? 0 : 1.28; break;
                    case 3: v = Turn(v, seconds * 0.78); break;
                }
                if (age < 0.29)
                    speed = Math.Max(1.28, speed);
            }
            Point p = monster.Position + v * (seconds * speed);
            double maxX = Math.Max(0, field.ActualWidth - monster.Image.Width);
            double maxY = Math.Max(0, field.ActualHeight - monster.Image.Height);
            double minY = Math.Min(HudHeight, maxY);
            if (p.X <= 0 || p.X >= maxX)
                v.X = p.X <= 0 ? Math.Abs(v.X) : -Math.Abs(v.X);
            if (p.Y <= minY || p.Y >= maxY)
                v.Y = p.Y <= minY ? Math.Abs(v.Y) : -Math.Abs(v.Y);

            monster.Velocity = v;
            monster.Position = new Point(Clamp(p.X, 0, maxX), Clamp(p.Y, minY, maxY));
            Place(monster.Image, monster.Position.X, monster.Position.Y);
        }

        private static Vector Turn(Vector vector, double angle)
        {
            double cos = Math.Cos(angle);
            double sin = Math.Sin(angle);
            return new Vector(vector.X * cos - vector.Y * sin, vector.X * sin + vector.Y * cos);
        }

        private void Press(object sender, MouseButtonEventArgs args)
        {
            if ((stage != Stage.Catch && stage != Stage.Aim) || held != null)
                return;

            Point location = args.GetPosition(field);
            Monster target = TargetAt(location);

            if (stage == Stage.Aim)
            {
                Pop(location, target);
                return;
            }

            if (target != null && field.CaptureMouse())
            {
                held = target;
                Highlight(target);
                sounds.Play(GameSound.Grab);
                grabOffset = target.Position - location;
                Panel.SetZIndex(target.Image, 20);
                UpdatePointer(location);
            }
        }

        private Monster TargetAt(Point location)
        {
            for (int index = monsters.Count - 1; index >= 0; index--)
                if (monsters[index].Contains(location))
                    return monsters[index];

            return null;
        }

        private void Highlight(Monster target)
        {
            if (target == highlighted)
                return;

            if (highlighted != null)
                highlighted.Image.Effect = null;
            highlighted = target;
            if (target != null)
                target.Image.Effect = targetGlow;
        }

        private void Release(object sender, MouseButtonEventArgs args)
        {
            if (held == null)
                return;

            Point location = args.GetPosition(field);
            Monster target = held;
            DropHeld();
            field.ReleaseMouseCapture();
            Collect(target, location);
        }

        private void Collect(Monster target, Point location)
        {
            if (!basketOpening.Contains(location))
                return;

            Remove(target);
            caught++;
            sounds.Play(GameSound.Basket);
            if (caught == CatchGoal)
            {
                stage = Stage.BasketBounce;
                transitionTime = clock.Elapsed.TotalSeconds;
            }

            UpdateScore();
        }

        private void DropHeld()
        {
            if (held == null)
                return;

            Panel.SetZIndex(held.Image, 5);
            held = null;
            grip.ScaleY = 1;
            basketCue.Visibility = Visibility.Hidden;
            Highlight(null);
        }

        private void Pop(Point point, Monster target)
        {
            if (target == null)
                return;

            Remove(target);
            sounds.Play(GameSound.Pop);
            var effect = CreateImage(art.Pop, 92, 86, 25);
            Place(effect, point.X - effect.Width / 2, point.Y - effect.Height / 2);
            bursts.Add(new Burst(effect, clock.Elapsed.TotalSeconds + 0.27));
            hits++;
            UpdateScore();
            if (hits == AimGoal)
            {
                stage = Stage.Victory;
                victoryTime = clock.Elapsed.TotalSeconds + 0.42;
            }
        }

        private void Remove(Monster monster)
        {
            field.Children.Remove(monster.Image);
            monsters.Remove(monster);
        }

        private void UpdatePointer(Point position)
        {
            bool inside = new Rect(0, 0, field.ActualWidth, field.ActualHeight).Contains(position);
            pointer.Visibility = stage != Stage.Escape && (inside || held != null)
                ? Visibility.Visible : Visibility.Hidden;
            bool tongs = stage == Stage.Catch || stage == Stage.BasketBounce;
            double anchorX = tongs ? 0.14 : 0.5;
            double anchorY = tongs ? 0.33 : 0.5;
            Place(pointer, position.X - pointer.Width * anchorX, position.Y - pointer.Height * anchorY);
            if (held != null)
            {
                grip.ScaleY = 0.57;
                basketCue.Visibility = basketOpening.Contains(position) ? Visibility.Visible : Visibility.Hidden;
                held.Position = position + grabOffset;
                Place(held.Image, held.Position.X, held.Position.Y);
            }
        }

        private void UpdateScore()
        {
            if (stage == Stage.Escape || stage == Stage.BasketBounce)
            {
                score.Text = stage == Stage.Escape ? "Монстрики разбегаются!" : "Корзина прыгает!";
                instructions.Text = "";
                return;
            }
            bool catching = stage == Stage.Catch;
            score.Text = catching ? "Поймано " + caught + " / " + CatchGoal : "Попадания " + hits + " / " + AimGoal;
            instructions.Text = catching ? "Перетащите монстриков в корзину" : "Щёлкайте по монстрикам";
        }

        private void HandleKey(object sender, KeyEventArgs args)
        {
            if (args.Key == Key.Escape)
            {
                args.Handled = true;
                Close();
            }
        }

        private static void Place(UIElement element, double x, double y)
        {
            Canvas.SetLeft(element, x);
            Canvas.SetTop(element, y);
        }

        private static double Clamp(double value, double minimum, double maximum)
        {
            return Math.Max(minimum, Math.Min(maximum, value));
        }

        private sealed class Monster
        {
            internal readonly Image Image;
            internal Point Position;
            internal Vector Velocity;
            internal readonly int Kind;
            internal readonly double SpawnedAt;

            internal Monster(Image image, Point position, Vector velocity, int kind, double spawnedAt)
            {
                Image = image;
                Position = position;
                Velocity = velocity;
                Kind = kind;
                SpawnedAt = spawnedAt;
            }

            internal bool Contains(Point point)
            {
                return new Rect(Position, new Size(Image.Width, Image.Height)).Contains(point);
            }
        }

        private sealed class Burst
        {
            internal readonly Image Image;
            internal readonly double EndTime;

            internal Burst(Image image, double endTime)
            {
                Image = image;
                EndTime = endTime;
            }
        }
    }
}
