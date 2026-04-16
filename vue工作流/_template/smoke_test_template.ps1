# =============================================================
# 通用 PowerShell Smoke Test 模板
# 使用方法：
#   1. 复制本文件到 工作流/[页面名]/phase4_smoke_test.ps1
#   2. 在 "=== 页面专属测试 ===" 区域添加该页面的接口测试
#   3. 在项目根目录运行：
#      powershell -ExecutionPolicy Bypass -File 工作流\[页面名]\phase4_smoke_test.ps1
# =============================================================

param(
    [string]$BaseUrl   = "http://localhost:8080",
    [string]$StudentId = "kanon.zhang24",
    [string]$Password  = "Password123!"
)

# ===== 颜色输出工具函数（所有页面共用） =====
$script:pass = 0; $script:fail = 0; $script:warn = 0

function Log-Pass($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green;  $script:pass++ }
function Log-Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red;    $script:fail++ }
function Log-Warn($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow; $script:warn++ }
function Log-Info($msg) { Write-Host "       $msg" -ForegroundColor DarkGray }
function Log-Head($msg) { Write-Host "`n--- $msg ---" -ForegroundColor White }

function Test-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Desc,
        [hashtable]$Body = $null,
        [hashtable]$Headers = $null,
        [int[]]$ExpectedCodes = @(200),
        [scriptblock]$Validate = $null
    )
    $uri = "$BaseUrl$Path"
    $hdrs = if ($Headers) { $Headers } else { @{} }
    try {
        $params = @{ Uri = $uri; Method = $Method; Headers = $hdrs }
        if ($Body) { $params.Body = ($Body | ConvertTo-Json); $params.ContentType = "application/json" }
        $resp = Invoke-RestMethod @params
        Log-Pass "$Method $Path - $Desc"
        if ($Validate) { & $Validate $resp }
        return $resp
    } catch {
        $code = $_.Exception.Response.StatusCode.value__
        if ($code -in $ExpectedCodes) {
            Log-Warn "$Method $Path - HTTP $code (expected) - $Desc"
        } else {
            Log-Fail "$Method $Path - HTTP $code - $Desc"
        }
        return $null
    }
}

# ===== 认证（所有页面共用） =====
Write-Host "=== Smoke Test: $($MyInvocation.MyCommand.Name) ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl" -ForegroundColor Cyan

Log-Head "Authentication"
$tokenResp = Test-Api -Method POST -Path "/api/auth/login" `
    -Body @{ loginId = $StudentId; password = $Password } `
    -Desc "Student Login"

if (-not $tokenResp) { Write-Host "Cannot proceed without token." -ForegroundColor Red; exit 1 }
$token = $tokenResp.data.token
if (-not $token) { Write-Host "No token in response. Raw: $($tokenResp | ConvertTo-Json -Depth 2)" -ForegroundColor Red; exit 1 }
Log-Info "Identity: $($tokenResp.data.identity)"

$authHeaders = @{ Authorization = "Bearer $token" }

# =================================================================
# ===       在此处添加页面专属测试（复制下方示例块修改）         ===
# =================================================================

# 示例：
# Log-Head "Example Page - Project List"
# $r = Test-Api -Method GET -Path "/api/flow/student/dashboard" -Desc "Get student dashboard" -Headers $authHeaders -Validate {
#     param($resp)
#     if ($resp.data.projects) { Log-Info "Projects found: $($resp.data.projects.Count)" }
#     else { Log-Warn "No projects in response" }
# }

# =================================================================

# ===== 汇总 =====
Write-Host ""
Write-Host "=======================================" -ForegroundColor Cyan
Write-Host "  RESULT: PASS=$($script:pass)  WARN=$($script:warn)  FAIL=$($script:fail)" `
    -ForegroundColor $(if ($script:fail -gt 0) { "Red" } elseif ($script:warn -gt 0) { "Yellow" } else { "Green" })
Write-Host "=======================================" -ForegroundColor Cyan
