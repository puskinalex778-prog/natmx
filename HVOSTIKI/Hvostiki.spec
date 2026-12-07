# -*- mode: python ; coding: utf-8 -*-
from pathlib import Path
import importlib.util
from PyInstaller.utils.hooks import collect_submodules
root = Path(SPECPATH)
hidden = collect_submodules('winsdk') if importlib.util.find_spec('winsdk') else []
a = Analysis([str(root/'app.py')], pathex=[str(root)], binaries=[],
    datas=[(str(root/'assets'), 'assets')], hiddenimports=hidden,
    hookspath=[], hooksconfig={}, runtime_hooks=[], excludes=['tkinter','PyQt5','PyQt6'])
pyz = PYZ(a.pure)
exe = EXE(pyz, a.scripts, a.binaries, a.datas, [], name='Hvostiki',
    debug=False, bootloader_ignore_signals=False, strip=False, upx=False,
    console=False, icon=str(root/'assets'/'app.ico'), uac_admin=False)
