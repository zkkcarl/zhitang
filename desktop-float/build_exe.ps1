# 生成可单独拷到新电脑的 Windows exe。目标电脑不需要 Python 或 PySide6。
# 用法：
#   powershell -ExecutionPolicy Bypass -File desktop-float\build_exe.ps1
param(
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

$VenvPython = Join-Path $Root ".venv\Scripts\python.exe"
if (-not (Test-Path -LiteralPath $VenvPython)) {
    $launcher = Get-Command py -ErrorAction SilentlyContinue
    if ($launcher) {
        & py -3 -m venv (Join-Path $Root ".venv")
    } else {
        & python -m venv (Join-Path $Root ".venv")
    }
}

& $VenvPython -m pip install -q -r (Join-Path $Root "requirements.txt") "pyinstaller>=6.3,<7"
if ($LASTEXITCODE -ne 0) {
    throw "依赖安装失败"
}

if (-not $SkipTests) {
    & $VenvPython -m unittest discover -s (Join-Path $Root "tests") -v
    if ($LASTEXITCODE -ne 0) {
        throw "悬浮窗单测失败"
    }
}

$Dist = Join-Path $Root "dist"
$Build = Join-Path $Root "build"
if (Test-Path -LiteralPath $Dist) { Remove-Item -LiteralPath $Dist -Recurse -Force }
if (Test-Path -LiteralPath $Build) { Remove-Item -LiteralPath $Build -Recurse -Force }

& $VenvPython -m PyInstaller --noconfirm --clean (Join-Path $Root "nightscout-float.spec")
if ($LASTEXITCODE -ne 0) {
    throw "exe 打包失败"
}

$Exe = Join-Path $Dist "知糖悬浮窗.exe"
if (-not (Test-Path -LiteralPath $Exe)) {
    throw "没有生成 $Exe"
}

Write-Host "已生成 $Exe"
Write-Host ("大小 {0:N1} MB" -f ((Get-Item -LiteralPath $Exe).Length / 1MB))
