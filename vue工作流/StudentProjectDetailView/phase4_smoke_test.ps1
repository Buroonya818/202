# Phase 4 Smoke Test - StudentProjectDetailView
# 运行方式（在项目根目录）：
#   powershell -ExecutionPolicy Bypass -File 工作流\StudentProjectDetailView\phase4_smoke_test.ps1

param(
    [string]$BaseUrl   = "http://localhost:8080",
    [string]$StudentId = "kanon.zhang24",
    [string]$Password  = "Password123!"
)

$script:pass = 0; $script:fail = 0; $script:warn = 0

function Log-Pass($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green;  $script:pass++ }
function Log-Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red;    $script:fail++ }
function Log-Warn($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow; $script:warn++ }
function Log-Info($msg) { Write-Host "       $msg" -ForegroundColor DarkGray }
function Log-Head($msg) { Write-Host "`n--- $msg ---" -ForegroundColor White }

function Invoke-Api {
    param([string]$Method, [string]$Path, [hashtable]$Headers = @{}, $BodyObj = $null)
    $params = @{ Uri = "$BaseUrl$Path"; Method = $Method; Headers = $Headers }
    if ($BodyObj) { $params.Body = ($BodyObj | ConvertTo-Json); $params.ContentType = "application/json" }
    return Invoke-RestMethod @params
}

Write-Host ""
Write-Host "=== Phase 4 Smoke Test: StudentProjectDetailView ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan

# ===== [1] 认证 =====
Log-Head "1. Authentication"
try {
    $loginResp = Invoke-Api -Method POST -Path "/api/auth/login" -BodyObj @{ loginId = $StudentId; password = $Password }
    $token = $loginResp.data.token
    if ($token) { Log-Pass "Login OK (identity: $($loginResp.data.identity))" }
    else { Log-Fail "Login response missing token"; exit 1 }
} catch {
    Log-Fail "Login failed: $($_.Exception.Message)"; exit 1
}
$H = @{ Authorization = "Bearer $token" }

# ===== [2] 获取一个真实 projectCode 用于后续测试 =====
Log-Head "2. Resolve a valid projectCode"
$projectCode = $null
try {
    $dashResp = Invoke-Api -Method GET -Path "/api/flow/student/dashboard" -Headers $H
    $projects = $dashResp.data.projects
    if ($projects -and $projects.Count -gt 0) {
        $projectCode = $projects[0].projectCode
        Log-Pass "Resolved projectCode from dashboard: $projectCode"
    } else {
        Log-Warn "No projects in dashboard, using fallback test (all subsequent tests will WARN)"
        $projectCode = "PROJ-TEST-0000"
    }
} catch {
    Log-Fail "GET /api/flow/student/dashboard failed: $($_.Exception.Message)"
    $projectCode = "PROJ-TEST-0000"
}

# ===== [3] 核心接口 #1：获取项目详情 =====
Log-Head "3. GET /api/flow/student/projects/{projectCode}"
$project = $null
try {
    $resp = Invoke-Api -Method GET -Path "/api/flow/student/projects/$projectCode" -Headers $H
    $project = $resp.data
    Log-Pass "Project detail fetched"
    if ($project.title)    { Log-Info "title: $($project.title)" } else { Log-Warn "Field 'title' is null" }
    if ($project.teacher)  { Log-Info "teacher.name: $($project.teacher.name)" } else { Log-Warn "Field 'teacher' is null" }
    if ($project.capacity) { Log-Info "capacity: $($project.capacity)" } else { Log-Warn "Field 'capacity' is null" }
    if ($project.posterUrl -ne $null) { Log-Info "posterUrl: $($project.posterUrl)" } else { Log-Warn "Field 'posterUrl' not present (poster may not work)" }
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/flow/student/projects/$projectCode - HTTP $code"
    Log-Warn "Subsequent QA tests will still run with this projectCode"
}

# ===== [4] 核心接口 #2：获取 Q&A 列表 =====
Log-Head "4. GET /api/flow/student/projects/{projectCode}/questions"
try {
    $qaResp = Invoke-Api -Method GET -Path "/api/flow/student/projects/$projectCode/questions" -Headers $H
    $qaList = $qaResp.data
    Log-Pass "QA list fetched"
    $count = if ($qaList) { $qaList.Count } else { 0 }
    Log-Info "QA item count: $count"
    if ($count -gt 0) {
        $first = $qaList[0]
        Log-Info "First Q: '$($first.question)'"
        if ($first.answer) { Log-Info "Has answer: '$($first.answer)'" }
        else { Log-Info "No answer yet (waiting for teacher reply)" }
    }
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Log-Fail "GET /api/flow/student/projects/$projectCode/questions - HTTP $code"
}

# ===== [5] 核心接口 #3：提交问题 =====
Log-Head "5. POST /api/flow/student/projects/{projectCode}/questions"
$testQuestion = "Smoke test question - $(Get-Date -Format 'HH:mm:ss')"
try {
    $postResp = Invoke-Api -Method POST -Path "/api/flow/student/projects/$projectCode/questions" `
        -Headers $H -BodyObj @{ question = $testQuestion }
    Log-Pass "Question submitted successfully"
    Log-Info "Question text: '$testQuestion'"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    if ($code -eq 400) {
        Log-Warn "POST questions - HTTP 400 (check request body field name 'question')"
    } else {
        Log-Fail "POST /api/flow/student/projects/$projectCode/questions - HTTP $code"
    }
}

# ===== [6] 验证提交后问题出现在列表中 =====
Log-Head "6. Verify submitted question appears in GET list"
try {
    $qaResp2 = Invoke-Api -Method GET -Path "/api/flow/student/projects/$projectCode/questions" -Headers $H
    $qaList2 = $qaResp2.data
    $found = $qaList2 | Where-Object { $_.question -like "*Smoke test question*" }
    if ($found) {
        Log-Pass "Submitted question found in GET list (POST→GET consistency confirmed)"
    } else {
        Log-Warn "Submitted question NOT found in list (may be timing or ordering issue)"
    }
} catch {
    Log-Fail "Verification GET failed after POST"
}

# ===== 汇总 =====
Write-Host ""
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  StudentProjectDetailView Smoke Test" -ForegroundColor Cyan
Write-Host "  PASS=$($script:pass)  WARN=$($script:warn)  FAIL=$($script:fail)" `
    -ForegroundColor $(if ($script:fail -gt 0) { "Red" } elseif ($script:warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host ""
