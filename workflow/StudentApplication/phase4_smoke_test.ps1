# ========================================
# API Smoke Test Script - Student Application & Clearing Mode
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
Write-Host "=== Student Application API Smoke Test ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan
Write-Host ""

# --- Step 1: Login ---
Write-Host "--- [1] Authentication ---"
$loginBody = @{ loginId = $Username; password = $Password } | ConvertTo-Json
try {
    $loginResp = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method POST -Body $loginBody -ContentType "application/json"
    $token = $loginResp.data.token
    if ($token) {
        Log-Pass "POST /api/auth/login - Token obtained"
    } else {
        Log-Fail "POST /api/auth/login - No token in response"
        exit 1
    }
} catch {
    Log-Fail "POST /api/auth/login - Failed: $($_.Exception.Message)"
    exit 1
}

$headers = @{ Authorization = "Bearer $token" }

# --- Step 2: Dashboard Data Structure ---
Write-Host ""
Write-Host "--- [2] Dashboard Data Structure ---"
try {
    $dashResp = Invoke-RestMethod -Uri "$BaseUrl/api/flow/student/dashboard" -Headers $headers
    $summary = $dashResp.data.summary
    $policy = $dashResp.data.policy
    
    if ($null -ne $summary.slided -and $null -ne $policy.secondRoundEnabled) {
        Log-Pass "GET /api/flow/student/dashboard - summary.slided and policy.secondRoundEnabled exist"
        Log-Info "Current Mode: $(if ($policy.secondRoundEnabled -and $summary.slided) { 'SECOND_ROUND (Clearing)' } else { 'NORMAL_ROUND' })"
        Log-Info "Remaining Slots: $($summary.remainingSlots)"
    } else {
        Log-Fail "GET /api/flow/student/dashboard - Missing critical flow control fields"
    }
} catch {
    Log-Fail "GET /api/flow/student/dashboard - Failed"
}

# --- Step 3: Application Submission Endpoint ---
Write-Host ""
Write-Host "--- [3] Application Submission (Dry Run) ---"
# We try with an invalid project code to see if the endpoint is alive and validating
$applyBody = @{ 
    projectCode = "INVALID_CODE"; 
    selectedResumeUrl = "http://example.com/resume.pdf";
    motivation = "Test motivation"
} | ConvertTo-Json
try {
    Invoke-RestMethod -Uri "$BaseUrl/api/flow/student/applications" -Method POST -Body $applyBody -Headers $headers -ContentType "application/json"
    Log-Warn "POST /api/flow/student/applications - Unexpectedly succeeded with invalid code"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    if ($code -eq 400 -or $code -eq 404) {
        Log-Pass "POST /api/flow/student/applications - Endpoint responsive (HTTP $code as expected for invalid code)"
    } else {
        Log-Fail "POST /api/flow/student/applications - HTTP $code (unexpected error)"
    }
}

# --- Step 4: Project Detail Endpoint ---
Write-Host ""
Write-Host "--- [4] Project Detail Check ---"
try {
    $projects = $dashResp.data.projects
    if ($projects.Count -gt 0) {
        $testCode = $projects[0].projectCode
        $projResp = Invoke-RestMethod -Uri "$BaseUrl/api/flow/student/projects/$testCode" -Headers $headers
        if ($projResp.data.projectCode -eq $testCode) {
            Log-Pass "GET /api/flow/student/projects/$testCode - Success"
        } else {
            Log-Fail "GET /api/flow/student/projects/$testCode - Project code mismatch"
        }
    } else {
        Log-Warn "No projects available to test detail endpoint"
    }
} catch {
    Log-Fail "GET /api/flow/student/projects - Detail check failed"
}

# --- Summary ---
Write-Host ""
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  SMOKE TEST SUMMARY" -ForegroundColor Cyan
Write-Host "  PASS: $pass  |  WARN: $warn  |  FAIL: $fail" -ForegroundColor $(if ($fail -gt 0) { "Red" } elseif ($warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
