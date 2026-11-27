param([switch]$NoOpen, [switch]$KeepAlive)
$ErrorActionPreference = 'Stop'
$main = Join-Path (Split-Path -Parent $PSScriptRoot) 'CarShowroom'
$copy = $PSScriptRoot
$logs = Join-Path $copy 'preview-logs'
New-Item -ItemType Directory -Path $logs -Force | Out-Null
function Has-Port([int]$port) {
    return [bool](Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
}
if (-not (Test-Path -LiteralPath (Join-Path $main 'backend\pom.xml'))) { throw "Không tìm thấy $main\backend." }
if (-not (Has-Port 8080)) {
    $paymentEnvFile = Join-Path $main '.env.payment.sandbox'
    if (Test-Path -LiteralPath $paymentEnvFile) {
        & (Join-Path $main 'scripts\Start-PaymentSandbox.ps1') -EnvFile $paymentEnvFile -ConfigureOnly
    }

    $maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    $mavenCandidates = @(
        $(if ($maven) { $maven.Source }),
        (Join-Path $env:USERPROFILE 'maven\apache-maven-3.9.11\bin\mvn.cmd'),
        'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
    ) | Where-Object { $_ -and (Test-Path -LiteralPath $_) }
    $mavenPath = $mavenCandidates | Select-Object -First 1
    if (-not $mavenPath) { throw 'Cần Maven để chạy backend.' }
    Start-Process -FilePath $mavenPath -ArgumentList '-q','-o','spring-boot:run' -WorkingDirectory (Join-Path $main 'backend') -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs 'backend.log') -RedirectStandardError (Join-Path $logs 'backend-error.log') | Out-Null
}
$npmPath = (Get-Command npm.cmd).Source
if (-not (Has-Port 5173)) {
    Start-Process -FilePath $npmPath -ArgumentList 'run','dev','--','--port','5173','--strictPort' -WorkingDirectory (Join-Path $main 'frontend') -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs 'main.log') -RedirectStandardError (Join-Path $logs 'main-error.log') | Out-Null
}
if (-not (Has-Port 5174)) {
    Start-Process -FilePath (Get-Command node.exe).Source -ArgumentList 'scripts/serve-copy.mjs' -WorkingDirectory (Join-Path $copy 'frontend') -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs 'copy.log') -RedirectStandardError (Join-Path $logs 'copy-error.log') | Out-Null
}
$ready = $false
for ($attempt = 0; $attempt -lt 150; $attempt++) {
    try {
        $response = Invoke-WebRequest -Uri 'http://localhost:5173/api/products?size=1' -UseBasicParsing -TimeoutSec 2
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch { }
    Start-Sleep -Seconds 1
}
if (-not $ready) { throw "Chưa chạy được API. Xem log trong $logs" }
Write-Host 'Bản chính: http://localhost:5173/ | Bản copy: http://localhost:5174/ | Cùng backend 8080'
if (-not $NoOpen) { Start-Process 'http://localhost:5173/' }
if ($KeepAlive) {
    Write-Host 'Giữ phiên máy chủ đang chạy. Đóng phiên này khi không cần xem trước nữa.'
    while ((Has-Port 5173) -and (Has-Port 8080)) { Start-Sleep -Seconds 15 }
}
