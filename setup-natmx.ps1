param(
    [string]$Repo = 'E:\MIXNotion',
    [string]$Zips = (Join-Path $env:USERPROFILE 'Downloads'),
    [string]$RemoteUrl = 'https://github.com/puskinalex778-prog/natmx.git',
    [switch]$NoPush
)
# Распаковывает SMENA, NESIDI, HVOSTIKI, PCDOCTOR в подпапки репозитория, кладёт для каждого
# свой workflow в .github\workflows и отправляет всё в репозиторий $RemoteUrl.
$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath (Join-Path $Repo '.git'))) { throw "Не найден git-репозиторий: $Repo" }
Set-Location -LiteralPath $Repo

$projects = @(
    @{ Folder = 'SMENA';    Pattern = 'SMENA-2.1*.zip' },
    @{ Folder = 'NESIDI';   Pattern = 'NESIDI-GitHub-Alina-1.3.0*.zip' },
    @{ Folder = 'HVOSTIKI'; Pattern = 'Hvostiki*.zip' },
    @{ Folder = 'PCDOCTOR'; Pattern = 'PC-DOCTOR*.zip' }
)

foreach ($p in $projects) {
    $zip = Get-ChildItem -LiteralPath $Zips -Filter $p.Pattern -File -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $zip) { throw "Не найден архив $($p.Pattern) в папке $Zips. Укажите свою папку: -Zips 'D:\путь'" }
    $p.Zip = $zip.FullName
}

foreach ($p in $projects) {
    $tmp = Join-Path $Repo '_unpack_tmp'
    if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Recurse -Force }
    Expand-Archive -LiteralPath $p.Zip -DestinationPath $tmp -Force
    $items = @(Get-ChildItem -LiteralPath $tmp -Force)
    if ($items.Count -eq 1 -and $items[0].PSIsContainer) { $root = $items[0].FullName } else { $root = $tmp }
    $target = Join-Path $Repo $p.Folder
    if (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Recurse -Force }
    Move-Item -LiteralPath $root -Destination $target
    if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Recurse -Force }
    $inner = Join-Path $target '.github'
    if (Test-Path -LiteralPath $inner) { Remove-Item -LiteralPath $inner -Recurse -Force }
    Write-Host ("Готово: " + $p.Folder + "  <-  " + (Split-Path $p.Zip -Leaf))
}

$utf8 = New-Object System.Text.UTF8Encoding $false

# ZIP-архивы не должны попасть в репозиторий, если лежат в его папке.
$ignore = Join-Path $Repo '.gitignore'
$ignoreText = ''
if (Test-Path -LiteralPath $ignore) { $ignoreText = [System.IO.File]::ReadAllText($ignore) }
if ($ignoreText -notmatch '(?m)^\*\.zip\s*$') {
    [System.IO.File]::AppendAllText($ignore, "`n*.zip`n", $utf8)
    Write-Host 'В .gitignore добавлено: *.zip'
}

# NESIDI: в Kotlin 2.2 блок kotlinOptions считается ошибкой, JVM 17 и так используется по умолчанию.
$gradle = Join-Path $Repo 'NESIDI\app\build.gradle.kts'
$text = [System.IO.File]::ReadAllText($gradle)
$fixed = [regex]::Replace($text, '(?m)^[ \t]*kotlinOptions \{ jvmTarget = "17" \}\r?\n', '')
if ($fixed -ne $text) {
    [System.IO.File]::WriteAllText($gradle, $fixed, $utf8)
    Write-Host 'NESIDI: убрана строка kotlinOptions из app\build.gradle.kts'
}

$wf = Join-Path $Repo '.github\workflows'
New-Item -ItemType Directory -Force -Path $wf | Out-Null

$yml_smena = @'
name: Build SMENA (APK and EXE)
on:
  push:
    branches: [main]
    paths:
      - 'SMENA/**'
      - '.github/workflows/build-smena.yml'
  workflow_dispatch:

permissions:
  contents: read

defaults:
  run:
    working-directory: SMENA

jobs:
  test:
    name: Calendar tests
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '22'
      - run: node --test tests/*.test.cjs
      - run: node --check app/src/main/assets/app.js
  android:
    name: Android APK
    needs: test
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: android-actions/setup-android@v3
      - name: Install Android SDK
        run: sdkmanager 'platforms;android-35' 'build-tools;35.0.0'
      - name: Restore debug signing key for repeatable updates
        uses: actions/cache@v4
        with:
          path: ~/.android/debug.keystore
          key: smena-debug-key-${{ github.repository_id }}
      - name: Build APK
        run: |
          chmod +x gradlew
          ./gradlew --no-daemon assembleDebug
      - name: Upload Android APK
        uses: actions/upload-artifact@v4
        with:
          name: Smena-Android-APK
          path: SMENA/app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
  windows:
    name: Windows EXE
    needs: test
    runs-on: windows-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: '3.11'
          cache: pip
          cache-dependency-path: SMENA/desktop/requirements.txt
      - name: Install build dependencies
        run: python -m pip install -r desktop/requirements.txt
      - name: Build Windows EXE
        run: python -m PyInstaller --noconfirm --clean --windowed --onedir --name Smena --icon desktop/smena.ico --collect-all webview --add-data "app/src/main/assets;app/src/main/assets" desktop/main.py
      - name: Upload Windows application
        uses: actions/upload-artifact@v4
        with:
          name: Smena-Windows-EXE
          path: SMENA/dist/Smena/
          if-no-files-found: error
'@
[System.IO.File]::WriteAllText((Join-Path $wf 'build-smena.yml'), $yml_smena, $utf8)

$yml_nesidi = @'
name: Build NESIDI (Android)
on:
  push:
    branches: [main]
    paths:
      - 'NESIDI/**'
      - '.github/workflows/build-nesidi.yml'
  workflow_dispatch:

permissions:
  contents: read

concurrency:
  group: nesidi-${{ github.ref }}
  cancel-in-progress: true

defaults:
  run:
    working-directory: NESIDI

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 35
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: android-actions/setup-android@v3
      - name: Install Android SDK
        run: sdkmanager 'platforms;android-36' 'build-tools;35.0.0'
      - uses: gradle/actions/setup-gradle@v4
        with:
          build-root-directory: NESIDI
      - name: Cache test signing key
        uses: actions/cache@v4
        with:
          path: ~/.android/debug.keystore
          key: nesidi-debug-key-v1-${{ github.repository_id }}
      - name: Check project assets
        run: |
          python3 tools/check_project.py
          python3 tools/check_session.py
          python3 tools/check_alina.py
      - name: Unit tests
        run: bash ./gradlew :app:testDebugUnitTest --no-daemon --stacktrace
      - name: Build APK and unsigned AAB
        run: bash ./gradlew :app:assembleDebug :app:bundleRelease --no-daemon --stacktrace
      - name: Upload installable test APK
        uses: actions/upload-artifact@v4
        with:
          name: NESIDI-debug-apk
          path: NESIDI/app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
          retention-days: 14
      - name: Upload unsigned release bundle
        uses: actions/upload-artifact@v4
        with:
          name: NESIDI-unsigned-aab
          path: NESIDI/app/build/outputs/bundle/release/app-release.aab
          if-no-files-found: error
          retention-days: 14
'@
[System.IO.File]::WriteAllText((Join-Path $wf 'build-nesidi.yml'), $yml_nesidi, $utf8)

$yml_pcdoctor = @'
name: Build PC DOCTOR
on:
  push:
    branches: [main]
    paths:
      - 'PCDOCTOR/**'
      - '.github/workflows/build-pcdoctor.yml'
  workflow_dispatch:

permissions:
  contents: read

defaults:
  run:
    working-directory: PCDOCTOR

jobs:
  windows:
    runs-on: windows-2022
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v4
      - name: Compile and test startup
        shell: powershell
        run: .\build.ps1 -SmokeTest
      - uses: actions/upload-artifact@v4
        with:
          name: PC-DOCTOR-Windows
          path: |
            PCDOCTOR/dist/PC DOCTOR.exe
            PCDOCTOR/dist/PC DOCTOR.exe.config
            PCDOCTOR/dist/USER-GUIDE.txt
          if-no-files-found: error
'@
[System.IO.File]::WriteAllText((Join-Path $wf 'build-pcdoctor.yml'), $yml_pcdoctor, $utf8)

$yml_hvostiki = @'
name: Build Hvostiki
on:
  push:
    branches: [main]
    paths:
      - 'HVOSTIKI/**'
      - '.github/workflows/build-hvostiki.yml'
  workflow_dispatch:

permissions:
  contents: read

defaults:
  run:
    working-directory: HVOSTIKI

jobs:
  windows:
    runs-on: windows-2022
    timeout-minutes: 25
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: '3.11'
          architecture: x64
          cache: pip
          cache-dependency-path: HVOSTIKI/requirements-build.txt
      - name: Install pinned build tools
        run: python -m pip install -r requirements-build.txt
      - name: Install optional Windows media support
        continue-on-error: true
        run: python -m pip install -r requirements-media.txt
      - name: Test core, assets and source syntax
        run: |
          python -m compileall -q app.py core.py native.py
          python -m unittest discover -s tests -v
      - name: Smoke test Qt UI
        shell: pwsh
        env:
          QT_QPA_PLATFORM: offscreen
        run: |
          $env:LOCALAPPDATA = Join-Path $env:RUNNER_TEMP 'hvostiki-smoke-data'
          python app.py --smoke-test smoke-previews
          if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
      - name: Build portable EXE
        run: python -m PyInstaller --clean --noconfirm Hvostiki.spec
      - name: Test packaged EXE
        shell: pwsh
        env:
          QT_QPA_PLATFORM: offscreen
        run: |
          $env:LOCALAPPDATA = Join-Path $env:RUNNER_TEMP 'hvostiki-exe-smoke-data'
          $p = Start-Process -FilePath .\dist\Hvostiki.exe -ArgumentList '--smoke-test','packaged-previews' -PassThru
          if (-not $p.WaitForExit(60000)) { $p.Kill(); throw 'EXE smoke test timed out' }
          if ($p.ExitCode -ne 0) { throw "EXE smoke test failed: $($p.ExitCode)" }
          if (-not (Test-Path packaged-previews\smoke-ok.txt)) { throw 'Missing smoke-test confirmation' }
      - name: Prepare portable package
        shell: pwsh
        run: |
          New-Item -ItemType Directory -Force release | Out-Null
          Copy-Item dist\Hvostiki.exe release\
          Copy-Item README.md,LICENSE,THIRD_PARTY_NOTICES.md release\
          Compress-Archive -Path release\* -DestinationPath Hvostiki-Windows-x64.zip
      - name: Upload Windows download
        uses: actions/upload-artifact@v4
        with:
          name: Hvostiki-Windows-x64
          path: |
            HVOSTIKI/dist/Hvostiki.exe
            HVOSTIKI/Hvostiki-Windows-x64.zip
          if-no-files-found: error
          retention-days: 30
      - name: Upload UI previews and diagnostics
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: UI-smoke-previews
          path: |
            HVOSTIKI/smoke-previews/
            HVOSTIKI/packaged-previews/
          if-no-files-found: ignore
          retention-days: 14
'@
[System.IO.File]::WriteAllText((Join-Path $wf 'build-hvostiki.yml'), $yml_hvostiki, $utf8)

Write-Host 'Workflow-файлы записаны: build-smena, build-nesidi, build-pcdoctor, build-hvostiki'

$ErrorActionPreference = 'Continue'
$current = git config --get remote.origin.url
if ($current -ne $RemoteUrl) {
    if ($current) {
        git remote rename origin notionmix
        Write-Host "Старый адрес сохранён как remote notionmix: $current"
    }
    git remote add origin $RemoteUrl
}
git add -A
git commit -m "Add SMENA, NESIDI, Hvostiki and PC DOCTOR with Windows/Android builds"
if ($NoPush) { Write-Host 'Коммит создан. Отправьте вручную: git push -u origin HEAD' }
else {
    git push -u origin HEAD
    Write-Host 'Готово. Откройте вкладку Actions в репозитории natmx.'
}
