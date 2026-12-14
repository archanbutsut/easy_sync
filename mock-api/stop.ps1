$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidFile = Join-Path $root 'mock-api.pid'

if (-not (Test-Path -LiteralPath $pidFile)) {
    "Mock API is not running"
    exit 0
}

$pidValue = [int](Get-Content -Raw -LiteralPath $pidFile)
$process = Get-Process -Id $pidValue -ErrorAction SilentlyContinue
if ($process) {
    Stop-Process -Id $pidValue -Force
    "Stopped Mock API PID $pidValue"
} else {
    "Mock API PID $pidValue was not running"
}

Remove-Item -LiteralPath $pidFile -Force -ErrorAction SilentlyContinue
