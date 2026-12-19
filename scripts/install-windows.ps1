param(
    [string]$JdkHome = "C:\Users\andre\.jdks\ms-21.0.13.0.2",
    [string]$MavenCmd = "C:\Users\andre\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd",
    [string]$InstallDir = (Join-Path $env:LOCALAPPDATA "DeveloperEcosystem")
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$javaExe = Join-Path $JdkHome "bin\java.exe"
$jarTool = Join-Path $JdkHome "bin\jar.exe"

if (-not (Test-Path $javaExe)) {
    throw "JDK 21 was not found at '$JdkHome'"
}
if (-not (Test-Path $jarTool)) {
    throw "JDK jar tool was not found at '$jarTool'"
}
if (-not (Test-Path $MavenCmd)) {
    throw "Maven was not found at '$MavenCmd'"
}

$npm = Get-Command npm -ErrorAction Stop
$frontendDir = Join-Path $repoRoot "frontend"

Write-Host "Building frontend..."
Push-Location $frontendDir
try {
    & $npm.Source ci
    if ($LASTEXITCODE -ne 0) {
        throw "npm ci failed"
    }

    & $npm.Source run build
    if ($LASTEXITCODE -ne 0) {
        throw "npm run build failed"
    }
}
finally {
    Pop-Location
}

$env:JAVA_HOME = $JdkHome
Write-Host "Building backend..."
Push-Location $repoRoot
try {
    & $MavenCmd -B -ntp clean package -DskipTests
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed"
    }
}
finally {
    Pop-Location
}

$jar = Join-Path $repoRoot "app\target\app-0.1.0-SNAPSHOT.jar"
if (-not (Test-Path $jar)) {
    throw "Application JAR was not found at '$jar'"
}

$jarEntries = & $jarTool tf $jar
if (-not ($jarEntries -match "BOOT-INF/classes/static/index.html")) {
    throw "Frontend static files were not packaged into the application JAR"
}

New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $env:USERPROFILE ".developer-ecosystem") | Out-Null

$installedJar = Join-Path $InstallDir "developer-ecosystem.jar"
Copy-Item $jar $installedJar -Force

$runCmd = @"
@echo off
setlocal
set "JAVA_HOME=$JdkHome"
set "APP_HOME=%~dp0"
if not exist "%USERPROFILE%\.developer-ecosystem" mkdir "%USERPROFILE%\.developer-ecosystem"
start "" powershell -NoProfile -WindowStyle Hidden -Command "1..30 | ForEach-Object { try { Invoke-WebRequest -UseBasicParsing 'http://localhost:8080/' -TimeoutSec 1 | Out-Null; Start-Process 'http://localhost:8080'; break } catch { Start-Sleep -Seconds 1 } }"
cd /d "%APP_HOME%"
"%JAVA_HOME%\bin\java.exe" -jar "%APP_HOME%developer-ecosystem.jar" --spring.profiles.active=local
endlocal
"@

$runCmdPath = Join-Path $InstallDir "run.cmd"
Set-Content -Path $runCmdPath -Value $runCmd -Encoding ASCII

function New-EcosystemShortcut([string]$Path) {
    $shortcutDirectory = Split-Path -Parent $Path
    New-Item -ItemType Directory -Force -Path $shortcutDirectory | Out-Null

    $wshShell = New-Object -ComObject WScript.Shell
    $shortcut = $wshShell.CreateShortcut($Path)
    $shortcut.TargetPath = $runCmdPath
    $shortcut.WorkingDirectory = $InstallDir
    $shortcut.Description = "Developer Ecosystem"
    $shortcut.IconLocation = "$env:SystemRoot\System32\shell32.dll,220"
    $shortcut.WindowStyle = 1
    $shortcut.Save()
}

$desktopShortcut = Join-Path ([Environment]::GetFolderPath("Desktop")) "Developer Ecosystem.lnk"
$startMenuShortcut = Join-Path ([Environment]::GetFolderPath("Programs")) "Developer Ecosystem.lnk"
New-EcosystemShortcut $desktopShortcut
New-EcosystemShortcut $startMenuShortcut

Write-Host ""
Write-Host "Developer Ecosystem installed successfully."
Write-Host "Install directory: $InstallDir"
Write-Host "Desktop shortcut: $desktopShortcut"
Write-Host "Start Menu shortcut: $startMenuShortcut"
Write-Host "Local data: $(Join-Path $env:USERPROFILE '.developer-ecosystem')"
