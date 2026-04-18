# ========================================
# API Smoke Test Script - Teacher Applications (PBI Module 5)
# 针对申请中心核心业务的契约验证 (修复版)
# ========================================

param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$TeacherId = "prof.sun",
    [string]$StudentId = "kanon.zhang24",
    [string]$Password = "Password123!"
)

$pass = 0; $fail = 0; $warn = 0

function Log-Pass($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green; $script:pass++ }
function Log-Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red; $script:fail++ }
function Log-Warn($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow; $script:warn++ }
function Log-Info($msg) { Write-Host "       $msg" -ForegroundColor DarkGray }

function Invoke-Api {
    param([string]$Method, [string]$Path, [hashtable]$Headers = @{}, $BodyObj = $null)
    $params = @{ Uri = "$BaseUrl$Path"; Method = $Method; Headers = $Headers }
    if ($BodyObj) { $params.Body = ($BodyObj | ConvertTo-Json -Depth 10); $params.ContentType = "application/json" }
    return Invoke-RestMethod @params
}

Write-Host "=== Teacher Applications API Smoke Test ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan

# --- Login Admin/Teacher/Student ---
try {
    $tLogin = Invoke-Api -Method POST -Path "/api/auth/login" -BodyObj @{ loginId = $TeacherId; password = $Password }
    $tToken = $tLogin.data.token
    $TH = @{ Authorization = "Bearer $tToken" }
    
    $sLogin = Invoke-Api -Method POST -Path "/api/auth/login" -BodyObj @{ loginId = $StudentId; password = $Password }
    $sToken = $sLogin.data.token
    $SH = @{ Authorization = "Bearer $sToken" }
    
    $aLogin = Invoke-Api -Method POST -Path "/api/auth/login" -BodyObj @{ loginId = "admin"; password = "admin" }
    $aToken = $aLogin.data.token
    $AH = @{ Authorization = "Bearer $aToken" }
    
    Log-Pass "Authentication - JWT tokens obtained"
} catch {
    Log-Fail "Authentication - Failed: $($_.Exception.Message)"; exit 1
}

# --- Create Project ---
$shortCode = "ST-$(Get-Date -Format 'HHmmss')"
try {
    $pubResp = Invoke-Api -Method POST -Path "/api/flow/teacher/projects" -Headers $TH -BodyObj @{
        title = "Automation Test Project $(Get-Date -Format 'HHmm')"
        projectCode = $shortCode
        capacity = 10
        description = "Test project for smoke testing."
        additionalQuestions = @("Question 1", "Question 2")
    }
    Log-Pass "Step 1: POST /api/flow/teacher/projects - Success"
} catch {
    Log-Fail "Step 1: POST /api/flow/teacher/projects - Failed"
}

# --- Admin approve Project --- 
# Assuming admin approval is needed or project is auto available. Looking at PrePersist it's auto AVAILABLE.

# --- Student Applies ---
try {
    $resumeUrl = "https://example.com/resume.pdf"
    $appResp = Invoke-Api -Method POST -Path "/api/flow/student/applications" -Headers $SH -BodyObj @{
        projectCode = $shortCode
        motivation = "Smoke Test Motivation"
        selectedResumeUrl = $resumeUrl
        groupLeaderRequest = $false
    }
    Log-Pass "Step 2: POST /api/flow/student/applications - Success"
} catch {
    Log-Fail "Step 2: POST /api/flow/student/applications - Failed: $($_.Exception.Message)"
}

# --- Teacher Dashboard ---
try {
    $dashResp = Invoke-Api -Method GET -Path "/api/flow/teacher/dashboard" -Headers $TH
    $apps = $dashResp.data.applications
    $targetApp = $apps | Where-Object { $_.projectCode -eq $shortCode }
    if ($targetApp) {
        $targetAppId = $targetApp.applicationId
        Log-Pass "Step 3: GET /api/flow/teacher/dashboard - Success (Found App: $targetAppId)"
    } else {
        Log-Fail "Step 3: GET dashboard - Application not found"
    }
} catch {
    Log-Fail "Step 3: GET dashboard - Failed"
}

# --- Teacher Schedules Interview ---
try {
    $schResp = Invoke-Api -Method POST -Path "/api/flow/teacher/schedule" -Headers $TH -BodyObj @{
        applicationIds = @($targetAppId)
        mode = "online"
        locationOrLink = "https://zoom.us/test"
        slots = @("2024-06-01 09:00", "2024-06-01 10:00")
    }
    Log-Pass "Step 4: POST /api/flow/teacher/schedule - Success"
} catch {
    Log-Fail "Step 4: POST /api/flow/teacher/schedule - Failed: $($_.Exception.Message)"
}

# --- Student Responds to Interview ---
try {
    $respResp = Invoke-Api -Method POST -Path "/api/flow/student/applications/$targetAppId/interview-response" -Headers $SH -BodyObj @{
        accepted = $true
        selectedSlot = "2024-06-01 09:00"
    }
    Log-Pass "Step 5: POST /api/flow/student/applications/{id}/interview-response - Success"
} catch {
    Log-Fail "Step 5: POST .../interview-response - Failed: $($_.Exception.Message)"
}

# --- Teacher Issues Offer ---
try {
    $offerResp = Invoke-Api -Method POST -Path "/api/flow/teacher/offers" -Headers $TH -BodyObj @{
        projectCode = $shortCode
        offerApplicationIds = @($targetAppId)
        rejectApplicationIds = @()
        waitlistApplicationIds = @()
    }
    Log-Pass "Step 6: POST /api/flow/teacher/offers - Success"
} catch {
    Log-Fail "Step 6: POST /api/flow/teacher/offers - Failed: $($_.Exception.Message)"
}

Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  TEACHER APPLICATIONS SMOKE TEST" -ForegroundColor Cyan
Write-Host "  PASS: $pass  |  WARN: $warn  |  FAIL: $fail" -ForegroundColor $(if ($fail -gt 0) { "Red" } elseif ($warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
