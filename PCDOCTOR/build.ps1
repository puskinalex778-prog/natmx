param([switch]$SmokeTest)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$framework = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319'
if (-not (Test-Path (Join-Path $framework 'csc.exe'))) {
    $framework = Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319'
}
$compiler = Join-Path $framework 'csc.exe'
if (-not (Test-Path $compiler)) { throw 'Install .NET Framework 4.8 on Windows before building.' }
$wpf = Join-Path $framework 'WPF'
$art = Join-Path $PSScriptRoot 'art'
$source = Join-Path $PSScriptRoot 'src'
$dist = Join-Path $PSScriptRoot 'dist'
New-Item -ItemType Directory -Force -Path $dist | Out-Null
$exe = Join-Path $dist 'PC DOCTOR.exe'
$arguments = @(
    '/nologo', '/target:winexe', '/platform:anycpu', '/optimize+', '/codepage:65001',
    "/out:$exe", "/win32icon:$art\app.ico",
    "/reference:$framework\System.Xaml.dll", "/reference:$framework\System.Windows.Forms.dll",
    "/reference:$framework\System.Drawing.dll"
)
foreach ($assembly in @('WindowsBase', 'PresentationCore', 'PresentationFramework', 'UIAutomationTypes', 'UIAutomationProvider')) {
    $arguments += "/reference:$wpf\$assembly.dll"
}
foreach ($sprite in @('app', 'beetle', 'envelope', 'folder', 'virus', 'basket', 'tongs', 'crosshair', 'pop')) {
    $file = Join-Path $art "$sprite.png"
    if (-not (Test-Path $file)) { throw "Missing resource: $file" }
    $arguments += "/resource:$file,Art.$sprite.png"
}
$arguments += @(Get-ChildItem -LiteralPath $source -Filter '*.cs' | Sort-Object Name | ForEach-Object { $_.FullName })
& $compiler @arguments
if ($LASTEXITCODE -ne 0) { throw "Compilation failed ($LASTEXITCODE)." }
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'PC DOCTOR.exe.config') -Destination "$exe.config" -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'USER-GUIDE.txt') -Destination $dist -Force
if ($SmokeTest) {
    $process = Start-Process -FilePath $exe -ArgumentList '--smoke-test' -PassThru
    if (-not $process.WaitForExit(30000)) {
        $process.Kill()
        throw 'Application startup test timed out.'
    }
    $process.Refresh()
    if ($process.ExitCode -ne 0) { throw "Application startup failed ($($process.ExitCode))." }
}
$archive = Join-Path $dist 'PC-DOCTOR-Windows.zip'
if (Test-Path $archive) { Remove-Item -LiteralPath $archive -Force }
Compress-Archive -LiteralPath $exe, "$exe.config", (Join-Path $dist 'USER-GUIDE.txt') -DestinationPath $archive -Force
Write-Host "Build complete: $exe"
Write-Host "Release archive: $archive"
