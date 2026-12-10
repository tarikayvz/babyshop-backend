$ErrorActionPreference = 'Stop'
$baseUrl = 'http://localhost:8080'
function Expect-Support($status,[scriptblock]$action) {
 try { & $action | Out-Null } catch { if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq $status) { Write-Host "PASS: HTTP $status" -ForegroundColor Green; return }; throw }
 throw "Expected HTTP $status"
}
$u = "$baseUrl/api/customer/support/tickets"
$a = "$baseUrl/api/admin/support"
Invoke-RestMethod "$baseUrl/api/auth/me" -Headers $customerHeaders | Out-Null
Invoke-RestMethod "$baseUrl/api/auth/me" -Headers $adminHeaders | Out-Null
$t = Invoke-RestMethod -Method Post -Uri $u -Headers $customerHeaders -ContentType 'application/json' -Body (@{subject='Security test';category='OTHER';message='Test'} | ConvertTo-Json)
$id = $t.id
$r = Invoke-RestMethod -Method Post -Uri "$baseUrl/api/auth/register" -ContentType 'application/json' -Body (@{firstName='Security';lastName='Test';email="support-security-$([guid]::NewGuid().ToString('N'))@babyshop.com";password="Test!$([guid]::NewGuid().ToString('N'))";phone='5551234567'} | ConvertTo-Json)
$other = @{Authorization="Bearer $($r.accessToken)"}
Expect-Support 404 { Invoke-RestMethod "$u/$id" -Headers $other }
Expect-Support 404 { Invoke-RestMethod "$u/$id/messages" -Headers $other }
Expect-Support 404 { Invoke-RestMethod "$u/$id/history" -Headers $other }
Expect-Support 404 { Invoke-RestMethod -Method Patch -Uri "$u/$id/close" -Headers $other }
Expect-Support 404 { Invoke-RestMethod -Method Post -Uri "$u/$id/messages" -Headers $other -ContentType 'application/json' -Body '{"message":"Test"}' }
Expect-Support 403 { Invoke-RestMethod "$a/statistics" -Headers $customerHeaders }
Expect-Support 401 { Invoke-RestMethod "$a/statistics" }
Invoke-RestMethod -Method Patch -Uri "$u/$id/close" -Headers $customerHeaders | Out-Null
Expect-Support 409 { Invoke-RestMethod -Method Post -Uri "$u/$id/messages" -Headers $customerHeaders -ContentType 'application/json' -Body '{"message":"Test"}' }
Expect-Support 409 { Invoke-RestMethod -Method Patch -Uri "$a/tickets/$id/status" -Headers $adminHeaders -ContentType 'application/json' -Body '{"status":"OPEN","reason":"Test"}' }
$s = Invoke-RestMethod "$a/statistics" -Headers $adminHeaders
$sum = ($s.byStatus.PSObject.Properties.Value | Measure-Object -Sum).Sum
if ($sum -ne $s.totalTickets -or $s.byStatus.CLOSED -lt 1) { throw 'Statistics mismatch' }
$s | ConvertTo-Json -Depth 5
Write-Host 'ALL SUPPORT SECURITY TESTS PASSED' -ForegroundColor Green
