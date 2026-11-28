# Run as Administrator to restart SQL Server so Mixed Mode (sa) & TCP/IP port 1433 take effect
Restart-Service -Name MSSQLSERVER -Force
Start-Sleep -Seconds 2
$tcp = Get-NetTCPConnection -LocalPort 1433 -State Listen -ErrorAction SilentlyContinue
if ($tcp) {
  Write-Host "SQL Server is listening on TCP port 1433!" -ForegroundColor Green
} else {
  Write-Host "Warning: port 1433 not yet listening." -ForegroundColor Yellow
}
$envFile = Join-Path (Split-Path $PSScriptRoot -Parent) ".env.mssql"
$user = "sa"; $pass = ""
if (Test-Path $envFile) {
  Get-Content $envFile | ForEach-Object {
    if ($_ -match '^\s*MSSQL_USERNAME\s*=\s*(.+)$') { $user = $matches[1].Trim() }
    if ($_ -match '^\s*MSSQL_PASSWORD\s*=\s*(.+)$') { $pass = $matches[1].Trim() }
  }
}
sqlcmd -S localhost,1433 -U $user -P $pass -d AresModelShop -C -Q "SELECT DB_NAME() AS ConnectedDB, SUSER_SNAME() AS LoginName;"
