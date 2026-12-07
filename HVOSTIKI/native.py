"""Small Windows adapter. No hooks, clipboard reading, screenshots or networking."""
import ctypes as C
from ctypes import wintypes as W
import os
import threading
import time
import asyncio

IS_WINDOWS = os.name == 'nt'
if IS_WINDOWS:
    u = C.WinDLL('user32', use_last_error=True)
    k = C.WinDLL('kernel32', use_last_error=True)
    u.GetForegroundWindow.restype = W.HWND
    u.FindWindowW.argtypes = [W.LPCWSTR,W.LPCWSTR]; u.FindWindowW.restype = W.HWND
    u.GetWindowThreadProcessId.argtypes = [W.HWND,C.POINTER(W.DWORD)]
    u.GetClassNameW.argtypes = [W.HWND,W.LPWSTR,C.c_int]
    u.GetWindowRect.argtypes = [W.HWND,C.POINTER(W.RECT)]
    u.GetAsyncKeyState.argtypes = [C.c_int]; u.GetAsyncKeyState.restype = C.c_short
    u.GetClipboardSequenceNumber.restype = W.DWORD
    u.SetWindowPos.argtypes = [W.HWND,W.HWND,C.c_int,C.c_int,C.c_int,C.c_int,W.UINT]
    k.OpenProcess.argtypes = [W.DWORD,W.BOOL,W.DWORD]; k.OpenProcess.restype = W.HANDLE
    k.QueryFullProcessImageNameW.argtypes = [W.HANDLE,W.DWORD,W.LPWSTR,C.POINTER(W.DWORD)]
    k.CloseHandle.argtypes = [W.HANDLE]
    k.GetTickCount64.restype = C.c_ulonglong
    class LASTINPUTINFO(C.Structure):
        _fields_=[('cbSize',W.UINT),('dwTime',W.DWORD)]
    u.GetLastInputInfo.argtypes=[C.POINTER(LASTINPUTINFO)]

BROWSERS = {'chrome.exe','msedge.exe','firefox.exe','brave.exe','opera.exe','vivaldi.exe','arc.exe'}

def foreground():
    if not IS_WINDOWS: return 0,'',False
    hwnd=u.GetForegroundWindow(); pid=W.DWORD()
    u.GetWindowThreadProcessId(hwnd,C.byref(pid))
    b=C.create_unicode_buffer(256); u.GetClassNameW(hwnd,b,256)
    return hwnd,pid.value,b.value in ('Progman','WorkerW','Shell_TrayWnd')

def process_name(hwnd):
    if not IS_WINDOWS: return ''
    pid=W.DWORD(); u.GetWindowThreadProcessId(hwnd,C.byref(pid))
    handle=k.OpenProcess(0x1000,False,pid.value)
    if not handle: return ''
    try:
        b=C.create_unicode_buffer(32768); n=W.DWORD(len(b))
        return os.path.basename(b.value).lower() if not k.QueryFullProcessImageNameW(handle,0,b,C.byref(n)) else b.value.rsplit('\\',1)[-1].lower()
    finally: k.CloseHandle(handle)

def idle_seconds():
    if not IS_WINDOWS: return 0
    info=LASTINPUTINFO(); info.cbSize=C.sizeof(info)
    if not u.GetLastInputInfo(C.byref(info)): return 0
    return ((k.GetTickCount64() & 0xffffffff)-info.dwTime & 0xffffffff)/1000

def is_fullscreen(hwnd, bounds):
    if not IS_WINDOWS or not hwnd: return False
    r=W.RECT()
    if not u.GetWindowRect(hwnd,C.byref(r)): return False
    x,y,w,h=bounds
    return r.left <= x+1 and r.top <= y+1 and r.right >= x+w-1 and r.bottom >= y+h-1

def behind_windows(hwnd):
    if IS_WINDOWS:
        # Normal, non-topmost tool window, lowered without activation.
        u.SetWindowPos(int(hwnd),W.HWND(1),0,0,0,0,0x0001|0x0002|0x0010)

class Activity:
    def __init__(self):
        self.previous=set()
        self.clip=u.GetClipboardSequenceNumber() if IS_WINDOWS else 0
        self.last_browser=False

    def poll(self, keyboard=False, clipboard=False, browser=False):
        if not IS_WINDOWS: return None
        result=None
        # Only transient key categories are kept; no characters are translated or stored.
        if keyboard:
            keys=set(v for v in range(0x30,0x5B) if u.GetAsyncKeyState(v)&0x8000)
            keys.update(v for v in range(0x60,0x6A) if u.GetAsyncKeyState(v)&0x8000)
            fresh=keys-self.previous; self.previous=keys
            if any(0x30<=v<=0x39 or 0x60<=v<=0x69 for v in fresh): result='numbers'
            elif any(0x41<=v<=0x5A for v in fresh): result='typing'
        else: self.previous.clear()
        seq=u.GetClipboardSequenceNumber()
        if clipboard and seq!=self.clip and u.IsClipboardFormatAvailable(13): result='copy'
        self.clip=seq
        if browser:
            hwnd,_,_=foreground(); active=process_name(hwnd) in BROWSERS
            if active and not self.last_browser and result is None: result='browser'
            self.last_browser=active
        else: self.last_browser=False
        return result

class MediaStatus:
    """Optional Windows media session signal; no title, URL or audio is read."""
    def __init__(self):
        self.playing=False; self.available=False; self.enabled=False
        self.stop_event=threading.Event()
        self.thread=threading.Thread(target=self._run,daemon=True,name='media-status')
        self.thread.start()

    def _run(self):
        try:
            from winsdk.windows.media.control import GlobalSystemMediaTransportControlsSessionManager as Manager
            async def loop():
                manager=await Manager.request_async(); self.available=True
                while not self.stop_event.is_set():
                    if self.enabled:
                        session=manager.get_current_session()
                        # GlobalSystemMediaTransportControlsSessionPlaybackStatus.PLAYING == 4.
                        self.playing=bool(session and int(session.get_playback_info().playback_status)==4)
                    else: self.playing=False
                    await asyncio.sleep(1)
            asyncio.run(loop())
        except Exception:
            self.available=False; self.playing=False

    def close(self): self.stop_event.set()
