# ========================================
# API Smoke Test Script - Teacher Dashboard (Portal Migration)
# 直接通过后端接口验证契约，无需浏览器
# ========================================

param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Username = "prof.sun",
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
Write-Host "=== Teacher Dashboard (Portal) API Smoke Test ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan
Write-Host ""

# --- Step 1: Login ---
Write-Host "--- [1] Authentication (Teacher) ---"
$loginBody = @{ loginId = $Username; password = $Password } | ConvertTo-Json
try {
    $loginResp = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method POST -Body $loginBody -ContentType "application/json"
    $token = $loginResp.data.token
    if ($token) {
        Log-Pass "POST /api/auth/login - JWT token obtained"
    } else {
        Log-Fail "POST /api/auth/login - Token not found in response"
        exit 1
    }
} catch {
    Log-Fail "POST /api/auth/login - Request failed: $($_.Exception.Message)"
    exit 1
}

$headers = @{ Authorization = "Bearer $token" }

# --- Step 2: GET /api/flow/teacher/dashboard ---
Write-Host ""
Write-Host "--- [2] Teacher Dashboard Data ---"
try {
    $dashResp = Invoke-RestMethod -Uri "$BaseUrl/api/flow/teacher/dashboard" -Headers $headers
    Log-Pass "GET /api/flow/teacher/dashboard - HTTP 200"
    
    # Contract Check: Teacher info
    if ($dashResp.data.teacher -ne $null) {
        Log-Pass "Field 'teacher' exists"
        Log-Info "Teacher Name: $($dashResp.data.teacher.name)"
    } else {
        Log-Fail "Field 'teacher' is missing"
    }

    # Contract Check: Summary
    if ($dashResp.data.summary -ne $null) {
        Log-Pass "Field 'summary' exists"
    } else {
        Log-Fail "Field 'summary' is missing"
    }

    # Contract Check: Applications & Projects Array
    if ($dashResp.data.applications -is [array]) {
        Log-Pass "Field 'applications' is an array (Count: $($dashResp.data.applications.Count))"
    } else {
        Log-Warn "Field 'applications' is missing or not an array"
    }

    if ($dashResp.data.projects -is [array]) {
        Log-Pass "Field 'projects' is an array (Count: $($dashResp.data.projects.Count))"
    } else {
        Log-Warn "Field 'projects' is missing or not an array"
    }

} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/flow/teacher/dashboard - HTTP $code"
}

# --- Step 3: Route Integration Checks ---
Write-Host ""
Write-Host "--- [3] Shell Route Points Check ---"
$routeTests = @(
    @{ Path = "/api/flow/teacher/dashboard"; Desc = "Dashboard Home" },
    @{ Path = "/api/flow/teacher/offers"; Desc = "Applications (Check POST existence via mock)" }
)

foreach ($test in $routeTests) {
    try {
        $resp = Invoke-RestMethod -Uri "$BaseUrl$($test.Path)" -Method GET -Headers $headers
        Log-Pass "Route Check: $($test.Path) - $($test.Desc)"
    } catch {
        Log-Warn "Route Check: $($test.Path) - HTTP $($_.Exception.Response.StatusCode.value__) (This may be expected for sub-modules)"
    }
}

# --- Summary ---
Write-Host ""
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  TEACHER PORTAL SMOKE TEST SUMMARY" -ForegroundColor Cyan
Write-Host "  PASS: $pass  |  WARN: $warn  |  FAIL: $fail" -ForegroundColor $(if ($fail -gt 0) { "Red" } elseif ($warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host ""
