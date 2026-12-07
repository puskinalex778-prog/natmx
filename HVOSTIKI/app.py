"""Хвостики — Windows desktop companions. Python 3.11 / PySide6."""
from __future__ import annotations
import json
import logging
import math
import os
from pathlib import Path
import random
import sys
import time
from collections import deque

from PySide6.QtCore import Qt, QTimer, QPointF, QRectF
from PySide6.QtGui import (QAction, QColor, QCursor, QIcon, QPainter, QPainterPath,
                          QPen, QPixmap, QRadialGradient, QRegion)
from PySide6.QtWidgets import (QApplication, QWidget, QSystemTrayIcon, QMenu,
    QVBoxLayout, QHBoxLayout, QLabel, QPushButton, QComboBox, QCheckBox,
    QSpinBox, QSlider, QTabWidget, QFormLayout, QMessageBox, QGroupBox)
from PySide6.QtNetwork import QLocalServer, QLocalSocket

from core import Motion, ReactionPolicy, POSES, bulb_intensity
import native

ROOT=Path(getattr(sys,'_MEIPASS',Path(__file__).resolve().parent))
DATA=Path(os.environ.get('LOCALAPPDATA',str(Path.home())))/'Hvostiki'
DEFAULTS=dict(pet='fox',size=190,topmost=False,holiday=False,mode='breath',
              brightness=65,snow=False,keyboard=False,clipboard=False,browser=True,
              media=True,fullscreen=True,cooldown=25,monitor=0,reduced_motion=False)
LABELS={'idle':'Отдыхаю','walk':'Гуляю','sleep':'Сплю','held':'В воздухе!',
        'throw':'Лечу!','land':'Приземление','typing':'Тоже печатаю',
        'copy':'Копирую!','numbers':'Считаю','browser':'Исследую интернет',
        'video':'Киносеанс','winter':'С праздником!'}

class Settings:
    def __init__(self):
        self.data=DEFAULTS.copy(); self.first_run=not (DATA/'settings.json').exists()
        try:
            loaded=json.loads((DATA/'settings.json').read_text('utf-8'))
            for key,default in DEFAULTS.items():
                val=loaded.get(key,default)
                if type(val) is type(default): self.data[key]=val
        except (OSError,ValueError,TypeError): pass
        self.data['pet']=self.data['pet'] if self.data['pet'] in ('fox','cat') else 'fox'
        self.data['mode']=self.data['mode'] if self.data['mode'] in ('steady','breath','wave','twinkle') else 'breath'
        for key,lo,hi in [('size',100,300),('brightness',10,100),('cooldown',5,120),('monitor',0,20)]:
            self.data[key]=max(lo,min(hi,self.data[key]))
    def __getitem__(self,key): return self.data[key]
    def save(self):
        try:
            DATA.mkdir(parents=True,exist_ok=True)
            temporary=DATA/'settings.tmp'
            temporary.write_text(json.dumps(self.data,ensure_ascii=False,indent=2),'utf-8')
            temporary.replace(DATA/'settings.json')
        except OSError: logging.exception('Could not save settings')

class Pet(QWidget):
    def __init__(self,controller):
        super().__init__(); self.c=controller
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground)
        self.setAttribute(Qt.WidgetAttribute.WA_ShowWithoutActivating)
        self.setWindowTitle('Хвостики · питомец')
        self.images={p:{pose:QPixmap(str(ROOT/'assets'/p/(pose+'.png'))) for pose in POSES} for p in ('fox','cat')}
        if any(pm.isNull() for images in self.images.values() for pm in images.values()):
            raise RuntimeError('Не найдены PNG питомцев в папке assets.')
        self.motion=Motion(); self.policy=ReactionPolicy(controller.s['cooldown'])
        self.dragging=False; self.samples=deque(maxlen=7); self.pose='idle'
        self.walk_until=0.; self.walk_dir=1; self.next_walk=time.monotonic()+12
        self.canvas=QPixmap(); self.rotation=0.; self.configure()
        rect=self.c.area(); self.motion.x=rect.width()*.65
        self.motion.y=rect.height()-self.height(); self.render_pet(time.monotonic())

    def configure(self):
        was=self.isVisible()
        flags=(Qt.WindowType.Tool|Qt.WindowType.FramelessWindowHint|
               Qt.WindowType.WindowDoesNotAcceptFocus|Qt.WindowType.NoDropShadowWindowHint)
        if self.c.s['topmost']: flags|=Qt.WindowType.WindowStaysOnTopHint
        self.setWindowFlags(flags); self.setFixedSize(self.c.s['size'],self.c.s['size'])
        self.policy.cooldown=self.c.s['cooldown']
        if was: self.show()

    def react(self,pose,force=False):
        if self.dragging or self.motion.airborne or self.c.paused: return
        self.policy.trigger(pose,time.monotonic(),force)

    def advance(self,now,dt):
        a=self.c.area(); maxx=max(0,a.width()-self.width()); floor=max(0,a.height()-self.height())
        if self.dragging: self.pose='held'
        elif self.motion.airborne:
            if self.motion.step(dt,maxx,floor): self.policy.trigger('land',now,True)
            self.pose='throw' if self.motion.airborne else 'land'
        else:
            self.motion.y=floor
            active=self.policy.current(now)
            if active: self.pose=active
            elif native.idle_seconds()>150: self.pose='sleep'
            elif now<self.walk_until:
                self.pose='walk'; self.motion.x+=self.walk_dir*28*dt
                if self.motion.x<0 or self.motion.x>maxx: self.walk_dir*=-1
            elif now>=self.next_walk and not self.c.s['reduced_motion']:
                self.walk_until=now+random.uniform(2,4); self.next_walk=now+random.uniform(20,40)
                self.walk_dir=random.choice((-1,1)); self.pose='walk'
            else: self.pose='winter' if self.c.s['holiday'] else 'idle'
            self.motion.x=max(0,min(maxx,self.motion.x))
        self.move(a.x()+round(self.motion.x),a.y()+round(self.motion.y))
        self.render_pet(now)

    def render_pet(self,now):
        pm=QPixmap(self.size()); pm.fill(Qt.GlobalColor.transparent)
        p=QPainter(pm); p.setRenderHint(QPainter.RenderHint.SmoothPixmapTransform)
        p.setRenderHint(QPainter.RenderHint.Antialiasing)
        side=self.width(); p.translate(side/2,side/2)
        reduced=self.c.s['reduced_motion']
        if self.pose=='held' and not reduced: p.rotate(math.sin(now*5)*5)
        if self.pose=='throw' and not reduced:
            p.rotate(max(-28,min(28,self.motion.vx/35)))
        bob=0 if reduced or self.pose in ('sleep','throw','land') else math.sin(now*(9 if self.pose in ('typing','walk') else 2.3))*(2 if self.pose in ('typing','walk') else .6)
        if self.pose=='walk' and self.walk_dir<0: p.scale(-1,1)
        p.drawPixmap(QRectF(-side/2,-side/2+bob,side,side),self.images[self.c.s['pet']][self.pose],QRectF(0,0,384,384))
        p.end(); self.canvas=pm
        # Transparent pixels do not intercept desktop clicks.
        self.setMask(QRegion(pm.mask())); self.setToolTip(LABELS[self.pose]); self.update()

    def paintEvent(self,event):
        p=QPainter(self); p.drawPixmap(0,0,self.canvas)

    def mousePressEvent(self,event):
        if event.button()==Qt.MouseButton.LeftButton:
            self.dragging=True; self.motion.airborne=False
            self.offset=event.globalPosition()-QPointF(self.pos())
            self.samples.clear(); self.samples.append((time.monotonic(),event.globalPosition()))
            self.grabMouse(); event.accept()
        elif event.button()==Qt.MouseButton.RightButton:
            self.c.context_menu().exec(event.globalPosition().toPoint())

    def mouseMoveEvent(self,event):
        if not self.dragging: return
        pos=event.globalPosition()-self.offset; a=self.c.area()
        self.motion.x=max(0,min(a.width()-self.width(),pos.x()-a.x()))
        self.motion.y=max(0,min(a.height()-self.height(),pos.y()-a.y()))
        self.samples.append((time.monotonic(),event.globalPosition()))
        self.move(a.x()+int(self.motion.x),a.y()+int(self.motion.y))

    def mouseReleaseEvent(self,event):
        if not self.dragging or event.button()!=Qt.MouseButton.LeftButton: return
        self.dragging=False; self.releaseMouse()
        now=time.monotonic(); end=event.globalPosition(); recent=[s for s in self.samples if now-s[0]<.14]
        vx=vy=0
        if recent:
            dt=max(.016,now-recent[0][0]); delta=end-recent[0][1]; vx=delta.x()/dt; vy=delta.y()/dt
        self.motion.release(vx,vy)
        # Pausing never strands a grabbed pet.
        if self.c.paused: self.motion.y=self.c.area().height()-self.height(); self.motion.airborne=False

    def mouseDoubleClickEvent(self,event):
        self.react('idle',True)

class Decorations(QWidget):
    def __init__(self,controller):
        super().__init__(); self.c=controller; self.origin=time.monotonic()
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground)
        self.setAttribute(Qt.WidgetAttribute.WA_ShowWithoutActivating)
        self.setWindowTitle('Хвостики · гирлянды'); self.configure()

    def configure(self):
        flags=(Qt.WindowType.Tool|Qt.WindowType.FramelessWindowHint|Qt.WindowType.WindowDoesNotAcceptFocus|
               Qt.WindowType.WindowTransparentForInput|Qt.WindowType.NoDropShadowWindowHint)
        if self.c.s['topmost']: flags|=Qt.WindowType.WindowStaysOnTopHint
        self.setWindowFlags(flags)
        self.setGeometry(self.c.screen().geometry())

    def paintEvent(self,event):
        p=QPainter(self); p.setRenderHint(QPainter.RenderHint.Antialiasing)
        w,h=self.width(),self.height(); t=time.monotonic()-self.origin
        if self.c.s['reduced_motion']: t=0
        bulbs=[]; wire=QColor('#435a50'); cable=QPainterPath(); cable.moveTo(12,20)
        count=max(4,int((w-24)/72))
        step=(w-24)/count
        for i in range(count):
            x=12+i*step; cable.quadTo(x+step/2,56,x+step,20)
            bulbs.append((x+step/2,38,i))
        p.setPen(QPen(wire,2)); p.drawPath(cable)
        for side in (18,w-18):
            path=QPainterPath(); path.moveTo(side,18)
            for j in range(max(0,int((h-50)/90))):
                y=28+j*90; direction=1 if side<50 else -1
                path.quadTo(side+direction*12,y+45,side,y+90)
                bulbs.append((side+direction*6,y+45,len(bulbs)))
            p.drawPath(path)
        mode='steady' if self.c.s['reduced_motion'] else self.c.s['mode']
        for x,y,index in bulbs:
            strength=bulb_intensity(mode,t,index)*self.c.s['brightness']/100
            color=QColor(255,197,96) if mode in ('steady','breath') else [QColor('#f5c56c'),QColor('#ed766c'),QColor('#88bc9a')][index%3]
            glow=QRadialGradient(QPointF(x,y+7),24)
            c=QColor(color); c.setAlphaF(strength*.55); glow.setColorAt(0,c)
            c=QColor(color); c.setAlpha(0); glow.setColorAt(1,c)
            p.setPen(Qt.PenStyle.NoPen); p.setBrush(glow); p.drawEllipse(QPointF(x,y+7),24,24)
            p.setBrush(QColor('#546051')); p.drawRoundedRect(QRectF(x-3,y-2,6,6),1,1)
            body=QColor(color); body.setAlphaF(.35+.65*strength); p.setBrush(body)
            p.drawEllipse(QRectF(x-4,y+2,8,12))
            p.setBrush(QColor(255,249,225,int(235*strength))); p.drawEllipse(QRectF(x-1.7,y+4,3.4,6))
        if self.c.s['snow']:
            p.setPen(Qt.PenStyle.NoPen)
            for i in range(40):
                x=(i*163.7+math.sin(t*.5+i)*17)%w
                y=(i*89+t*(12+i%8))%h
                p.setBrush(QColor(241,247,255,80+(i%3)*35)); r=1+i%3; p.drawEllipse(QPointF(x,y),r,r)
        p.end()

class Panel(QWidget):
    def __init__(self,controller):
        super().__init__(); self.c=controller; self.controls={}
        self.setWindowTitle('Хвостики · настройки'); self.resize(640,680); self.setMinimumSize(590,640)
        self.setWindowIcon(QIcon(str(ROOT/'assets/app.ico')))
        self.setStyleSheet('''QWidget { background: #f9f8f7; color: #2c2c2b; font-family: "Segoe UI"; font-size: 14px; }
        QLabel#title {font-size: 30px; font-weight: 700;} QLabel#sub {color:#655f58;}
        QTabWidget::pane {border:1px solid #ddd9d3; border-radius:8px; background:#fff;}
        QTabBar::tab {padding:12px 14px;} QTabBar::tab:selected {color:#1769aa; background:#e5f2fc;}
        QPushButton {background:#fff;border:1px solid #cec9c2;border-radius:6px;padding:10px 14px;min-height:20px;}
        QPushButton:hover {background:#e5f2fc;} QPushButton#primary {background:#2783de;color:white;border:none;}
        QComboBox,QSpinBox {background:white;border:1px solid #cec9c2;border-radius:5px;padding:7px;min-height:22px;}
        QCheckBox {spacing:10px;min-height:32px;} QCheckBox::indicator {width:19px;height:19px;}
        QGroupBox {border:1px solid #ddd9d3;border-radius:8px;margin-top:12px;padding:16px;}
        QGroupBox::title {subcontrol-origin:margin;left:12px;padding:0 4px;}''')
        layout=QVBoxLayout(self); layout.setContentsMargins(24,20,24,20); layout.setSpacing(14)
        title=QLabel('Хвостики'); title.setObjectName('title'); layout.addWidget(title)
        subtitle=QLabel('Маленькая компания для большого рабочего дня.'); subtitle.setObjectName('sub'); layout.addWidget(subtitle)
        tabs=QTabWidget(); layout.addWidget(tabs,1)
        general=QWidget(); form=QFormLayout(general); form.setSpacing(12)
        form.addRow('Питомец',self.combo('pet',[('Лисёнок','fox'),('Кот','cat')]))
        spin=QSpinBox(); spin.setRange(100,300); spin.setSuffix(' px'); spin.setValue(controller.s['size']); self.controls['size']=spin
        form.addRow('Размер',spin)
        form.addRow('Монитор',self.combo('monitor',[(s.name()+' · '+str(i+1),i) for i,s in enumerate(QApplication.screens())]))
        form.addRow(self.check('topmost','Показывать поверх окон (по умолчанию выключено)'))
        form.addRow(self.check('fullscreen','Скрывать при полноэкранных приложениях'))
        form.addRow(self.check('reduced_motion','Меньше движения: без покачивания и прогулок'))
        note=QLabel('Обычный режим: питомец виден на рабочем столе.\nПри переходе в приложение он скрывается, а не перекрывает его.\nДля компании во время работы включите «Поверх окон».'); note.setWordWrap(True); form.addRow(note)
        tabs.addTab(general,'Питомец')
        reactions=QWidget(); rf=QFormLayout(reactions); rf.setSpacing(10)
        for key,text in [('keyboard','Реагировать на печать и ввод цифр'),('clipboard','Реагировать на копирование текста'),('browser','Реагировать на переход в браузер'),('media','Реагировать на воспроизведение медиа')]: rf.addRow(self.check(key,text))
        spin=QSpinBox(); spin.setRange(5,120); spin.setSuffix(' сек.'); spin.setValue(controller.s['cooldown']); self.controls['cooldown']=spin; rf.addRow('Пауза между реакциями',spin)
        privacy=QLabel('Печать и буфер обмена выключены до вашего согласия.\nПриложение различает только категории нажатий и факт\nобновления текстового буфера. Текст, пароли и содержимое\nбуфера не читает и не сохраняет. Сетевых запросов нет.\n\nВидео: используется системный статус медиа Windows.\nОн доступен не везде и не отличает видео от музыки.'); privacy.setWordWrap(True); rf.addRow(privacy)
        demos=QHBoxLayout()
        for text,pose in [('Печать','typing'),('Копия','copy'),('Цифры','numbers')]:
            b=QPushButton(text); b.clicked.connect(lambda checked=False,p=pose:self.c.demo(p)); demos.addWidget(b)
        rf.addRow('Проверить анимации',demos); tabs.addTab(reactions,'Реакции')
        winter=QWidget(); wf=QFormLayout(winter); wf.setSpacing(12)
        wf.addRow(self.check('holiday','Включить новогодние гирлянды'))
        wf.addRow('Режим',self.combo('mode',[('Постоянный тёплый свет','steady'),('Мягкое дыхание','breath'),('Бегущая волна','wave'),('Тихое мерцание','twinkle')]))
        slider=QSlider(Qt.Orientation.Horizontal); slider.setRange(10,100); slider.setValue(controller.s['brightness']); self.controls['brightness']=slider; wf.addRow('Яркость',slider)
        wf.addRow(self.check('snow','Лёгкий снег'))
        info=QLabel('Каждая лампочка светится отдельно. Провода неподвижны.\nУкрашения не перехватывают клики.\nГирлянды используют тот же режим видимости, что и питомец.'); info.setWordWrap(True); wf.addRow(info)
        tabs.addTab(winter,'Новый год')
        about=QWidget(); al=QVBoxLayout(about)
        text=QLabel('Хвостики · версия 0.1.0\n\nЗажмите питомца левой кнопкой — переносите.\nОтпустите с размахом — бросьте.\nПравая кнопка — меню.\n\nРеакции длятся 2–3 секунды. Это ключевые позы\nс процедурным движением, не покадровая анимация.\n\nНастройки хранятся в %LOCALAPPDATA%\\Hvostiki.\nЗакрытие этого окна оставляет питомца в трее.\nПолный выход — через значок в трее.\n\nУправление размещением окон и медиастатус\nнуждаются в проверке на вашей версии Windows.'); text.setWordWrap(True); al.addWidget(text); al.addStretch(); tabs.addTab(about,'О проекте')
        self.status=QLabel(''); self.status.setWordWrap(True); layout.addWidget(self.status)
        buttons=QHBoxLayout(); reset=QPushButton('Вернуть питомца'); reset.clicked.connect(controller.reset_pet); buttons.addWidget(reset)
        buttons.addStretch(); apply=QPushButton('Применить'); apply.setObjectName('primary'); apply.clicked.connect(self.apply); buttons.addWidget(apply)
        close=QPushButton('Скрыть настройки'); close.clicked.connect(self.hide); buttons.addWidget(close); layout.addLayout(buttons)

    def combo(self,key,items):
        box=QComboBox()
        for label,value in items: box.addItem(label,value)
        index=box.findData(self.c.s[key]); box.setCurrentIndex(max(0,index)); self.controls[key]=box; return box
    def check(self,key,label):
        box=QCheckBox(label); box.setChecked(self.c.s[key]); self.controls[key]=box; return box
    def apply(self):
        for key,control in self.controls.items():
            self.c.s.data[key]=control.isChecked() if isinstance(control,QCheckBox) else control.currentData() if isinstance(control,QComboBox) else control.value()
        self.c.s.save(); self.c.apply()
        self.status.setText('Сохранено. Реакции видны в режиме «Поверх окон» или после возврата на рабочий стол.')
    def closeEvent(self,event): self.hide(); event.ignore()

class Controller:
    def __init__(self,app):
        self.app=app; self.s=Settings(); self.paused=False; self.manually_hidden=False
        self.activity=native.Activity(); self.media=native.MediaStatus(); self.was_playing=False
        self.pet=Pet(self); self.decor=Decorations(self); self.panel=Panel(self)
        self.tray=QSystemTrayIcon(QIcon(str(ROOT/'assets/app.ico')),app)
        self.tray.setToolTip('Хвостики · правый клик — меню')
        self.refresh_tray_menu()
        self.tray.activated.connect(lambda reason:self.open_panel() if reason==QSystemTrayIcon.ActivationReason.DoubleClick else None)
        self.tray.show(); self.last=time.monotonic(); self.next_context=0; self.hidden_by_context=False
        self.last_z=0; self.last_poll=0
        self.timer=QTimer(); self.timer.setInterval(33); self.timer.timeout.connect(self.tick)
        app.screenAdded.connect(lambda *_:self.apply()); app.screenRemoved.connect(lambda *_:self.apply())
        app.aboutToQuit.connect(self.cleanup); self.apply(); self.timer.start()
        if self.s.first_run: self.open_panel()

    def refresh_tray_menu(self):
        old=getattr(self,'tray_menu',None)
        self.tray_menu=self.context_menu()
        self.tray.setContextMenu(self.tray_menu)
        if old is not None: old.deleteLater()

    def screen(self):
        screens=QApplication.screens(); return screens[min(self.s['monitor'],len(screens)-1)]
    def area(self): return self.screen().availableGeometry()
    def apply(self):
        self.media.enabled=self.s['media']; self.pet.configure(); self.decor.configure()
        self.next_context=0; self.tick(); self.refresh_tray_menu()
    def open_panel(self): self.panel.show(); self.panel.raise_(); self.panel.activateWindow()
    def reset_pet(self):
        self.pet.motion=Motion(x=self.area().width()*.6,y=self.area().height()-self.pet.height())
        self.manually_hidden=False; self.paused=False; self.next_context=0
    def toggle_pause(self):
        self.paused=not self.paused; self.timer.setInterval(200 if self.paused else 33)
        self.refresh_tray_menu()
    def toggle_hidden(self):
        self.manually_hidden=not self.manually_hidden; self.next_context=0
        self.refresh_tray_menu()
    def demo(self,pose):
        self.pet.react(pose,True)
        self.panel.status.setText('Поза выбрана. Сверните настройки, чтобы увидеть питомца на рабочем столе.')
        # Preview lasts long enough to close settings; never forces topmost.
        self.pet.policy.until=time.monotonic()+6
    def context_menu(self):
        menu=QMenu()
        def action(text,callback):
            a=QAction(text,menu); a.triggered.connect(callback); menu.addAction(a); return a
        action('Настройки…',self.open_panel)
        action('Выбрать Лисёнка',lambda:self.choose_pet('fox')); action('Выбрать Кота',lambda:self.choose_pet('cat'))
        menu.addSeparator()
        action('Возобновить' if self.paused else 'Пауза',self.toggle_pause)
        action('Показать всё' if self.manually_hidden else 'Скрыть всё',self.toggle_hidden)
        action('Вернуть питомца',self.reset_pet); menu.addSeparator()
        action('Выход',self.app.quit); return menu
    def choose_pet(self,pet):
        self.s.data['pet']=pet; self.s.save(); self.panel.controls['pet'].setCurrentIndex(0 if pet=='fox' else 1)
    def tick(self):
        now=time.monotonic(); dt=min(.04,now-self.last); self.last=now
        if now>=self.next_context:
            hwnd,pid,desktop=native.foreground(); own=pid==os.getpid()
            bounds=self.screen().geometry(); full=native.is_fullscreen(hwnd,(bounds.x(),bounds.y(),bounds.width(),bounds.height()))
            # Fail-safe desktop mode: never floats above another active app.
            self.hidden_by_context=(not self.s['topmost'] and not desktop and not own) or (self.s['fullscreen'] and full and not desktop and not own)
            self.next_context=now+.4
        visible=not self.manually_hidden and not self.hidden_by_context
        if visible!=self.pet.isVisible(): self.pet.setVisible(visible)
        deco_visible=visible and self.s['holiday']
        if deco_visible!=self.decor.isVisible(): self.decor.setVisible(deco_visible)
        if now-self.last_z>1 and not self.s['topmost'] and not self.pet.dragging:
            native.behind_windows(self.decor.winId()); native.behind_windows(self.pet.winId()); self.last_z=now
        if not self.paused:
            self.pet.advance(now,dt)
            if self.decor.isVisible(): self.decor.update()
            if now-self.last_poll>=.025:
                _,pid,_=native.foreground()
                event=self.activity.poll(keyboard=self.s['keyboard'] and pid!=os.getpid(),clipboard=self.s['clipboard'],browser=self.s['browser'])
                if event: self.pet.react(event)
                playing=self.media.playing
                if playing and not self.was_playing and self.s['media']: self.pet.react('video')
                self.was_playing=playing; self.last_poll=now
    def cleanup(self):
        self.timer.stop(); self.media.close(); self.tray.hide(); self.s.save()

def main():
    DATA.mkdir(parents=True,exist_ok=True)
    logging.basicConfig(filename=str(DATA/'app.log'),level=logging.WARNING,
        format='%(asctime)s %(levelname)s %(message)s')
    app=QApplication(sys.argv); app.setApplicationName('Hvostiki'); app.setQuitOnLastWindowClosed(False)
    app.setWindowIcon(QIcon(str(ROOT/'assets/app.ico')))
    if '--smoke-test' in sys.argv:
        index=sys.argv.index('--smoke-test')
        output=Path(sys.argv[index+1] if len(sys.argv)>index+1 else 'smoke-previews')
        output.mkdir(parents=True,exist_ok=True)
        controller=Controller(app); controller.timer.stop(); controller.panel.hide()
        controller.s.data['reduced_motion']=True
        for species in ('fox','cat'):
            controller.s.data['pet']=species
            for pose in POSES:
                controller.pet.pose=pose; controller.pet.render_pet(0)
                assert not controller.pet.canvas.isNull()
                assert controller.pet.canvas.save(str(output/(species+'-'+pose+'.png')))
        controller.panel.show(); app.processEvents()
        assert controller.panel.grab().save(str(output/'settings.png'))
        controller.s.data['holiday']=True
        controller.decor.show(); app.processEvents()
        assert controller.decor.grab().save(str(output/'garland.png'))
        controller.cleanup()
        (output/'smoke-ok.txt').write_text('Qt UI, 24 poses, decorations: OK',encoding='utf-8')
        return 0
    # User-scoped IPC prevents duplicate pets and duplicate input polling.
    name='Hvostiki-'+os.environ.get('USERNAME','local')
    probe=QLocalSocket(); probe.connectToServer(name)
    if probe.waitForConnected(200):
        probe.write(b'settings'); probe.flush(); probe.waitForBytesWritten(200); return 0
    server=QLocalServer(); QLocalServer.removeServer(name)
    if not server.listen(name):
        QMessageBox.critical(None,'Хвостики','Не удалось запустить локальный канал приложения.'); return 1
    controller=Controller(app)
    def incoming():
        while server.hasPendingConnections():
            socket=server.nextPendingConnection(); socket.close(); socket.deleteLater()
        controller.open_panel()
    server.newConnection.connect(incoming)
    def error_hook(kind,value,tb):
        logging.critical('Unhandled error',exc_info=(kind,value,tb))
        QMessageBox.critical(controller.panel,'Хвостики','Произошла ошибка. Подробности: %LOCALAPPDATA%\\Hvostiki\\app.log')
    sys.excepthook=error_hook
    return app.exec()

if __name__=='__main__':
    try: sys.exit(main())
    except Exception:
        DATA.mkdir(parents=True,exist_ok=True)
        logging.exception('Startup failure')
        if QApplication.instance(): QMessageBox.critical(None,'Хвостики','Ошибка запуска. Проверьте app.log в %LOCALAPPDATA%\\Hvostiki.')
        raise
