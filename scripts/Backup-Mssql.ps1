param(
  [string]$OutDir = (Join-Path (Split-Path $PSScriptRoot -Parent) "database\backups"),
  [string]$Database = "AresModelShop"
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$envFile = Join-Path $root ".env.mssql"
$user = "sa"
$pass = $env:MSSQL_PASSWORD

if (Test-Path $envFile) {
  Get-Content $envFile | ForEach-Object {
    if ($_ -match '^\s*MSSQL_USERNAME\s*=\s*(.+)$') { $user = $matches[1].Trim() }
    if ($_ -match '^\s*MSSQL_PASSWORD\s*=\s*(.+)$') { $pass = $matches[1].Trim() }
  }
}

if ([string]::IsNullOrWhiteSpace($pass)) {
  throw "Missing MSSQL_PASSWORD in .env.mssql or environment."
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
$bakPath = Join-Path $OutDir "${Database}_${stamp}.bak"

Write-Host "Backing up [$Database] -> $bakPath ..."
sqlcmd -S localhost,1433 -U $user -P $pass -C -Q "BACKUP DATABASE [$Database] TO DISK = N'$bakPath' WITH INIT, FORMAT, STATS = 25;"
Write-Host "Backup completed: $bakPath"
