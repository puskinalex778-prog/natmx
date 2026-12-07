using System;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Windows;
using System.Windows.Automation;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Interop;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Media.Imaging;
using System.Windows.Threading;

namespace PcDoctor
{
    internal static class Program
    {
        [STAThread]
        private static void Main(string[] args)
        {
            var app = new Application();
            app.Resources.Add(typeof(Button), System.Windows.Markup.XamlReader.Parse(@"<Style xmlns='http://schemas.microsoft.com/winfx/2006/xaml/presentation' TargetType='{x:Type Button}' xmlns:x='http://schemas.microsoft.com/winfx/2006/xaml'>
<Setter Property='Template'><Setter.Value><ControlTemplate TargetType='{x:Type Button}'>
<Border x:Name='Chrome' Background='{TemplateBinding Background}' BorderBrush='{TemplateBinding BorderBrush}' BorderThickness='{TemplateBinding BorderThickness}' CornerRadius='7' Padding='{TemplateBinding Padding}'>
<ContentPresenter HorizontalAlignment='{TemplateBinding HorizontalContentAlignment}' VerticalAlignment='Center' RecognizesAccessKey='True'/></Border>
<ControlTemplate.Triggers>
<Trigger Property='IsMouseOver' Value='True'><Setter TargetName='Chrome' Property='Opacity' Value='0.88'/></Trigger>
<Trigger Property='IsKeyboardFocused' Value='True'><Setter TargetName='Chrome' Property='BorderBrush' Value='#182B49'/><Setter TargetName='Chrome' Property='BorderThickness' Value='2'/></Trigger>
<Trigger Property='IsPressed' Value='True'><Setter TargetName='Chrome' Property='Opacity' Value='0.72'/></Trigger>
<Trigger Property='IsEnabled' Value='False'><Setter TargetName='Chrome' Property='Opacity' Value='0.45'/></Trigger>
</ControlTemplate.Triggers></ControlTemplate></Setter.Value></Setter></Style>"));
            var window = new DoctorWindow();
            if (Array.IndexOf(args, "--smoke-test") >= 0)
            {
                window.Loaded += (sender, eventArgs) => window.Dispatcher.BeginInvoke(new Action(() => window.Close()));
            }
            app.Run(window);
        }
    }

    internal static class Theme
    {
        internal static readonly Brush Navy = Brush(0x18, 0x2B, 0x49);
        internal static readonly Brush Blue = Brush(0x24, 0x6B, 0xDB);
        internal static readonly Brush Gray = Brush(0x49, 0x5D, 0x76);
        internal static readonly Brush Pale = Brush(0xEC, 0xF4, 0xFF);
        internal static readonly Brush Green = Brush(0x1C, 0x80, 0x48);

        internal static SolidColorBrush Brush(byte red, byte green, byte blue)
        {
            var brush = new SolidColorBrush(Color.FromRgb(red, green, blue));
            brush.Freeze();
            return brush;
        }

        internal static TextBlock Text(string text, double size, Brush color, bool bold = false)
        {
            return new TextBlock
            {
                Text = text,
                FontSize = size,
                FontWeight = bold ? FontWeights.Bold : FontWeights.Normal,
                Foreground = color,
                TextWrapping = TextWrapping.Wrap
            };
        }

        internal static Button Button(string title, bool primary)
        {
            var button = new Button
            {
                Content = title,
                MinHeight = 44,
                Padding = new Thickness(18, 9, 18, 9),
                FontSize = 14,
                FontWeight = FontWeights.SemiBold,
                Foreground = primary ? Brushes.White : Navy,
                Background = primary ? Blue : Pale,
                BorderBrush = Brushes.Transparent,
                BorderThickness = new Thickness(1),
                Cursor = Cursors.Hand,
                HorizontalContentAlignment = HorizontalAlignment.Center
            };
            AutomationProperties.SetName(button, title);
            return button;
        }
    }

    internal sealed class Art
    {
        internal readonly BitmapSource[] Monsters =
        {
            Load("beetle"), Load("envelope"), Load("folder"), Load("virus")
        };
        internal readonly BitmapSource Basket = Load("basket");
        internal readonly BitmapSource Tongs = Load("tongs");
        internal readonly BitmapSource Crosshair = Load("crosshair");
        internal readonly BitmapSource Pop = Load("pop");

        internal static BitmapSource Load(string name)
        {
            using (Stream stream = typeof(Art).Assembly.GetManifestResourceStream("Art." + name + ".png"))
            {
                var image = new BitmapImage();
                image.BeginInit();
                image.CacheOption = BitmapCacheOption.OnLoad;
                image.StreamSource = stream;
                image.EndInit();
                image.Freeze();
                return image;
            }
        }
    }

    internal sealed class DoctorWindow : Window
    {
        private static readonly string[] Checks =
        {
            "Полная проверка ПК", "Проверка системных ошибок", "Анализ файловой системы",
            "Проверка быстродействия", "Проверка оперативной памяти", "Состояние накопителей",
            "Проверка автозагрузки", "Сетевое подключение", "Проверка служб Windows",
            "Проверка драйверов", "Проверка обновлений", "Временные файлы", "Параметры безопасности"
        };
        private static readonly string[] Details =
        {
            "", "Целостность компонентов Windows", "Структура файлов и папок",
            "Общая отзывчивость системы", "Доступность и использование памяти", "Состояние дисков и разделов",
            "Программы при запуске системы", "Параметры сети и подключения", "Основные системные службы",
            "Устройства и их программное обеспечение", "Параметры обновления Windows", "Кэш и временные данные приложений",
            "Основные параметры защиты"
        };
        private readonly StackPanel body = new StackPanel { Margin = new Thickness(32, 24, 32, 28) };
        private readonly Canvas animationLayer = new Canvas { IsHitTestVisible = false };
        private readonly DispatcherTimer timer = new DispatcherTimer();
        private readonly System.Diagnostics.Stopwatch scan = new System.Diagnostics.Stopwatch();
        private readonly ScrollViewer viewport = new ScrollViewer
        {
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled
        };
        private readonly TextBlock activity = Theme.Text("Готово к работе", 13, Theme.Gray);
        private Art art;
        private EventHandler scanTick;

        internal DoctorWindow()
        {
            Title = "PC DOCTOR";
            Icon = Art.Load("app");
            Width = Math.Min(1040, SystemParameters.WorkArea.Width);
            Height = Math.Min(820, SystemParameters.WorkArea.Height);
            MinWidth = Math.Min(760, Width);
            MinHeight = Math.Min(560, Height);
            WindowStartupLocation = WindowStartupLocation.CenterScreen;
            FontFamily = new FontFamily("Segoe UI");
            FontSize = 14;
            Background = Theme.Brush(0xF5, 0xF7, 0xFB);
            UseLayoutRounding = true;

            var layout = new DockPanel();
            var brand = new StackPanel { Orientation = Orientation.Horizontal };
            brand.Children.Add(new Image { Source = Art.Load("app"), Width = 42, Height = 42, Margin = new Thickness(0, 0, 14, 0) });
            var brandText = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
            brandText.Children.Add(Theme.Text("PC DOCTOR", 23, Theme.Navy, true));
            brandText.Children.Add(Theme.Text("Центр диагностики компьютера", 13, Theme.Gray));
            brand.Children.Add(brandText);
            var about = Theme.Button("О программе", false);
            about.HorizontalAlignment = HorizontalAlignment.Right;
            about.VerticalAlignment = VerticalAlignment.Center;
            about.Click += (sender, args) => ShowNotice("О программе", "PC DOCTOR 3.0\n\nУдобный интерфейс проверок компьютера.\n\nФайлы и настройки компьютера не изменяются.\n\nВыход из полноэкранного режима: Esc.", false);
            var headerGrid = new Grid();
            headerGrid.ColumnDefinitions.Add(new ColumnDefinition());
            headerGrid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            Grid.SetColumn(about, 1);
            headerGrid.Children.Add(brand); headerGrid.Children.Add(about);
            var header = new Border { Background = Brushes.White, BorderBrush = Theme.Brush(0xE2, 0xE7, 0xEF), BorderThickness = new Thickness(0, 0, 0, 1), Padding = new Thickness(32, 20, 32, 20), Child = headerGrid };
            DockPanel.SetDock(header, Dock.Top); layout.Children.Add(header);

            var footerGrid = new Grid();
            footerGrid.ColumnDefinitions.Add(new ColumnDefinition());
            footerGrid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            footerGrid.Children.Add(activity);
            var version = Theme.Text("PC DOCTOR  /  3.0", 12, Theme.Gray);
            Grid.SetColumn(version, 1); footerGrid.Children.Add(version);
            var footer = new Border { Background = Brushes.White, Padding = new Thickness(32, 14, 32, 14), BorderBrush = Theme.Brush(0xE2, 0xE7, 0xEF), BorderThickness = new Thickness(0, 1, 0, 0), Child = footerGrid };
            DockPanel.SetDock(footer, Dock.Bottom); layout.Children.Add(footer);
            viewport.Content = body; layout.Children.Add(viewport);
            var root = new Grid(); root.Children.Add(layout); root.Children.Add(animationLayer); Content = root;
            Loaded += (sender, args) => { art = new Art(); ShowMenu(); };
            Closed += (sender, args) => StopScan();
        }

        private Border Card(UIElement child)
        {
            return new Border { Background = Brushes.White, BorderBrush = Theme.Brush(0xE2, 0xE7, 0xEF), BorderThickness = new Thickness(1), CornerRadius = new CornerRadius(10), Padding = new Thickness(20), Child = child };
        }

        private void ShowMenu()
        {
            StopScan(); body.Children.Clear(); viewport.ScrollToTop(); activity.Text = "Готово к работе";
            body.Children.Add(Theme.Text("Обзор компьютера", 28, Theme.Navy, true));
            var subtitle = Theme.Text("Выберите отдельную проверку или запустите полную проверку ПК.", 14, Theme.Gray);
            subtitle.Margin = new Thickness(0, 6, 0, 22); body.Children.Add(subtitle);
            var heroText = new StackPanel();
            heroText.Children.Add(Theme.Text("Полная проверка ПК", 22, Brushes.White, true));
            var heroDetail = Theme.Text("Все основные проверки в одном запуске.", 14, Brushes.White);
            heroDetail.Margin = new Thickness(0, 8, 20, 18); heroText.Children.Add(heroDetail);
            var full = Theme.Button("Запустить полную проверку", false);
            full.HorizontalAlignment = HorizontalAlignment.Left;
            full.Click += (sender, args) => ShowScan(0); heroText.Children.Add(full);
            body.Children.Add(new Border { Background = Theme.Navy, CornerRadius = new CornerRadius(10), Padding = new Thickness(24), Child = heroText });
            var label = Theme.Text("Отдельные проверки", 19, Theme.Navy, true);
            label.Margin = new Thickness(0, 24, 0, 6); body.Children.Add(label);
            var note = Theme.Text("12 модулей · без изменения файлов и настроек", 13, Theme.Gray);
            note.Margin = new Thickness(0, 0, 0, 12); body.Children.Add(note);
            var cards = new Grid();
            cards.ColumnDefinitions.Add(new ColumnDefinition()); cards.ColumnDefinitions.Add(new ColumnDefinition());
            for (int row = 0; row < 6; row++) cards.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            for (int index = 1; index < Checks.Length; index++)
            {
                int check = index;
                var contents = new StackPanel();
                var title = Theme.Text(Checks[check], 16, Theme.Navy, true); contents.Children.Add(title);
                var detail = Theme.Text(Details[check], 13, Theme.Gray); detail.Margin = new Thickness(0, 5, 0, 14); contents.Children.Add(detail);
                var run = Theme.Button("Проверить", false); run.HorizontalAlignment = HorizontalAlignment.Left;
                run.Click += (sender, args) => ShowScan(check); contents.Children.Add(run);
                var card = Card(contents); card.Margin = new Thickness((index - 1) % 2 == 0 ? 0 : 6, 0, (index - 1) % 2 == 0 ? 6 : 0, 12);
                Grid.SetRow(card, (index - 1) / 2); Grid.SetColumn(card, (index - 1) % 2); cards.Children.Add(card);
            }
            body.Children.Add(cards);
        }

        private void ShowScan(int check)
        {
            StopScan(); body.Children.Clear(); viewport.ScrollToTop(); activity.Text = "Выполняется проверка";
            body.Children.Add(Theme.Text(Checks[check], 26, Theme.Navy, true));
            var note = Theme.Text("Пожалуйста, подождите. Файлы и настройки компьютера не изменяются.", 14, Theme.Gray);
            note.Margin = new Thickness(0, 10, 0, 16); body.Children.Add(note);
            var progress = new ProgressBar { Height = 10, Maximum = 100, Foreground = Theme.Blue, Background = Theme.Pale, BorderThickness = new Thickness(0), Margin = new Thickness(0, 16, 0, 8) };
            AutomationProperties.SetName(progress, "Ход проверки"); body.Children.Add(progress);
            var percentage = Theme.Text("0%", 14, Theme.Gray); body.Children.Add(percentage);
            AddAction("Отмена", ShowMenu);
            int duration = check == 0 ? 2600 : 1100;
            timer.Interval = TimeSpan.FromMilliseconds(30);
            scanTick = (sender, args) =>
            {
                int value = Math.Min(100, (int)(100 * scan.ElapsedMilliseconds / duration));
                progress.Value = value; percentage.Text = value + "%";
                if (value < 100) return;
                StopScan(); ShowResult(check);
            };
            timer.Tick += scanTick; scan.Restart(); timer.Start();
        }

        private void StopScan()
        {
            timer.Stop(); scan.Stop();
            if (scanTick != null) { timer.Tick -= scanTick; scanTick = null; }
        }

        private void ShowResult(int check)
        {
            activity.Text = "Проверка завершена";
            if (check == 0)
            {
                body.Children.Clear();
                body.Children.Add(Theme.Text("Полная проверка завершена", 26, Theme.Navy, true));
                var result = Theme.Text("Найдено 12 причин, по которым компьютер может работать медленно.", 20, Theme.Navy, true);
                result.Margin = new Thickness(0, 20, 0, 14); body.Children.Add(result);
                body.Children.Add(Theme.Text("Для продолжения нажмите «Исправить». Для выхода из полноэкранного режима нажмите Esc.", 14, Theme.Gray));
                AddAction("Вернуться к проверкам", ShowMenu);
                AddAction("Исправить", PlayEscape);
                return;
            }
            ShowMenu();
            activity.Text = "Последняя проверка: " + Checks[check];
            ShowNotice("Проверка завершена", Checks[check] + "\n\nПроблем не обнаружено.", true);
        }

        private void ShowNotice(string title, string message, bool success)
        {
            var dialog = new Window
            {
                Title = "PC DOCTOR — " + title, Owner = this, Icon = Icon,
                Width = Math.Min(480, SystemParameters.WorkArea.Width),
                MaxHeight = SystemParameters.WorkArea.Height,
                SizeToContent = SizeToContent.Height, ResizeMode = ResizeMode.NoResize,
                WindowStartupLocation = WindowStartupLocation.CenterOwner,
                Background = Brushes.White, FontFamily = FontFamily, ShowInTaskbar = false
            };
            var content = new StackPanel { Margin = new Thickness(28) };
            var mark = Theme.Text(success ? "✓  " + title : title, 22, success ? Theme.Green : Theme.Navy, true); content.Children.Add(mark);
            var text = Theme.Text(message, 15, Theme.Gray); text.Margin = new Thickness(0, 18, 0, 24); content.Children.Add(text);
            var ok = Theme.Button("ОК", true); ok.MinWidth = 110; ok.HorizontalAlignment = HorizontalAlignment.Right; ok.IsDefault = true; ok.IsCancel = true;
            ok.Click += (sender, args) => dialog.Close(); content.Children.Add(ok);
            dialog.Content = new ScrollViewer { Content = content, VerticalScrollBarVisibility = ScrollBarVisibility.Auto, HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
            dialog.Loaded += (sender, args) => ok.Focus(); dialog.ShowDialog();
        }

        private void AddAction(string label, Action action)
        {
            var button = Theme.Button(label, true); button.HorizontalAlignment = HorizontalAlignment.Left;
            button.Margin = new Thickness(0, 16, 0, 0);
            button.Click += (sender, args) => action(); body.Children.Add(button);
        }

        private void PlayEscape()
        {
            var button = (Button)body.Children[body.Children.Count - 1];
            button.IsEnabled = false;
            Point origin = button.TranslatePoint(new Point(button.ActualWidth / 2 - 27, 4), animationLayer);
            var bug = new Image { Source = art.Monsters[0], Width = 65, Height = 52 };
            Canvas.SetTop(bug, origin.Y - 9);
            animationLayer.Children.Add(bug);
            double edge = Math.Max(origin.X, animationLayer.ActualWidth - bug.Width);
            var crawl = new DoubleAnimationUsingKeyFrames();
            crawl.KeyFrames.Add(new LinearDoubleKeyFrame(origin.X, KeyTime.FromTimeSpan(TimeSpan.Zero)));
            crawl.KeyFrames.Add(new EasingDoubleKeyFrame(edge, KeyTime.FromTimeSpan(TimeSpan.FromMilliseconds(410)),
                new QuadraticEase { EasingMode = EasingMode.EaseOut }));
            crawl.KeyFrames.Add(new DiscreteDoubleKeyFrame(edge, KeyTime.FromTimeSpan(TimeSpan.FromMilliseconds(880))));
            crawl.Completed += (sender, args) =>
            {
                if (!IsVisible)
                    return;
                Point escape = animationLayer.PointToScreen(new Point(edge, origin.Y - 9));
                animationLayer.Children.Remove(bug);
                StartGame(escape);
            };
            bug.BeginAnimation(Canvas.LeftProperty, crawl);
        }

        private void StartGame(Point escape)
        {
            var monitor = System.Windows.Forms.Screen.FromHandle(new WindowInteropHelper(this).Handle);
            var overlay = new DesktopGame(art, monitor.WorkingArea, escape);
            Hide();
            var desktop = DesktopView.Open();
            overlay.Closed += (sender, args) =>
            {
                desktop.Dispose();
                if (overlay.Won)
                    ShowVictory();
                else
                    ShowMenu();

                ShowActivated = overlay.ReturnFocus;
                Show();
                if (overlay.ReturnFocus)
                    Activate();
                ShowActivated = true;
            };

            // Explorer processes the minimize request before the new window is shown.
            var reveal = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(250) };
            reveal.Tick += (sender, args) =>
            {
                reveal.Stop();
                try
                {
                    overlay.Show();
                    if (!overlay.Activate() && !overlay.IsActive)
                        overlay.Close();
                }
                catch
                {
                    desktop.Dispose();
                    ShowMenu();
                    Show();
                }
            };
            reveal.Start();
        }

        private void ShowVictory()
        {
            body.Children.Clear();
            body.Children.Add(Theme.Text("Компьютер свободен!", 27, Theme.Green, true));
            var detail = Theme.Text("Вы молодец! Вы справились!", 17, Theme.Navy);
            detail.Margin = new Thickness(0, 7, 0, 0);
            body.Children.Add(detail);
            AddAction("Готово", ShowMenu);
        }
    }

    internal sealed class DesktopView : IDisposable
    {
        private object shell;

        internal static DesktopView Open()
        {
            var view = new DesktopView();
            try
            {
                Type shellType = Type.GetTypeFromProgID("Shell.Application");
                if (shellType != null)
                {
                    view.shell = Activator.CreateInstance(shellType);
                    view.Invoke("MinimizeAll");
                }
            }
            catch (COMException)
            {
                view.Release();
            }
            catch (TargetInvocationException)
            {
                view.Release();
            }
            return view;
        }

        public void Dispose()
        {
            if (shell == null)
                return;

            try
            {
                Invoke("UndoMinimizeALL");
            }
            catch (COMException) { }
            catch (TargetInvocationException) { }
            finally
            {
                Release();
            }
        }

        private void Invoke(string method)
        {
            shell.GetType().InvokeMember(method, BindingFlags.InvokeMethod, null, shell, null);
        }

        private void Release()
        {
            if (shell != null)
            {
                Marshal.FinalReleaseComObject(shell);
                shell = null;
            }
        }
    }
}
