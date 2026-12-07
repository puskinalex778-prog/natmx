"""Platform-independent motion and reaction policy. Never handles typed text."""
from dataclasses import dataclass
import math

POSES = ('idle','walk','sleep','held','throw','land','typing','copy','numbers','browser','video','winter')
REACTIONS = {'typing':2.4,'copy':1.8,'numbers':2.2,'browser':2.6,'video':3.0,'land':0.6}

@dataclass
class Motion:
    x: float = 300
    y: float = 300
    vx: float = 0
    vy: float = 0
    airborne: bool = False

    def step(self, dt, width, floor):
        dt = min(max(dt, 0), 0.04)
        landed = False
        if self.airborne:
            self.vy += 1500 * dt
            self.x += self.vx * dt
            self.y += self.vy * dt
            if self.x < 0:
                self.x = 0; self.vx = abs(self.vx) * .45
            if self.x > width:
                self.x = width; self.vx = -abs(self.vx) * .45
            if self.y < 0:
                self.y = 0; self.vy = abs(self.vy) * .3
            if self.y >= floor:
                self.y = floor
                if self.vy > 240:
                    self.vy = -self.vy * .22; self.vx *= .6
                else:
                    self.vx = self.vy = 0; self.airborne = False; landed = True
        self.x = min(max(self.x,0),max(0,width))
        self.y = min(max(self.y,0),max(0,floor))
        return landed

    def release(self, vx, vy):
        self.vx = min(max(vx,-1500),1500)
        self.vy = min(max(vy,-1500),1500)
        self.airborne = True

class ReactionPolicy:
    def __init__(self, cooldown=25):
        self.cooldown = cooldown
        self.pose = 'idle'
        self.until = 0.0
        self.next_allowed = 0.0

    def trigger(self, pose, now, force=False):
        if not force and now < self.next_allowed:
            return False
        self.pose = pose
        self.until = now + REACTIONS.get(pose,2.0)
        self.next_allowed = now + self.cooldown
        return True

    def current(self, now):
        return self.pose if now < self.until else None

def bulb_intensity(mode, t, index):
    if mode == 'steady': return .82
    if mode == 'breath': return .35 + .65 * (.5 + .5 * math.sin(t*1.4))
    if mode == 'wave': return .18 + .82 * (.5 + .5 * math.sin(t*2.2-index*.65))**2
    return .35 + .65 * (.5 + .5 * math.sin(t*(.7+(index%5)*.13)+index*2.4))
