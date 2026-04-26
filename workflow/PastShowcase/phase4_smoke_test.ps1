param()

$ErrorActionPreference = 'Stop'

Write-Host '[1/2] Frontend build'
npm --prefix "D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend" run build
if ($LASTEXITCODE -ne 0) {
    throw 'Frontend build failed.'
}
Write-Host 'PASS: frontend build'

Write-Host '[2/2] Backend compile'
bash -lc './backend/mvnw -f "D:/01_Workspace/code/CPT202-Group-Work/backend/pom.xml" -DskipTests compile'
if ($LASTEXITCODE -ne 0) {
    throw 'Backend compile failed.'
}
Write-Host 'PASS: backend compile'
