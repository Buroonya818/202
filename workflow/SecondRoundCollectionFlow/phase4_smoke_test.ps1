param(
    [int]$Port = 18082,
    [switch]$SkipCompile,
    [switch]$SkipFrontendBuild,
    [switch]$KeepDatabase,
    [string]$MavenCommand = "",
    [string]$LogPath = ""
)

$ErrorActionPreference = 'Stop'

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$backendDir = Join-Path $repoRoot 'backend'
$frontendDir = Join-Path $repoRoot 'frontend\cpt202-frontend'
$stamp = Get-Date -Format 'yyyyMMddHHmmss'
$dbName = "phase4-smoke-db-$stamp"
$dbUrl = "jdbc:h2:file:./target/$dbName;MODE=MYSQL;DB_CLOSE_DELAY=-1"
$serverOutLog = Join-Path $backendDir 'target\phase4-smoke-server.out.log'
$serverErrLog = Join-Path $backendDir 'target\phase4-smoke-server.err.log'
New-Item -ItemType Directory -Force -Path (Join-Path $backendDir 'target') | Out-Null

if ([string]::IsNullOrWhiteSpace($LogPath)) {
    $LogPath = Join-Path $PSScriptRoot 'phase4_smoke_latest.log'
}

$pass = 0
$fail = 0
$serverProcess = $null

function Write-SmokeLog {
    param(
        [Parameter(Mandatory = $true)][string]$Level,
        [Parameter(Mandatory = $true)][string]$Message,
        [ConsoleColor]$Color = [ConsoleColor]::Gray
    )

    $line = "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') [$Level] $Message"
    Add-Content -Path $LogPath -Value $line -Encoding UTF8
    Write-Host $line -ForegroundColor $Color
}

function Log-Pass {
    param([Parameter(Mandatory = $true)][string]$Message)
    $script:pass++
    Write-SmokeLog -Level 'PASS' -Message $Message -Color Green
}

function Log-Fail {
    param([Parameter(Mandatory = $true)][string]$Message)
    $script:fail++
    Write-SmokeLog -Level 'FAIL' -Message $Message -Color Red
}

function Log-Step {
    param([Parameter(Mandatory = $true)][string]$Message)
    Write-SmokeLog -Level 'STEP' -Message $Message -Color Cyan
}

function Resolve-MavenCommand {
    if (-not [string]::IsNullOrWhiteSpace($MavenCommand)) {
        return $MavenCommand
    }

    $wrapper = Join-Path $backendDir 'mvnw.cmd'
    if (Test-Path $wrapper) {
        return $wrapper
    }

    return 'mvn.cmd'
}

function Invoke-External {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [Parameter(Mandatory = $true)][string[]]$Arguments,
        [Parameter(Mandatory = $true)][string]$WorkingDirectory,
        [Parameter(Mandatory = $true)][string]$Context
    )

    Log-Step $Context
    Push-Location $WorkingDirectory
    try {
        & $FilePath @Arguments
        if ($LASTEXITCODE -ne 0) {
            throw "$Context failed with exit code $LASTEXITCODE"
        }
    } finally {
        Pop-Location
    }
    Log-Pass $Context
}

function ConvertTo-JsonBody {
    param($Body)
    if ($null -eq $Body) {
        return $null
    }
    return ($Body | ConvertTo-Json -Depth 10 -Compress)
}

function Invoke-ApiJson {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [string]$Token,
        $Body
    )

    $headers = @{}
    if (-not [string]::IsNullOrWhiteSpace($Token)) {
        $headers.Authorization = "Bearer $Token"
    }

    $params = @{
        Uri = "http://127.0.0.1:$Port$Path"
        Method = $Method
        Headers = $headers
        TimeoutSec = 20
    }

    if ($null -ne $Body) {
        $params.ContentType = 'application/json'
        $params.Body = ConvertTo-JsonBody $Body
    }

    return Invoke-RestMethod @params
}

function Assert-True {
    param(
        [Parameter(Mandatory = $true)][bool]$Condition,
        [Parameter(Mandatory = $true)][string]$Message
    )

    if (-not $Condition) {
        throw "Assertion failed: $Message"
    }
    Log-Pass $Message
}

function Login-As {
    param(
        [Parameter(Mandatory = $true)][string]$Username,
        [Parameter(Mandatory = $true)][string]$Password
    )

    $response = Invoke-ApiJson -Method POST -Path '/api/auth/login' -Body @{
        loginId = $Username
        password = $Password
    }

    Assert-True -Condition ($response.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($response.data.token)) -Message "login $Username"
    return [string]$response.data.token
}

function Wait-BackendReady {
    Log-Step "wait for backend on port $Port"
    for ($i = 0; $i -lt 90; $i++) {
        try {
            $response = Invoke-ApiJson -Method POST -Path '/api/auth/login' -Body @{
                loginId = 'ADMIN'
                password = 'Xjtu2026!'
            }
            if ($response.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($response.data.token)) {
                Log-Pass 'backend ready and seed data loaded'
                return
            }
            Start-Sleep -Seconds 2
        } catch {
            Start-Sleep -Seconds 2
        }
    }

    throw "Backend did not become ready on port $Port. See $serverOutLog and $serverErrLog."
}

function Stop-ProcessTree {
    param([int]$ProcessId)

    $children = Get-CimInstance Win32_Process -Filter "ParentProcessId=$ProcessId" -ErrorAction SilentlyContinue
    foreach ($child in $children) {
        Stop-ProcessTree -ProcessId ([int]$child.ProcessId)
    }

    Stop-Process -Id $ProcessId -Force -ErrorAction SilentlyContinue
}

function Cleanup-TemporaryDatabase {
    if ($KeepDatabase) {
        Write-SmokeLog -Level 'INFO' -Message "Keeping temporary DB files for inspection: backend/target/$dbName*" -Color Yellow
        return
    }

    $targetRoot = (Resolve-Path (Join-Path $backendDir 'target')).Path
    $files = Get-ChildItem -Path $targetRoot -Force | Where-Object { $_.Name -like "$dbName*" }
    foreach ($file in $files) {
        if (-not $file.FullName.StartsWith($targetRoot, [StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing to delete outside backend/target: $($file.FullName)"
        }
        Remove-Item -LiteralPath $file.FullName -Force
    }
    Write-SmokeLog -Level 'INFO' -Message "Removed $($files.Count) temporary DB file(s)" -Color DarkGray
}

function Start-IsolatedBackend {
    param([Parameter(Mandatory = $true)][string]$Maven)

    Log-Step "start backend with isolated H2 DB $dbName"
    $escapedMaven = $Maven.Replace("'", "''")
    $command = @"
`$env:SERVER_PORT='$Port'
`$env:SPRING_DATASOURCE_URL='$dbUrl'
`$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME='org.h2.Driver'
`$env:SPRING_DATASOURCE_USERNAME='sa'
`$env:SPRING_DATASOURCE_PASSWORD=''
& '$escapedMaven' spring-boot:run
"@

    $script:serverProcess = Start-Process -FilePath powershell.exe `
        -ArgumentList '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', $command `
        -WorkingDirectory $backendDir `
        -RedirectStandardOutput $serverOutLog `
        -RedirectStandardError $serverErrLog `
        -PassThru `
        -WindowStyle Hidden

    Write-SmokeLog -Level 'INFO' -Message "Backend launcher PID: $($script:serverProcess.Id)" -Color DarkGray
}

function Run-SecondRoundSmoke {
    Log-Step 'authentication'
    $adminToken = Login-As -Username 'ADMIN' -Password 'Xjtu2026!'
    $teacherToken = Login-As -Username 'prof.wang' -Password 'Password123!'
    $studentToken = Login-As -Username 'kanon.zhang24' -Password 'Password123!'

    Log-Step 'normal round preconditions'
    $teacherBefore = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $teacherToken
    Assert-True -Condition (-not $teacherBefore.data.policy.secondRoundEnabled) -Message 'teacher dashboard starts in normal round'
    $projects = @($teacherBefore.data.projects | Where-Object { [int]$_.capacity -gt [int]$_.currentMembers })
    Assert-True -Condition ($projects.Count -ge 2) -Message 'seed teacher has at least two underfilled projects'
    $projectCode = $projects[0].projectCode
    $secondProjectCode = $projects[1].projectCode

    $preOpenAttempt = Invoke-ApiJson -Method POST -Path "/api/flow/teacher/projects/$projectCode/second-round-request" -Token $teacherToken
    Assert-True -Condition ($preOpenAttempt.code -eq 400 -and $preOpenAttempt.message -like '*Admin must initialize*') -Message 'teacher cannot open project collection before admin global opening'

    $adminBefore = Invoke-ApiJson -Method GET -Path '/api/admin/dashboard' -Token $adminToken
    Assert-True -Condition (-not $adminBefore.data.policy.secondRoundEnabled) -Message 'admin dashboard global second round initially disabled'
    Assert-True -Condition (@($adminBefore.data.vacancyProjects | Where-Object { $_.secondRoundRequested }).Count -eq 0) -Message 'no project-level collection is open before admin initialization'

    Log-Step 'global second-round initialization'
    $init = Invoke-ApiJson -Method POST -Path '/api/admin/second-round/initialize' -Token $adminToken
    Assert-True -Condition ($init.code -eq 200) -Message 'admin can initialize global collection with zero project-level openings'

    $studentBeforeProjectOpen = Invoke-ApiJson -Method GET -Path '/api/flow/student/projects' -Token $studentToken
    Assert-True -Condition ([bool]$studentBeforeProjectOpen.data.summary.secondRoundMode) -Message 'student hall enters second-round mode after global opening'
    Assert-True -Condition (@($studentBeforeProjectOpen.data.projects).Count -eq 0) -Message 'student hall hides unopened projects after global opening'

    Log-Step 'project-level collection opening'
    $teacherAfterInit = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $teacherToken
    Assert-True -Condition ([bool]$teacherAfterInit.data.policy.secondRoundEnabled) -Message 'teacher dashboard sees global collection enabled'
    $projectAfterInit = $teacherAfterInit.data.projects | Where-Object { $_.projectCode -eq $projectCode } | Select-Object -First 1
    Assert-True -Condition (-not $projectAfterInit.secondRoundRequested) -Message 'project remains closed until teacher opens it'

    $openProject = Invoke-ApiJson -Method POST -Path "/api/flow/teacher/projects/$projectCode/second-round-request" -Token $teacherToken
    Assert-True -Condition ($openProject.code -eq 200) -Message 'teacher can open an underfilled project after admin global opening'
    $openSecondProject = Invoke-ApiJson -Method POST -Path "/api/flow/teacher/projects/$secondProjectCode/second-round-request" -Token $teacherToken
    Assert-True -Condition ($openSecondProject.code -eq 200) -Message 'teacher can open another underfilled project after admin global opening'

    $teacherAfterOpen = Invoke-ApiJson -Method GET -Path '/api/flow/teacher/dashboard' -Token $teacherToken
    $openedProject = $teacherAfterOpen.data.projects | Where-Object { $_.projectCode -eq $projectCode } | Select-Object -First 1
    Assert-True -Condition ([bool]$openedProject.secondRoundRequested) -Message 'teacher-opened project persists project-level collection flag'

    Log-Step 'student second-round application'
    $studentAfterProjectOpen = Invoke-ApiJson -Method GET -Path '/api/flow/student/projects' -Token $studentToken
    $visibleCodes = @($studentAfterProjectOpen.data.projects | ForEach-Object { $_.projectCode })
    Assert-True -Condition ($visibleCodes -contains $projectCode) -Message 'student hall shows teacher-opened collection project'
    Assert-True -Condition (@($studentAfterProjectOpen.data.projects | Where-Object { -not $_.secondRoundProject }).Count -eq 0) -Message 'student hall only returns collection projects in second-round mode'

    $resumeMetadata = @($studentAfterProjectOpen.data.student.resumeMetadata)
    Assert-True -Condition ($resumeMetadata.Count -gt 0 -and -not [string]::IsNullOrWhiteSpace([string]$resumeMetadata[0].url)) -Message 'student hall response exposes resume metadata for application submission'
    $resume = [string]$resumeMetadata[0].url
    $apply = Invoke-ApiJson -Method POST -Path '/api/flow/student/applications' -Token $studentToken -Body @{
        projectCode = $projectCode
        selectedResumeUrl = $resume
        motivation = 'Phase 4 smoke test.'
        groupLeaderRequest = $false
    }
    Assert-True -Condition ($apply.code -eq 200) -Message 'student can submit application to opened collection project'

    $apps = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $studentToken
    $created = $apps.data.applications | Where-Object { $_.projectCode -eq $projectCode } | Select-Object -First 1
    Assert-True -Condition ([bool]$created.secondRoundApplication) -Message 'application submitted after project opening is marked second-round'

    $secondApply = Invoke-ApiJson -Method POST -Path '/api/flow/student/applications' -Token $studentToken -Body @{
        projectCode = $secondProjectCode
        selectedResumeUrl = $resume
        motivation = 'Second preference should be blocked.'
        groupLeaderRequest = $false
    }
    Assert-True -Condition ($secondApply.code -eq 400 -and $secondApply.message -like '*only submit one second-round preference*') -Message 'second-round application remains limited to one preference'

    Log-Step 'teacher second-round direct acceptance'
    $teacherWithCandidate = Invoke-ApiJson -Method GET -Path "/api/flow/teacher/dashboard?projectCode=$projectCode" -Token $teacherToken
    $candidate = $teacherWithCandidate.data.applications |
        Where-Object { $_.projectCode -eq $projectCode -and [bool]$_.secondRoundApplication } |
        Select-Object -First 1
    Assert-True -Condition ($null -ne $candidate -and $null -ne $candidate.applicationId) -Message 'teacher dashboard exposes second-round applicant'

    $offer = Invoke-ApiJson -Method POST -Path '/api/flow/teacher/offers' -Token $teacherToken -Body @{
        projectCode = $projectCode
        offerApplicationIds = @([long]$candidate.applicationId)
        waitlistApplicationIds = @()
        rejectApplicationIds = @()
    }
    Assert-True -Condition ($offer.code -eq 200) -Message 'teacher can directly accept a second-round application'

    $appsAfterOffer = Invoke-ApiJson -Method GET -Path '/api/flow/student/applications' -Token $studentToken
    $accepted = $appsAfterOffer.data.applications |
        Where-Object { $_.projectCode -eq $projectCode } |
        Select-Object -First 1
    Assert-True -Condition ($accepted.status -eq 'ACCEPTED') -Message 'second-round direct acceptance marks application accepted'

    $workspace = Invoke-ApiJson -Method GET -Path '/api/flow/student/workspace' -Token $studentToken
    $workspaceProject = $workspace.data.activeProjects |
        Where-Object { $_.projectCode -eq $projectCode } |
        Select-Object -First 1
    Assert-True -Condition ($null -ne $workspaceProject) -Message 'second-round direct acceptance creates workspace membership'
}

New-Item -ItemType Directory -Force -Path (Split-Path $LogPath -Parent) | Out-Null
Set-Content -Path $LogPath -Value "Phase 4 smoke started at $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')" -Encoding UTF8

$maven = Resolve-MavenCommand
try {
    if (-not $SkipCompile) {
        Invoke-External -FilePath $maven -Arguments @('-DskipTests', 'compile') -WorkingDirectory $backendDir -Context 'backend compile'
    }

    if (-not $SkipFrontendBuild) {
        Invoke-External -FilePath 'npm.cmd' -Arguments @('run', 'build') -WorkingDirectory $frontendDir -Context 'frontend build'
    }

    Start-IsolatedBackend -Maven $maven
    Wait-BackendReady
    Run-SecondRoundSmoke
} catch {
    Log-Fail $_.Exception.Message
} finally {
    if ($null -ne $serverProcess -and -not $serverProcess.HasExited) {
        Log-Step "stop backend launcher PID $($serverProcess.Id)"
        Stop-ProcessTree -ProcessId $serverProcess.Id
    }
    Cleanup-TemporaryDatabase
    Write-SmokeLog -Level 'SUMMARY' -Message "PASS: $pass | FAIL: $fail | LOG: $LogPath" -Color $(if ($fail -gt 0) { 'Red' } else { 'Green' })
}

if ($fail -gt 0) {
    exit 1
}
