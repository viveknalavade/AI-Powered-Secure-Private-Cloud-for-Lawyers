$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (Test-Path -LiteralPath '.env.local.ps1') { . .\.env.local.ps1 }
if (-not $env:DB_USERNAME -or -not $env:DB_PASSWORD) {
    throw 'Set DB_USERNAME and DB_PASSWORD or create backend/.env.local.ps1 from .env.example.ps1.'
}
if (-not $env:JWT_SECRET) {
    throw 'Set JWT_SECRET to at least 32 cryptographically random bytes encoded as Base64. See README.md.'
}
if (-not $env:DOCUMENT_AES_KEY -or -not $env:DOCUMENT_STORAGE_PATH) {
    throw 'Set DOCUMENT_AES_KEY and an absolute DOCUMENT_STORAGE_PATH. See docs/phase-6.md; keep the encryption key backed up.'
}
$toolRoot = Join-Path $PSScriptRoot '..\.tools'
$localJdk = Get-ChildItem -LiteralPath $toolRoot -Directory -Filter 'jdk-*' -ErrorAction SilentlyContinue | Select-Object -First 1
if ($localJdk) {
    $env:JAVA_HOME = $localJdk.FullName
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}
$localMaven = Join-Path $toolRoot 'apache-maven-3.9.9\bin\mvn.cmd'
$repository = [System.IO.Path]::GetFullPath((Join-Path $toolRoot 'm2'))
if (Test-Path -LiteralPath $localMaven) { & $localMaven "-Dmaven.repo.local=$repository" spring-boot:run }
else { & mvn spring-boot:run }
exit $LASTEXITCODE
