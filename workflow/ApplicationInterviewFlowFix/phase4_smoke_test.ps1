param(
    [string]$BaseUrl = "http://127.0.0.1:8082",
    [string]$FrontendUrl = "http://127.0.0.1:5174",
    [switch]$SkipBrowserSmoke
)

$ErrorActionPreference = 'Stop'

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$frontendDir = Join-Path $repoRoot 'frontend\cpt202-frontend'
$browserScript = Join-Path $repoRoot 'workflow\ApplicationInterviewFlowFix\phase4_browser_smoke_test.mjs'
$frontendOutLog = Join-Path $frontendDir 'smoke-5174.out.log'
$frontendErrLog = Join-Path $frontendDir 'smoke-5174.err.log'
$frontendPid = $null
$startedFrontend = $false

$candidateStudents = @(
    'kanon.zhang24',
    'li.hua24',
    'yuki.chen24',
    'ethan.li24',
    'mia.wang24',
    'aaron.zhou24',
    'irene.sun24',
    'kevin.xu24',
    'nora.gu24',
    'ian.he24',
    'zoe.liu24',
    'felix.gao24',
    'celine.fan24',
    'oscar.ren24'
)

$pass = 0
$fail = 0
$warn = 0

function Log-Pass($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green; $script:pass++ }
function Log-Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red; $script:fail++ }
function Log-Warn($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow; $script:warn++ }
function Log-Step($msg) { Write-Host "`n=== $msg ===" -ForegroundColor Cyan }
function Log-Info($msg) { Write-Host "      $msg" -ForegroundColor DarkGray }

function ConvertTo-JsonBody($body) {
    if ($null -eq $body) {
        return $null
    }
    return ($body | ConvertTo-Json -Depth 10 -Compress)
}

function Invoke-ApiJson {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [string]$Token,
        $Body
    )

    $headers = @{}
    if ($Token) {
        $headers.Authorization = "Bearer $Token"
    }

    $params = @{
        Uri = "$BaseUrl$Path"
        Method = $Method
        Headers = $headers
    }

    if ($null -ne $Body) {
        $params.ContentType = 'application/json'
        $params.Body = ConvertTo-JsonBody $Body
    }

    return Invoke-RestMethod @params
}

function Assert-ResultSuccess {
    param(
        [Parameter(Mandatory = $true)]$Response,
        [Parameter(Mandatory = $true)][string]$Context
    )

    if ($Response.code -ne 200) {
        throw "$Context failed: [$($Response.code)] $($Response.message)"
    }
    Log-Pass $Context
}

function Assert-ResultFailure {
    param(
        [Parameter(Mandatory = $true)]$Response,
        [Parameter(Mandatory = $true)][int]$Code,
        [Parameter(Mandatory = $true)][string]$Message,
        [Parameter(Mandatory = $true)][string]$Context
    )

    if ($Response.code -ne $Code -or $Response.message -ne $Message) {
        throw "$Context expected [$Code] $Message but got [$($Response.code)] $($Response.message)"
    }
    Log-Pass $Context
}

function Login-User {
    param(
        [Parameter(Mandatory = $true)][string]$Username,
        [string]$Password = 'Password123!'
    )

    $response = Invoke-ApiJson -Method POST -Path '/api/auth/login' -Body @{
        loginId = $Username
        password = $Password
    }

    if ($response.code -ne 200 -or [string]::IsNullOrWhiteSpace($response.data.token)) {
        throw "Login failed for ${Username}: [$($response.code)] $($response.message)"
    }

    return $response
}

function Get-StudentContext {
    param(
        [Parameter(Mandatory = $true)][string]$Username
    )

    $login = Login-User -Username $Username
    $token = $login.data.token
    $me = Invoke-ApiJson -Method GET -Path '/api/auth/me' -Token $token
    $applications = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $token

    return [pscustomobject]@{
        Username = $Username
        Password = 'Password123!'
        Token = $token
        Name = $me.data.name
        ResumeUrl = $me.data.resumeLinks[0]
        Applications = $applications
    }
}

function Get-FreshStudent {
    param(
        [string[]]$Excluded = @()
    )

    foreach ($username in $candidateStudents) {
        if ($Excluded -contains $username) {
            continue
        }

        $context = Get-StudentContext -Username $username
        $summary = $context.Applications.data.summary
        if (-not $summary.hasAcceptedOffer -and $summary.activeApplicationCount -eq 0) {
            return $context
        }
    }

    throw 'No fresh student account available. Restart the isolated smoke backend or expand the candidate list.'
}

function Get-TeacherContext {
    param(
        [Parameter(Mandatory = $true)][string]$Username
    )

    $login = Login-User -Username $Username
    $token = $login.data.token
    $dashboard = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $token
    if ($dashboard.code -ne 200) {
        throw "Teacher dashboard fetch failed for ${Username}: [$($dashboard.code)] $($dashboard.message)"
    }

    return [pscustomobject]@{
        Username = $Username
        Password = 'Password123!'
        Token = $token
        Dashboard = $dashboard
    }
}

function Get-ApplicationByProjectCode {
    param(
        [Parameter(Mandatory = $true)]$ApplicationsResponse,
        [Parameter(Mandatory = $true)][string]$ProjectCode
    )

    return $ApplicationsResponse.data.applications | Where-Object { $_.projectCode -eq $ProjectCode } | Select-Object -First 1
}

function Get-ApplicationIds {
    param(
        [Parameter(Mandatory = $true)]$TeacherDashboardResponse
    )

    return @($TeacherDashboardResponse.data.applications | ForEach-Object { [int64]$_.applicationId })
}

function Submit-StudentApplication {
    param(
        [Parameter(Mandatory = $true)]$Student,
        [Parameter(Mandatory = $true)][string]$ProjectCode,
        [Parameter(Mandatory = $true)][string]$Motivation
    )

    $result = Invoke-ApiJson -Method POST -Path '/api/flow/student/applications' -Token $Student.Token -Body @{
        projectCode = $ProjectCode
        selectedResumeUrl = $Student.ResumeUrl
        motivation = $Motivation
        groupLeaderRequest = $false
    }
    Assert-ResultSuccess -Response $result -Context "Student $($Student.Username) submits application to $ProjectCode"

    $applications = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $Student.Token
    $application = Get-ApplicationByProjectCode -ApplicationsResponse $applications -ProjectCode $ProjectCode
    if ($null -eq $application) {
        throw "Application not found after submission for $($Student.Username) -> $ProjectCode"
    }

    return $application
}

function Ensure-UrlReady {
    param(
        [Parameter(Mandatory = $true)][string]$Url,
        [int]$TimeoutSeconds = 20
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 5
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                return
            }
        } catch {
        }
        Start-Sleep -Milliseconds 500
    }

    throw "Timed out waiting for $Url"
}

function Start-SmokeFrontend {
    if (Test-NetConnection -ComputerName 127.0.0.1 -Port 5174 -InformationLevel Quiet) {
        Log-Info 'Frontend smoke server is already listening on 5174; reusing it.'
        return
    }

    if (Test-Path $frontendOutLog) { Remove-Item $frontendOutLog -Force }
    if (Test-Path $frontendErrLog) { Remove-Item $frontendErrLog -Force }

    $process = Start-Process -FilePath 'C:\WINDOWS\System32\WindowsPowerShell\v1.0\powershell.exe' `
        -WindowStyle Hidden `
        -WorkingDirectory $frontendDir `
        -RedirectStandardOutput $frontendOutLog `
        -RedirectStandardError $frontendErrLog `
        -ArgumentList '-NoProfile','-Command','npm.cmd run dev -- --config vite.smoke.config.js --host 127.0.0.1 --port 5174' `
        -PassThru

    $script:frontendPid = $process.Id
    $script:startedFrontend = $true
    Ensure-UrlReady -Url "$FrontendUrl/login" -TimeoutSeconds 30
    Log-Pass 'Temporary smoke frontend started on 5174'
}

function Stop-SmokeFrontend {
    if ($script:startedFrontend -and $script:frontendPid) {
        try {
            taskkill /PID $script:frontendPid /T /F | Out-Null
            Log-Info "Stopped temporary frontend PID $($script:frontendPid)"
        } catch {
            Log-Warn "Failed to stop temporary frontend PID $($script:frontendPid): $($_.Exception.Message)"
        }
    }
}

try {
    Write-Host ""
    Write-Host "=== ApplicationInterviewFlowFix Smoke Test ===" -ForegroundColor Cyan
    Write-Host "API: $BaseUrl" -ForegroundColor Cyan
    if (-not $SkipBrowserSmoke) {
        Write-Host "UI : $FrontendUrl" -ForegroundColor Cyan
    }

    Log-Step 'Environment'
    $sunTeacher = Get-TeacherContext -Username 'prof.sun'
    $wangTeacher = Get-TeacherContext -Username 'prof.wang'
    $acceptedStudent = Get-FreshStudent
    $pendingStudent = Get-FreshStudent -Excluded @($acceptedStudent.Username)

    $sunProject = $sunTeacher.Dashboard.data.projects | Select-Object -First 1
    $wangProject = $wangTeacher.Dashboard.data.projects | Select-Object -First 1
    if ($null -eq $sunProject -or $null -eq $wangProject) {
        throw 'Teacher smoke projects are missing. Ensure the isolated smoke backend is running with seed data.'
    }

    Log-Pass "Picked accepted-offer student: $($acceptedStudent.Username)"
    Log-Pass "Picked interview-pending student: $($pendingStudent.Username)"
    Log-Info "Sun project : $($sunProject.projectCode) / $($sunProject.title)"
    Log-Info "Wang project: $($wangProject.projectCode) / $($wangProject.title)"

    Log-Step 'Seed applications'
    $acceptedSunApplication = Submit-StudentApplication -Student $acceptedStudent -ProjectCode $sunProject.projectCode -Motivation 'Smoke flow accepted-offer application for Sun.'
    $acceptedWangApplication = Submit-StudentApplication -Student $acceptedStudent -ProjectCode $wangProject.projectCode -Motivation 'Smoke flow auto-close application for Wang.'
    $pendingSunApplication = Submit-StudentApplication -Student $pendingStudent -ProjectCode $sunProject.projectCode -Motivation 'Smoke flow interview metadata application for Sun.'

    Log-Step 'Teacher scheduling validation'
    $duplicateSlots = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/schedule' -Token $sunTeacher.Token -Body @{
        applicationIds = @($pendingSunApplication.applicationId)
        mode = 'online'
        locationOrLink = 'https://meeting.example/duplicate'
        slots = @('2026-05-03 10:00:00', '2026-05-03 10:00:00')
    }
    Assert-ResultFailure -Response $duplicateSlots -Code 400 -Message 'Duplicate interview slots are not allowed' -Context 'Duplicate candidate slots rejected'

    $tooManySlots = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/schedule' -Token $sunTeacher.Token -Body @{
        applicationIds = @($pendingSunApplication.applicationId)
        mode = 'online'
        locationOrLink = 'https://meeting.example/too-many'
        slots = @(
            '2026-05-03 10:00:00',
            '2026-05-03 10:30:00',
            '2026-05-03 11:00:00',
            '2026-05-03 11:30:00',
            '2026-05-03 12:00:00',
            '2026-05-03 12:30:00'
        )
    }
    Assert-ResultFailure -Response $tooManySlots -Code 400 -Message 'No more than 5 candidate interview slots are allowed' -Context 'More than five candidate slots rejected'

    $missingOnlineLink = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/schedule' -Token $sunTeacher.Token -Body @{
        applicationIds = @($pendingSunApplication.applicationId)
        mode = 'online'
        locationOrLink = ''
        slots = @('2026-05-03 10:00:00', '2026-05-03 10:30:00')
    }
    Assert-ResultFailure -Response $missingOnlineLink -Code 400 -Message 'Online interviews require a meeting link' -Context 'Online interview without meeting link rejected'

    Log-Step 'Valid interview schedule for pending student'
    $pendingSchedule = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/schedule' -Token $sunTeacher.Token -Body @{
        applicationIds = @($pendingSunApplication.applicationId)
        mode = 'online'
        locationOrLink = 'https://meeting.example/ui-smoke'
        slots = @('2026-05-03 10:00:00', '2026-05-03 10:30:00')
    }
    Assert-ResultSuccess -Response $pendingSchedule -Context 'Valid schedule for pending interview student'

    $pendingApplications = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $pendingStudent.Token
    $pendingApplicationView = Get-ApplicationByProjectCode -ApplicationsResponse $pendingApplications -ProjectCode $sunProject.projectCode
    if ($pendingApplicationView.interviewMode -ne 'online' `
        -or $pendingApplicationView.interviewLocationOrLink -ne 'https://meeting.example/ui-smoke' `
        -or $pendingApplicationView.interviewSlots.Count -ne 2) {
        throw 'Pending student application did not return the expected interview metadata.'
    }
    Log-Pass 'Student applications API returns real interview mode/link/slots'

    Log-Step 'Accepted-offer chain'
    $acceptedSchedule = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/schedule' -Token $sunTeacher.Token -Body @{
        applicationIds = @($acceptedSunApplication.applicationId)
        mode = 'online'
        locationOrLink = 'https://meeting.example/accepted-flow'
        slots = @('2026-05-04 09:00:00', '2026-05-04 09:30:00')
    }
    Assert-ResultSuccess -Response $acceptedSchedule -Context 'Schedule accepted-offer student interview'

    $acceptInterview = Invoke-ApiJson -Method POST -Path "/api/flow/student/applications/$($acceptedSunApplication.applicationId)/interview-response" -Token $acceptedStudent.Token -Body @{
        accepted = $true
        selectedSlot = '2026-05-04 09:00:00'
    }
    Assert-ResultSuccess -Response $acceptInterview -Context 'Student accepts an interview slot'

    $issueOffer = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/offers' -Token $sunTeacher.Token -Body @{
        projectCode = $sunProject.projectCode
        offerApplicationIds = @($acceptedSunApplication.applicationId)
    }
    Assert-ResultSuccess -Response $issueOffer -Context 'Teacher issues a provisional offer'

    $acceptOffer = Invoke-ApiJson -Method POST -Path "/api/flow/student/applications/$($acceptedSunApplication.applicationId)/offer-response" -Token $acceptedStudent.Token -Body @{
        accepted = $true
    }
    Assert-ResultSuccess -Response $acceptOffer -Context 'Student accepts the offer'

    $acceptedApplications = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $acceptedStudent.Token
    $acceptedSummary = $acceptedApplications.data.summary
    $acceptedSunView = Get-ApplicationByProjectCode -ApplicationsResponse $acceptedApplications -ProjectCode $sunProject.projectCode
    $acceptedWangView = Get-ApplicationByProjectCode -ApplicationsResponse $acceptedApplications -ProjectCode $wangProject.projectCode

    if (-not $acceptedSummary.hasAcceptedOffer -or $acceptedSummary.activeApplicationCount -ne 0 -or $acceptedSummary.applicationSlotLimit -ne 0) {
        throw 'Accepted-offer student summary did not lock correctly.'
    }
    if ($acceptedSunView.status -ne 'ACCEPTED' -or $acceptedWangView.status -ne 'REJECTED') {
        throw 'Accepted-offer chain did not end with ACCEPTED + auto-REJECTED states.'
    }
    Log-Pass 'Accepted-offer student summary and cross-application auto-close are correct'

    $sunDashboardAfterAccept = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $sunTeacher.Token
    $wangDashboardAfterAccept = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $wangTeacher.Token
    if ((Get-ApplicationIds -TeacherDashboardResponse $sunDashboardAfterAccept) -contains [int64]$acceptedSunApplication.applicationId) {
        throw 'Accepted application is still visible in the Sun processing list.'
    }
    if ((Get-ApplicationIds -TeacherDashboardResponse $wangDashboardAfterAccept) -contains [int64]$acceptedWangApplication.applicationId) {
        throw 'Auto-rejected Wang application is still visible in the Wang processing list.'
    }
    Log-Pass 'Teacher processing lists hide accepted and auto-rejected applications'

    $illegalReject = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/offers' -Token $sunTeacher.Token -Body @{
        projectCode = $sunProject.projectCode
        rejectApplicationIds = @($acceptedSunApplication.applicationId)
    }
    Assert-ResultFailure -Response $illegalReject -Code 400 -Message 'Accepted applications cannot be rejected now' -Context 'Teacher cannot reject an accepted application'

    if (-not $SkipBrowserSmoke) {
        if ($BaseUrl -notin @('http://127.0.0.1:8082', 'http://localhost:8082')) {
            throw 'Browser smoke currently assumes the frontend proxy points to backend port 8082.'
        }

        Log-Step 'Browser smoke'
        Start-SmokeFrontend

        $env:SMOKE_FRONTEND_URL = $FrontendUrl
        $env:SMOKE_ACCEPTED_USER = $acceptedStudent.Username
        $env:SMOKE_ACCEPTED_PASSWORD = $acceptedStudent.Password
        $env:SMOKE_ACCEPTED_STUDENT_NAME = $acceptedStudent.Name
        $env:SMOKE_INTERVIEW_USER = $pendingStudent.Username
        $env:SMOKE_INTERVIEW_PASSWORD = $pendingStudent.Password
        $env:SMOKE_INTERVIEW_STUDENT_NAME = $pendingStudent.Name
        $env:SMOKE_TEACHER_USER = $sunTeacher.Username
        $env:SMOKE_TEACHER_PASSWORD = $sunTeacher.Password
        $env:SMOKE_INTERVIEW_PROJECT_TITLE = $sunProject.title
        $env:SMOKE_INTERVIEW_LINK = 'https://meeting.example/ui-smoke'
        $env:SMOKE_INTERVIEW_SLOT_ONE_DISPLAY = '03/05/2026 10:00'
        $env:SMOKE_INTERVIEW_SLOT_TWO_DISPLAY = '03/05/2026 10:30'

        try {
            node $browserScript
            if ($LASTEXITCODE -ne 0) {
                throw 'Browser smoke script failed.'
            }
            Log-Pass 'Browser smoke script passed'
        } finally {
            Remove-Item Env:SMOKE_FRONTEND_URL -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_ACCEPTED_USER -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_ACCEPTED_PASSWORD -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_ACCEPTED_STUDENT_NAME -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_USER -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_PASSWORD -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_STUDENT_NAME -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_TEACHER_USER -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_TEACHER_PASSWORD -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_PROJECT_TITLE -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_LINK -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_SLOT_ONE_DISPLAY -ErrorAction SilentlyContinue
            Remove-Item Env:SMOKE_INTERVIEW_SLOT_TWO_DISPLAY -ErrorAction SilentlyContinue
        }
    }
} catch {
    Log-Fail $_.Exception.Message
    throw
} finally {
    Stop-SmokeFrontend
    Write-Host ""
    Write-Host "=======================================" -ForegroundColor Cyan
    Write-Host "  APPLICATIONINTERVIEWFLOWFIX SUMMARY" -ForegroundColor Cyan
    Write-Host "  PASS: $pass  |  WARN: $warn  |  FAIL: $fail" -ForegroundColor $(if ($fail -gt 0) { "Red" } elseif ($warn -gt 0) { "Yellow" } else { "Green" })
    Write-Host "=======================================" -ForegroundColor Cyan
}
