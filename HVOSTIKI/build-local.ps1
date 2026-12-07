$ErrorActionPreference = 'Stop'
py -3.11 -m venv .venv
if ($LASTEXITCODE -ne 0) { throw 'Install Python 3.11 x64 first.' }
$python = '.\.venv\Scripts\python.exe'
& $python -m pip install -r requirements-build.txt
if ($LASTEXITCODE -ne 0) { throw 'Dependencies failed' }
& $python -m pip install -r requirements-media.txt
if ($LASTEXITCODE -ne 0) { Write-Warning 'Optional media support unavailable; continuing.' }
& $python -m unittest discover -s tests -v
if ($LASTEXITCODE -ne 0) { throw 'Tests failed' }
& $python -m PyInstaller --clean --noconfirm Hvostiki.spec
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
Write-Host 'Ready: dist\Hvostiki.exe'
