$ErrorActionPreference = "Stop"
$baseUrl = "http://localhost:8080"
if (-not $adminHeaders) { throw "Admin token required: set adminHeaders first." }
$endpoints = @("/api/admin/dashboard/summary", "/api/admin/dashboard/low-stock", "/api/admin/dashboard/recent-orders", "/api/admin/reports/sales", "/api/admin/reports/revenue", "/api/admin/reports/products", "/api/admin/reports/customers", "/api/site/settings", "/api/site/banners", "/api/categories", "/api/products")
foreach ($endpoint in $endpoints) {
    $params = @{ Uri = "$baseUrl$endpoint"; UseBasicParsing = $true }
    if ($endpoint.StartsWith("/api/admin/")) { $params.Headers = $adminHeaders }
    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    $response = Invoke-WebRequest @params
    $watch.Stop()
    if ($response.StatusCode -ne 200) { throw "Unexpected status: $endpoint" }
    Write-Host "PASS: $endpoint ($($watch.ElapsedMilliseconds) ms)" -ForegroundColor Green
}
Write-Host "ALL PERFORMANCE SMOKE TESTS PASSED" -ForegroundColor Green
