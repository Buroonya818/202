$ErrorActionPreference = "Stop"

function Assert-Text {
    param(
        [string]$FilePath,
        [string]$ExpectedText,
        [string]$Label
    )

    $content = Get-Content -Raw -Encoding UTF8 $FilePath
    if (-not $content.Contains($ExpectedText)) {
        throw "[FAIL] $Label"
    }

    Write-Host "[PASS] $Label"
}

function Assert-OrderedText {
    param(
        [string]$FilePath,
        [string[]]$OrderedTexts,
        [string]$Label
    )

    $content = Get-Content -Raw -Encoding UTF8 $FilePath
    $lastIndex = -1

    foreach ($text in $OrderedTexts) {
        $index = $content.IndexOf($text)
        if ($index -lt 0 -or $index -lt $lastIndex) {
            throw "[FAIL] $Label"
        }
        $lastIndex = $index
    }

    Write-Host "[PASS] $Label"
}

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$frontendRoot = Join-Path $repoRoot "frontend\cpt202-frontend"
$backendRoot = Join-Path $repoRoot "backend"
$routerFile = Join-Path $frontendRoot "src\router\index.js"
$dashboardFile = Join-Path $frontendRoot "src\views\teacher\TeacherDashboard.vue"
$candidateFile = Join-Path $frontendRoot "src\views\teacher\TeacherCandidateProfileView.vue"
$teacherBrowseFile = Join-Path $frontendRoot "src\views\teacher\TeacherBrowseProjectsView.vue"
$detailFile = Join-Path $frontendRoot "src\views\StudentProjectDetailView.vue"
$controllerFile = Join-Path $backendRoot "src\main\java\com\cpt202\backend\controller\SelectionFlowController.java"
$missingResumeText = [string]::Concat([char[]](27809,26377,26597,25214,21040,23398,29983,30340,31616,21382))

Write-Host "== Route assertions =="
Assert-Text $routerFile "path: 'applications/publish'" "Teacher publish secondary route exists"
Assert-Text $routerFile "path: 'applications/interview'" "Teacher interview secondary route exists"
Assert-Text $routerFile "path: 'applications/candidates/:applicationId'" "Teacher candidate secondary route exists"
Assert-Text $routerFile "path: 'browse-projects'" "Teacher browse projects route exists"
Assert-Text $routerFile "path: 'profile'" "Teacher profile route exists"
Assert-Text $routerFile "name: 'teacher-projects'" "Legacy teacher-projects route still exists"
Assert-Text $routerFile "path: '/teacher/applications'" "Legacy teacher-projects route redirects to applications"

Write-Host "== Navigation assertions =="
Assert-Text $dashboardFile "/teacher/browse-projects" "Teacher sidebar contains Browse Projects"
Assert-Text $dashboardFile "/teacher/showcase" "Teacher sidebar contains Past Showcase"
Assert-Text $dashboardFile "/teacher/profile" "Teacher navigation contains Profile"
Assert-Text $dashboardFile "/teacher/settings" "Teacher navigation contains Settings"

Write-Host "== View assertions =="
Assert-Text $candidateFile "Interview" "Candidate page keeps Interview action"
Assert-Text $candidateFile $missingResumeText "Candidate page has missing-resume message"
Assert-Text $candidateFile "<iframe" "Candidate page embeds PDF preview"
Assert-OrderedText $candidateFile @("Interview", "Reject", "Offer") "Candidate page keeps Interview / Reject / Offer order"
Assert-Text $teacherBrowseFile "useStudentProjects('/flow/teacher/projects/browse')" "Teacher browse page reuses student project composable with teacher endpoint"
Assert-Text $teacherBrowseFile "browse-projects.css" "Teacher browse page reuses student hall stylesheet"
Assert-Text $detailFile "const canAskQuestion = computed(() => currentIdentity.value === 'STUDENT')" "Student detail keeps student ask-only gate"
Assert-Text $detailFile 'class="teacher-answer-form"' "Teacher detail renders answer form for unanswered questions"
Assert-Text $detailFile '/flow/teacher/projects/${route.params.projectCode}/questions/${item.id}/answer' "Teacher detail posts answers to teacher endpoint"
Assert-Text $controllerFile 'questions/{questionId}/answer' "Teacher QV answer endpoint exists in controller"
Assert-Text $detailFile "await fetchProjectQa()" "Project detail refreshes QV after changes"

Write-Host "== Smoke assertions completed =="
