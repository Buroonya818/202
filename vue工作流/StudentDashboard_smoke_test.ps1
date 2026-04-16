# ========================================
# API Smoke Test Script - StudentDashboard
# 直接调后端接口验收，无需浏览器
# ========================================

param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Username = "kanon.zhang24",
    [string]$Password = "Password123!"
)

$pass = 0
$fail = 0
$warn = 0

function Log-Pass($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green; $script:pass++ }
function Log-Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red; $script:fail++ }
function Log-Warn($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow; $script:warn++ }
function Log-Info($msg) { Write-Host "       $msg" -ForegroundColor DarkGray }

Write-Host ""
Write-Host "=== StudentDashboard API Smoke Test ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan
Write-Host ""

# --- Step 1: Login ---
Write-Host "--- [1] Authentication ---"
$loginBody = @{ loginId = $Username; password = $Password } | ConvertTo-Json
try {
    $loginResp = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method POST -Body $loginBody -ContentType "application/json"
    # Response: Result { code, message, data: LoginResponseDTO { token, ... } }
    $token = $loginResp.data.token
    $identity = $loginResp.data.identity
    if ($token) {
        Log-Pass "POST /api/auth/login - JWT token obtained (identity: $identity)"
        Log-Info "Token prefix: $($token.Substring(0, [Math]::Min(40, $token.Length)))..."
    } else {
        # Try alternate path in case the response is unwrapped
        $token = $loginResp.token
        if ($token) {
            Log-Pass "POST /api/auth/login - JWT token obtained (unwrapped path)"
        } else {
            Log-Fail "POST /api/auth/login - Login succeeded but no token found. Raw: $($loginResp | ConvertTo-Json -Depth 3 -Compress)"
            exit 1
        }
    }
} catch {
    Log-Fail "POST /api/auth/login - HTTP $($_.Exception.Response.StatusCode.value__) - $($_.Exception.Message)"
    exit 1
}

$headers = @{ Authorization = "Bearer $token" }

# --- Step 2: GET /api/notices/active ---
Write-Host ""
Write-Host "--- [2] Emergency Notice ---"
try {
    $noticeResp = Invoke-RestMethod -Uri "$BaseUrl/api/notices/active" -Headers $headers
    Log-Pass "GET /api/notices/active - HTTP 200"
    if ($noticeResp.data -ne $null) {
        Log-Info "Active notice found: '$($noticeResp.data.title)' [severity: $($noticeResp.data.severity)]"
    } else {
        Log-Info "No active notice currently (data=null, this is normal)"
    }
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/notices/active - HTTP $code"
}

# --- Step 3: POST /api/notices/acknowledge ---
Write-Host ""
Write-Host "--- [3] Notice Acknowledge Endpoint ---"
$ackBody = @{ noticeId = 9999 } | ConvertTo-Json
try {
    Invoke-RestMethod -Uri "$BaseUrl/api/notices/acknowledge" -Method POST -Body $ackBody -Headers $headers -ContentType "application/json" | Out-Null
    Log-Pass "POST /api/notices/acknowledge - Endpoint exists and responsive"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    if ($code -eq 400 -or $code -eq 404 -or $code -eq 422) {
        Log-Warn "POST /api/notices/acknowledge - HTTP $code (expected for fake noticeId=9999, endpoint exists)"
    } else {
        Log-Fail "POST /api/notices/acknowledge - HTTP $code (unexpected error)"
    }
}

# --- Step 4: GET /api/flow/student/notifications ---
Write-Host ""
Write-Host "--- [4] Student Notifications ---"
try {
    $notifResp = Invoke-RestMethod -Uri "$BaseUrl/api/flow/student/notifications" -Headers $headers
    $items = $notifResp.data.items
    $count = if ($items) { $items.Count } else { 0 }
    Log-Pass "GET /api/flow/student/notifications - HTTP 200"
    Log-Info "Notification items returned: $count"
    if ($count -gt 0) {
        Log-Info "First item title: '$($items[0].title)'"
    }
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/flow/student/notifications - HTTP $code"
}

# --- Step 5: GET /api/flow/student/dashboard ---
Write-Host ""
Write-Host "--- [5] Student Dashboard Main Data ---"
try {
    $dashResp = Invoke-RestMethod -Uri "$BaseUrl/api/flow/student/dashboard" -Headers $headers
    $keys = ($dashResp.data | Get-Member -MemberType NoteProperty).Name
    Log-Pass "GET /api/flow/student/dashboard - HTTP 200"
    Log-Info "Response data keys: $($keys -join ', ')"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/flow/student/dashboard - HTTP $code"
}

# --- Step 6: Menu Navigation Routes (check if backend has corresponding endpoints) ---
Write-Host ""
Write-Host "--- [6] Menu Route Endpoint Checks ---"

$routeTests = @(
    @{ Method = "GET"; Path = "/api/flow/student/dashboard"; Desc = "Dashboard (/student/dashboard)" },
    @{ Method = "GET"; Path = "/api/flow/student/dashboard"; Desc = "Browse Projects (/student/hall)" },
    @{ Method = "GET"; Path = "/api/flow/showcase"; Desc = "Past Showcase (/student/showcase)" }
)

foreach ($test in $routeTests) {
    try {
        Invoke-RestMethod -Uri "$BaseUrl$($test.Path)" -Method $test.Method -Headers $headers | Out-Null
        Log-Pass "$($test.Method) $($test.Path) - $($test.Desc)"
    } catch {
        $code = $_.Exception.Response.StatusCode.value__
        if ($code -ge 400 -and $code -lt 500) {
            Log-Warn "$($test.Method) $($test.Path) - HTTP $code - $($test.Desc)"
        } else {
            Log-Fail "$($test.Method) $($test.Path) - HTTP $code - $($test.Desc)"
        }
    }
}

# --- Summary ---
Write-Host ""
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  SMOKE TEST SUMMARY" -ForegroundColor Cyan
Write-Host "  PASS: $pass  |  WARN: $warn  |  FAIL: $fail" -ForegroundColor $(if ($fail -gt 0) { "Red" } elseif ($warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host ""
