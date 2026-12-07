"""Смена! 2.1 — оболочка Windows. Общий интерфейс с Android, без облака."""
import json
import os
from pathlib import Path
import sys
import webview

ASSETS = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parents[1])) / 'app' / 'src' / 'main' / 'assets'
DATA = Path(os.environ.get('LOCALAPPDATA', str(Path.home()))) / 'Smena'
DATA.mkdir(parents=True, exist_ok=True)


class Api:
    def __init__(self):
        self.window = None

    def export_backup(self, raw):
        if not isinstance(raw, str) or len(raw.encode('utf-8')) > 1024 * 1024:
            raise ValueError('Копия слишком большая')
        json.loads(raw)
        result = self.window.create_file_dialog(webview.FileDialog.SAVE, save_filename='smena-backup.json', file_types=('JSON (*.json)',))
        if not result:
            return False
        path = result[0] if isinstance(result, (list, tuple)) else result
        Path(path).write_text(raw, encoding='utf-8')
        return True

    def export_document(self, content, name, mime):
        if mime not in ('text/csv', 'text/calendar') or len(content.encode('utf-8')) > 1024 * 1024:
            raise ValueError('Недопустимый файл')
        name = Path(name).name
        result = self.window.create_file_dialog(webview.FileDialog.SAVE, save_filename=name)
        if not result:
            return False
        path = result[0] if isinstance(result, (list, tuple)) else result
        Path(path).write_text(content, encoding='utf-8', newline='')
        return True

    def import_backup(self):
        result = self.window.create_file_dialog(webview.FileDialog.OPEN, allow_multiple=False, file_types=('JSON (*.json)',))
        if not result:
            return None
        path = Path(result[0] if isinstance(result, (list, tuple)) else result)
        if path.stat().st_size > 1024 * 1024:
            raise ValueError('Максимальный размер копии — 1 МБ')
        return path.read_text(encoding='utf-8-sig')


if __name__ == '__main__':
    # Один экземпляр: исключает конкурирующую запись профиля и занятый порт.
    lock = open(DATA / 'instance.lock', 'a+b')
    if sys.platform == 'win32':
        import msvcrt
        import ctypes
        if (DATA / 'instance.lock').stat().st_size == 0:
            lock.write(b'0')
            lock.flush()
        lock.seek(0)
        try:
            msvcrt.locking(lock.fileno(), msvcrt.LK_NBLCK, 1)
        except OSError:
            ctypes.windll.user32.MessageBoxW(0, 'Смена! уже запущена. Найди окно на панели задач.', 'Смена!', 64)
            sys.exit(0)
    api = Api()
    api.window = webview.create_window('Смена! 2.1', str(ASSETS / 'index.html'), js_api=api, width=1080, height=850, min_size=(380, 600), background_color='#f5f7fb', text_select=True)
    # Постоянный порт сохраняет origin localStorage между запусками.
    webview.start(gui='edgechromium' if sys.platform == 'win32' else None,
                  private_mode=False, storage_path=str(DATA / 'WebView'),
                  http_server=True, http_port=18764, debug=False)
