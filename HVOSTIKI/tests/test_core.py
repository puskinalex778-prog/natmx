import math
from pathlib import Path
import unittest
from core import Motion, ReactionPolicy, POSES, bulb_intensity

class MotionTests(unittest.TestCase):
    def test_throw_lands(self):
        m=Motion(x=100,y=100); m.release(400,-600)
        for _ in range(1000): m.step(1/60,1200,600)
        self.assertFalse(m.airborne); self.assertAlmostEqual(m.y,600)
    def test_velocity_is_clamped(self):
        m=Motion(); m.release(999999,-999999)
        self.assertEqual((m.vx,m.vy),(1500,-1500))
    def test_edges(self):
        m=Motion(x=2,y=2);m.release(-1500,-1500)
        for _ in range(100):
            m.step(1/30,700,500)
            self.assertGreaterEqual(m.x,0); self.assertLessEqual(m.x,700)
            self.assertGreaterEqual(m.y,0); self.assertLessEqual(m.y,500)
    def test_tiny_screen(self):
        m=Motion(x=200,y=200);m.release(10,10);m.step(.03,0,0)
        self.assertEqual((m.x,m.y),(0,0))
    def test_large_dt_is_bounded(self):
        m=Motion(x=100,y=100);m.release(100,0);m.step(500,800,600)
        self.assertLessEqual(m.x,104.001)

class ReactionTests(unittest.TestCase):
    def test_short_reaction(self):
        p=ReactionPolicy();self.assertTrue(p.trigger('typing',100))
        self.assertEqual(p.current(101),'typing');self.assertIsNone(p.current(103))
    def test_cooldown(self):
        p=ReactionPolicy(25);p.trigger('typing',100)
        self.assertFalse(p.trigger('copy',110));self.assertTrue(p.trigger('copy',125))
    def test_force_preview(self):
        p=ReactionPolicy();p.trigger('typing',100)
        self.assertTrue(p.trigger('video',101,True));self.assertEqual(p.current(102),'video')
    def test_bulb_range(self):
        for mode in ('steady','breath','wave','twinkle'):
            for i in range(40):
                for t in (0,.2,3,10,200):
                    a=bulb_intensity(mode,t,i);self.assertGreaterEqual(a,0);self.assertLessEqual(a,1)
    def test_wave_is_sequential(self):
        self.assertNotEqual(bulb_intensity('wave',1,1),bulb_intensity('wave',1,2))

class ArtTests(unittest.TestCase):
    def test_all_rgba_assets(self):
        from PIL import Image
        base=Path(__file__).resolve().parents[1]/'assets'
        for species in ('fox','cat'):
            for pose in POSES:
                with self.subTest(species=species,pose=pose):
                    im=Image.open(base/species/(pose+'.png'))
                    self.assertEqual(im.mode,'RGBA');self.assertEqual(im.size,(384,384))
                    self.assertEqual(im.getchannel('A').getextrema()[0],0)
                    self.assertGreater(im.getchannel('A').getextrema()[1],240)
    def test_icon(self):
        from PIL import Image
        with Image.open(Path(__file__).resolve().parents[1]/'assets/app.ico') as icon:
            self.assertEqual(icon.format,'ICO')

if __name__=='__main__':unittest.main()
