$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"
$origin = "http://localhost:3000"
$headers = @{ Origin = $origin; "Access-Control-Request-Method" = "POST"; "Access-Control-Request-Headers" = "authorization,content-type,idempotency-key" }
$r = Invoke-WebRequest -Uri "$base/api/customer/orders" -Method OPTIONS -Headers $headers -UseBasicParsing
if ($r.StatusCode -ne 200 -or ($r.Headers["Access-Control-Allow-Origin"] -join ",") -ne $origin) { throw "Preflight failed" }
Write-Host "PASS: allowed preflight" -ForegroundColor Green
$r = Invoke-WebRequest -Uri "$base/api/products" -Headers @{Origin=$origin} -UseBasicParsing
if (($r.Headers["Access-Control-Allow-Origin"] -join ",") -ne $origin) { throw "CORS response missing" }
Write-Host "PASS: public GET CORS" -ForegroundColor Green
function Assert-Status($url, $method, $headers, $expected) {
    $status = 0
    try { $r = Invoke-WebRequest -Uri $url -Method $method -Headers $headers -UseBasicParsing; $status = [int]$r.StatusCode }
    catch { if (-not $_.Exception.Response) { throw }; $status = [int]$_.Exception.Response.StatusCode }
    if ($status -ne $expected) { throw "Expected $expected got $status for $url" }
}
$headers.Origin = "https://untrusted.example"
Assert-Status "$base/api/customer/orders" "OPTIONS" $headers 403
Write-Host "PASS: untrusted origin rejected" -ForegroundColor Green
Assert-Status "$base/api/customer/orders" "GET" @{Origin=$origin} 401
Write-Host "PASS: authentication still required" -ForegroundColor Green
Write-Host "ALL CORS TESTS PASSED" -ForegroundColor Green
