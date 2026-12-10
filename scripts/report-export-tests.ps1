$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080/api/admin/reports'
function Expect($name,$status,[scriptblock]$action) {
    try { & $action | Out-Null } catch {
        if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq $status) { Write-Host "PASS: $name" -ForegroundColor Green; return }; throw
    }
    throw "FAIL: $name expected $status"
}
$dir = Join-Path $env:TEMP ('babyshop-reports-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $dir | Out-Null
foreach ($report in @('sales','revenue','products','customers')) {
    $json = Invoke-RestMethod -Uri "$base/$report" -Headers $adminHeaders
    $file = Join-Path $dir "$report.csv"
    $response = Invoke-WebRequest -UseBasicParsing -Uri "$base/$report/csv" -Headers $adminHeaders -OutFile $file -PassThru
    if ($response.Headers['Content-Type'] -notmatch 'text/csv') { throw 'Wrong content type' }
    $bytes = [IO.File]::ReadAllBytes($file)
    if ($bytes.Length -lt 3 -or $bytes[0] -ne 239 -or $bytes[1] -ne 187 -or $bytes[2] -ne 191) { throw 'Missing UTF-8 BOM' }
    $rows = @(Import-Csv -Path $file -Delimiter ';' -Encoding UTF8)
    if ($rows.Count -ne @($json.rows).Count) { throw "Row count mismatch: $report" }
    Write-Host "PASS: $report CSV" -ForegroundColor Green
}
Expect 'Invalid date range' 400 { Invoke-RestMethod -Uri "$base/sales/csv?from=2026-12-01&to=2026-01-01" -Headers $adminHeaders }
Expect 'Invalid limit' 400 { Invoke-RestMethod -Uri "$base/products/csv?limit=101" -Headers $adminHeaders }
Expect 'Unknown report' 404 { Invoke-RestMethod -Uri "$base/unknown/csv" -Headers $adminHeaders }
Expect 'Anonymous export' 401 { Invoke-RestMethod -Uri "$base/sales/csv" }
Expect 'Customer export' 403 { Invoke-RestMethod -Uri "$base/sales/csv" -Headers $customerHeaders }
Write-Host "ALL REPORT EXPORT TESTS PASSED. CSV folder: $dir" -ForegroundColor Green
