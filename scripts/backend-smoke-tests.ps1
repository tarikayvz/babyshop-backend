$ErrorActionPreference = 'Stop'
$baseUrl = 'http://localhost:8080'
if (-not $adminHeaders -or -not $customerHeaders) { throw 'Set fresh adminHeaders and customerHeaders first.' }
$script:passed = 0
$script:failed = 0
function Test-Endpoint($Path, $Headers, [int]$Expected, $Label) {
    $params = @{ Uri = "$baseUrl$Path"; UseBasicParsing = $true; TimeoutSec = 30; ErrorAction = 'Stop' }
    if ($Headers) { $params.Headers = $Headers }
    try { $actual = [int](Invoke-WebRequest @params).StatusCode }
    catch { if ($_.Exception.Response) { $actual = [int]$_.Exception.Response.StatusCode } else { $actual = 0 } }
    if ($actual -eq $Expected) {
        $script:passed++
        Write-Host "PASS: $Label $Path ($actual)" -ForegroundColor Green
    } else {
        $script:failed++
        Write-Host "FAIL: $Label $Path expected $Expected got $actual" -ForegroundColor Red
    }
}
$publicPaths = @(
    '/actuator/health',
    '/v3/api-docs',
    '/api/products',
    '/api/categories',
    '/api/gift-boxes',
    '/api/custom-gift-box/settings',
    '/api/custom-gift-box/products',
    '/api/site/settings',
    '/api/site/banners',
    '/api/site/pages',
    '/api/site/faqs',
    '/api/site/social-links'
)
$customerPaths = @(
    '/api/customer/cart',
    '/api/customer/addresses',
    '/api/customer/orders',
    '/api/customer/shipping/options',
    '/api/customer/shipments',
    '/api/customer/returns',
    '/api/customer/reviews',
    '/api/customer/favorites',
    '/api/customer/notifications',
    '/api/customer/support/tickets'
)
$adminPaths = @(
    '/api/admin/dashboard/summary',
    '/api/admin/dashboard/orders',
    '/api/admin/dashboard/low-stock',
    '/api/admin/dashboard/recent-orders',
    '/api/admin/reports/sales',
    '/api/admin/reports/revenue',
    '/api/admin/reports/products',
    '/api/admin/reports/customers',
    '/api/admin/orders',
    '/api/admin/payments',
    '/api/admin/returns',
    '/api/admin/reviews',
    '/api/admin/promotions',
    '/api/admin/favorites/statistics',
    '/api/admin/support/statistics',
    '/api/admin/mails',
    '/api/admin/site/settings'
)
foreach ($path in $publicPaths) { Test-Endpoint $path $null 200 'PUBLIC' }
foreach ($path in $customerPaths) {
    Test-Endpoint $path $customerHeaders 200 'CUSTOMER'
    Test-Endpoint $path $null 401 'ANONYMOUS'
    Test-Endpoint $path $adminHeaders 403 'ADMIN DENIED'
}
foreach ($path in $adminPaths) {
    Test-Endpoint $path $adminHeaders 200 'ADMIN'
    Test-Endpoint $path $null 401 'ANONYMOUS'
    Test-Endpoint $path $customerHeaders 403 'CUSTOMER DENIED'
}
Test-Endpoint '/api/admin/dashboard/summary' @{Authorization='Bearer invalid-token'} 401 'INVALID JWT'
Write-Host "Passed: $script:passed | Failed: $script:failed"
if ($script:failed -gt 0) { throw 'BACKEND SMOKE TESTS FAILED' }
Write-Host 'ALL BACKEND SMOKE TESTS PASSED' -ForegroundColor Green
