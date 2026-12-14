$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidFile = Join-Path $root 'mock-api.pid'
$logFile = Join-Path $root 'mock-api.log'
$errFile = Join-Path $root 'mock-api.err.log'

if (Test-Path -LiteralPath $pidFile) {
    $oldPid = [int](Get-Content -Raw -LiteralPath $pidFile)
    $oldProcess = Get-Process -Id $oldPid -ErrorAction SilentlyContinue
    if ($oldProcess) {
        "Mock API already running on PID $oldPid"
        exit 0
    }
}

$process = Start-Process -FilePath 'node.exe' `
    -ArgumentList @((Join-Path $root 'server.js')) `
    -WorkingDirectory $root `
    -RedirectStandardOutput $logFile `
    -RedirectStandardError $errFile `
    -WindowStyle Hidden `
    -PassThru

Set-Content -LiteralPath $pidFile -Value $process.Id
"Mock API started on PID $($process.Id)"
"Endpoint: http://127.0.0.1:3000/easysync/webhook"
"Log file: $logFile"
"Error log: $errFile"
