param(
    [string]$EnvFile = (Join-Path $PSScriptRoot '..\.env.payment.sandbox'),
    [switch]$CheckOnly,
    [switch]$ConfigureOnly
)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $EnvFile)) {
    throw 'Tạo .env.payment.sandbox từ .env.payment.sandbox.example trước khi cấu hình.'
}

$allowed = '^(FRONTEND_URL|PAYMENT_PUBLIC_BASE_URL|PAYMENT_ZALOPAY_SANDBOX_ENABLED|PAYMENT_ONEPAY_SANDBOX_ENABLED|PAYMENT_VNPAY_ENABLED|VNPAY_PAY_URL|VNPAY_TMN_CODE|VNPAY_HASH_SECRET|PAYMENT_MOMO_ENABLED|MOMO_ENDPOINT|MOMO_PARTNER_CODE|MOMO_ACCESS_KEY|MOMO_SECRET_KEY|PAYMENT_BANK_QR_ENABLED|BANK_BIN|BANK_NAME|BANK_ACCOUNT_NO|BANK_ACCOUNT_NAME|PAYMENT_SEPAY_ENABLED|SEPAY_API_KEY|PAYMENT_PAYOS_ENABLED|PAYOS_CLIENT_ID|PAYOS_API_KEY|PAYOS_CHECKSUM_KEY|PAYMENT_CASSO_ENABLED)$'
$settings = @{}
foreach ($line in Get-Content -LiteralPath $EnvFile -Encoding UTF8) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith('#')) { continue }
    if ($line -notmatch '^([A-Z0-9_]+)=(.*)$') { throw 'Dòng cấu hình phải có định dạng KEY=value.' }
    $key = $Matches[1]
    $value = $Matches[2].Trim()
    if ($key -notmatch $allowed) { throw "Biến không được hỗ trợ: $key" }
    if ($settings.ContainsKey($key)) { throw "Biến bị khai báo lặp: $key" }
    $settings[$key] = $value
}

$gateways = @(
    @{ Name = 'VNPAY'; Flag = 'PAYMENT_VNPAY_ENABLED'; Keys = @('VNPAY_TMN_CODE','VNPAY_HASH_SECRET')
       EndpointKey = 'VNPAY_PAY_URL'; Sandbox = 'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html' },
    @{ Name = 'MoMo'; Flag = 'PAYMENT_MOMO_ENABLED'; Keys = @('MOMO_PARTNER_CODE','MOMO_ACCESS_KEY','MOMO_SECRET_KEY')
       EndpointKey = 'MOMO_ENDPOINT'; Sandbox = 'https://test-payment.momo.vn' }
)
foreach ($gateway in $gateways) {
    $endpoint = $settings[$gateway.EndpointKey]
    if ($endpoint -and $endpoint -cne $gateway.Sandbox) {
        throw "Địa chỉ $($gateway.EndpointKey) phải là cổng Sandbox chính thức."
    }
    $settings[$gateway.EndpointKey] = $gateway.Sandbox
    if ($settings[$gateway.Flag] -eq 'false') {
        Write-Host "$($gateway.Name): đang tắt trong tệp cấu hình."
        continue
    }
    $missing = @($gateway.Keys | Where-Object { [string]::IsNullOrWhiteSpace($settings[$_]) })
    if ($missing.Count) {
        $settings[$gateway.Flag] = 'false'
        Write-Host "$($gateway.Name): chưa bật, thiếu $($missing -join ', ')."
    } else {
        $settings[$gateway.Flag] = 'true'
        Write-Host "$($gateway.Name): đã điền khóa Sandbox. Cần thử kết nối với cổng."
    }
}

if ($settings['PAYMENT_PUBLIC_BASE_URL'] -notmatch '^https://') {
    Write-Host 'Chưa có HTTPS công khai để nhận IPN. Có thể thử mở cổng khi đã điền khóa Sandbox.'
}
if ($CheckOnly) { return }

if (-not $ConfigureOnly -and (Get-NetTCPConnection -State Listen -LocalPort 8080 -ErrorAction SilentlyContinue)) {
    throw 'Backend 8080 đang chạy. Khởi động lại backend để áp dụng cấu hình.'
}
foreach ($entry in $settings.GetEnumerator()) {
    [Environment]::SetEnvironmentVariable($entry.Key, $entry.Value, 'Process')
}
if ($ConfigureOnly) { return }

$backendPath = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\backend')).Path
$mavenCommand = Get-Command mvn.cmd -ErrorAction SilentlyContinue
$mavenCandidates = @(
    $(if ($mavenCommand) { $mavenCommand.Source }),
    (Join-Path $env:USERPROFILE 'maven\apache-maven-3.9.11\bin\mvn.cmd'),
    'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
) | Where-Object { $_ -and (Test-Path -LiteralPath $_) }
$mavenPath = $mavenCandidates | Select-Object -First 1
if (-not $mavenPath) { throw 'Không tìm thấy Maven (mvn.cmd).' }
Push-Location -LiteralPath $backendPath
try { & $mavenPath -q -o spring-boot:run } finally { Pop-Location }
