#!/usr/bin/env python3
"""Compose eight original, seamless stereo themes with synthesized instruments.
No downloaded audio, commercial music, samples or voices. Needs numpy and ffmpeg.
Run from this file's repository tools folder to regenerate the bundled OGG assets.
"""
from pathlib import Path
import json, math, subprocess, tempfile, wave
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
# Development copy can also run before being placed in the repository.
if not (ROOT/'project').is_dir():
    ROOT = Path('/data/ostrova_znaniy_v10')
OUT = ROOT/'project/assets/audio/music'
SR = 32000
CONFIG = [
 ('menu', 'Искры на бумаге', 80, 60, 'celesta', [0,2,4,6,4,2,1,2], [0,3,5,4], 'Светлая музыкальная шкатулка и тёплые аккорды'),
 ('map', 'Небесные тропинки', 88, 62, 'harp', [0,1,4,2,5,4,2,1], [0,4,5,3], 'Воздушная арфа, мягкие колокольчики'),
 ('island_math', 'Шестерёнки и звёзды', 96, 65, 'marimba', [0,2,4,2,1,3,5,4], [0,5,1,4], 'Ровный пульс деревянной маримбы, пиццикато'),
 ('island_rus', 'Карандашные истории', 84, 67, 'piano', [4,2,1,0,2,3,2,0], [0,3,1,4], 'Мягкое фортепиано, неспешный напев'),
 ('island_world', 'Тропинка в листве', 76, 62, 'flute', [0,2,3,5,4,2,1,0], [0,5,3,4], 'Синтезированная флейта, арфа, лесная прозрачность'),
 ('island_eng', 'Паруса Hello', 104, 60, 'pluck', [0,4,2,1,0,2,5,4], [0,4,3,4], 'Лёгкие щипковые струны и спокойный морской ритм'),
 ('island_read', 'Фонарь сказочника', 68, 65, 'celesta', [4,3,2,0,1,2,4,2], [0,5,3,4], 'Тихая челеста и медленные тёплые подложки'),
 ('break', 'Облачный отдых', 60, 60, 'flute', [0,2,4,2,0,1,2,0], [0,3,5,4], 'Редкие мягкие ноты без ударных'),
]
SCALE = [0,2,4,5,7,9,11]

def degree(key, d):
    octave,index=divmod(d,7)
    return key+SCALE[index]+12*octave

def tone(midi,dur,kind,seed):
    n=max(8,int(SR*dur)); t=np.arange(n,dtype=np.float64)/SR
    f=440*2**((midi-69)/12); phase=2*np.pi*f*t
    if kind=='piano':
        sound=(np.sin(phase)+.32*np.sin(2*phase)*np.exp(-2*t)+.12*np.sin(3*phase)*np.exp(-4*t))
        env=(1-np.exp(-t/.012))*np.exp(-t/1.05)
    elif kind=='marimba':
        sound=np.sin(phase)+.22*np.sin(phase*4)*np.exp(-t*15)
        env=(1-np.exp(-t/.006))*np.exp(-t/.32)
    elif kind=='celesta':
        sound=np.sin(phase)+.18*np.sin(2*phase)*np.exp(-3*t)+.06*np.sin(3*phase)*np.exp(-5*t)
        env=(1-np.exp(-t/.008))*np.exp(-t/.8)
    elif kind in ('harp','pluck'):
        sound=np.sin(phase)+.25*np.sin(2*phase)+.10*np.sin(3*phase)
        env=(1-np.exp(-t/.01))*np.exp(-t/(.7 if kind=='harp' else .4))
    elif kind=='flute':
        vibrato=.013*np.sin(2*np.pi*4.3*t)*np.minimum(t/.5,1)
        sound=np.sin(phase+vibrato)+.10*np.sin(phase*2+vibrato)
        env=np.minimum(t/.12,1)*np.minimum((dur-t)/.20,1)*.65
    elif kind=='pad':
        sound=(np.sin(phase)+.28*np.sin(phase*1.001)+.08*np.sin(phase*2))/1.36
        env=np.sin(np.pi*np.minimum(t/dur,1))**1.3
    else:
        sound=np.sin(phase)+.06*np.sin(phase*2)
        env=(1-np.exp(-t/.025))*np.exp(-t/.65)
    # Every note ends smoothly; circular placement preserves tails across loop boundary.
    tail=np.minimum((dur-t)/min(.12,dur*.25),1)
    return (sound*env*np.maximum(tail,0)).astype(np.float32)

def compose(config):
    name,title,bpm,key,lead,motif,progression,desc=config
    beat=60/bpm; bars=16; duration=bars*4*beat; n=round(duration*SR)
    buf=np.zeros((n,2),dtype=np.float32)
    def add(midi,start,dur,kind,amp,pan=0):
        sig=tone(midi,dur,kind,midi)
        gains=np.array([math.cos((pan+1)*math.pi/4),math.sin((pan+1)*math.pi/4)],dtype=np.float32)
        ix=(np.arange(len(sig))+int(start*SR))%n
        buf[ix]+=sig[:,None]*(amp*gains)[None,:]
    for bar in range(bars):
        chord=progression[bar%4]; start=bar*4*beat
        # Voice-led warm pad and sparse bass; no harsh percussion or abrupt effects.
        for i,d in enumerate([chord,chord+2,chord+4,chord+6]):
            add(degree(key,d)-12,start,4*beat,'pad',.030 if name!='break' else .038,(-.45+i*.3))
        for b in [0,2]:
            add(degree(key,chord)-24,start+b*beat,1.65*beat,'bass',.065,0)
        # Broken chords have a different contour and register for every island.
        if name!='break':
            arps=[0,2,4,2,0,4,2,4]
            for k,d in enumerate(arps):
                if name=='island_read' and k%2: continue
                add(degree(key,chord+d),start+k*.5*beat,.9*beat,'harp',.035,(-.5 if k%2 else .5))
        # Four musical phrases; alternating space/answer notes instead of one copied tune.
        for k in range(8):
            if (k in [3,7] and bar%2==1) or (name=='break' and k not in [0,4]):continue
            if name=='island_read' and k in [1,3,5,7]:continue
            d=motif[(k+(2 if bar//4==2 else 0))%8]
            d += [0,0,1,-1][bar%4]
            if bar%4==3 and k==6: d=0
            octave=12 if lead in ['celesta','marimba'] else 0
            midi=degree(key,d)+octave
            length=(1.0 if k in [2,6] else .65)*beat
            add(midi,start+k*.5*beat,length+(.5 if lead=='celesta' else .15),lead,.11 if name!='break' else .075,math.sin(k*.7)*.25)
        # Occasional quiet response high in the stereo field.
        if bar%4==3 and name not in ['break','island_read']:
            add(degree(key,7),start+3.5*beat,1.4*beat,'celesta',.035,.45)
    # Circular stereo echo keeps a seamless, non-silent loop join.
    dry=buf.copy()
    for delay,gain in [(beat*.375,.13),(beat*.75,.08),(beat*1.5,.04)]:
        buf+=np.roll(dry[:,::-1],int(delay*SR),axis=0)*gain
    rms=float(np.sqrt(np.mean(buf**2)));peak=float(np.max(np.abs(buf)))
    gain=min(.085/max(rms,1e-8),.68/max(peak,1e-8));buf*=gain
    OUT.mkdir(parents=True,exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav',delete=False) as tmp: tmpname=tmp.name
    with wave.open(tmpname,'wb') as w:
        w.setnchannels(2);w.setsampwidth(2);w.setframerate(SR);w.writeframes((np.clip(buf,-1,1)*32767).astype('<i2').tobytes())
    out=OUT/(name+'.ogg')
    subprocess.run(['ffmpeg','-v','error','-y','-i',tmpname,'-c:a','libvorbis','-q:a','4','-metadata','title='+title,'-metadata','comment=Original procedural composition for Ostrova Znaniy v10',str(out)],check=True)
    Path(tmpname).unlink()
    decoded=subprocess.check_output(['ffmpeg','-v','error','-i',str(out),'-f','f32le','-acodec','pcm_f32le','-'])
    data=np.frombuffer(decoded,dtype='<f4').reshape(-1,2)
    report=dict(file=name+'.ogg',title=title,bpm=bpm,duration_seconds=round(len(data)/SR,3),instrument=lead,description=desc,channels=2,sample_rate=SR,
                peak_dbfs=round(20*np.log10(max(float(np.max(np.abs(data))),1e-9)),2),rms_dbfs=round(20*np.log10(max(float(np.sqrt(np.mean(data**2))),1e-9)),2),
                loop_boundary_jump=float(np.max(np.abs(data[0]-data[-1]))),bytes=out.stat().st_size)
    assert np.isfinite(data).all() and np.max(np.abs(data))<.99
    assert len(data)>SR*30
    print(json.dumps(report,ensure_ascii=False),flush=True)
    return report

if __name__=='__main__':
    import shutil
    reports=[compose(c) for c in CONFIG]
    # Backward-compatible fallback for old screens/profile data.
    shutil.copyfile(OUT/'island_math.ogg',OUT/'lesson.ogg')
    (ROOT/'docs/music-v10.json').write_text(json.dumps({'generation':'Original deterministic procedural synthesis; no third-party samples; not human-recorded instruments.','listening_review':'Not performed in this environment. Decode, level and loop-boundary checks only.','tracks':reports},ensure_ascii=False,indent=2)+'\n')
