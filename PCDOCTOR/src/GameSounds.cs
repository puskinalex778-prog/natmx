using System;
using System.IO;
using System.Media;

namespace PcDoctor
{
    internal enum GameSound { Grab, Basket, Pop }

    internal sealed class GameSounds : IDisposable
    {
        private readonly SoundPlayer[] clips =
        {
            MakeClip(0.055, 980, 420, 0.18, 0.30),
            MakeClip(0.14, 169, 70, 0.21, 0.13),
            MakeClip(0.095, 730, 190, 0.23, 0.16)
        };

        internal void Play(GameSound sound)
        {
            try
            {
                clips[(int)sound].Play();
            }
            catch (InvalidOperationException)
            {
                // The game remains playable if Windows cannot start audio.
            }
        }

        public void Dispose()
        {
            foreach (var clip in clips)
            {
                clip.Stream.Dispose();
                clip.Dispose();
            }
        }

        private static SoundPlayer MakeClip(double length, double start, double end, double volume, double texture)
        {
            const int rate = 22050;
            int count = (int)(length * rate);
            var source = new MemoryStream();
            using (var wave = new BinaryWriter(source, System.Text.Encoding.ASCII, true))
            {
                wave.Write(0x46464952); // RIFF
                wave.Write(36 + 2 * count);
                wave.Write(0x45564157); // WAVE
                wave.Write(0x20746d66); // fmt
                wave.Write(16);
                wave.Write((short)1); // PCM
                wave.Write((short)1);
                wave.Write(rate);
                wave.Write(rate * 2);
                wave.Write((short)2);
                wave.Write((short)16);
                wave.Write(0x61746164); // data
                wave.Write(2 * count);

                var noise = new Random(2749);
                double phase = 0;
                for (int index = 0; index < count; index++)
                {
                    double progress = (double)index / count;
                    double envelope = Math.Min(1, index / 30.0) * Math.Pow(1 - progress, 2.4);
                    phase += 2 * Math.PI * (start + (end - start) * progress) / rate;
                    double sample = (1 - texture) * Math.Sin(phase) + texture * (2 * noise.NextDouble() - 1);
                    wave.Write((short)(short.MaxValue * sample * volume * envelope));
                }
            }
            source.Position = 0;
            var clip = new SoundPlayer(source);
            clip.Load();
            return clip;
        }
    }
}
