Param(
    [string]$AndroidSdkRoot = "C:\Android",
    [string]$ProjectRoot = (Resolve-Path "C:\Users\dell\Desktop\effective-robot")
)

$ErrorActionPreference = "Stop"

Write-Host "==> Installing JDK 17 (Temurin) via winget"
try {
    winget install -e --id EclipseAdoptium.Temurin.17.JDK --accept-package-agreements --accept-source-agreements
} catch {
    Write-Host "winget install failed or already installed."
}

$javaHome = "C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
if (-not (Test-Path $javaHome)) {
    Write-Host "JDK not found at $javaHome. Please install JDK 17 and update JAVA_HOME."
    exit 1
}

$env:JAVA_HOME = $javaHome
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

Write-Host "==> Installing Android command line tools"
New-Item -ItemType Directory -Force -Path $AndroidSdkRoot | Out-Null
$zip = Join-Path $AndroidSdkRoot "commandlinetools-win.zip"
Start-BitsTransfer -Source "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -Destination $zip
Expand-Archive -Path $zip -DestinationPath $AndroidSdkRoot -Force

# Ensure cmdline-tools is in expected layout
if (Test-Path "$AndroidSdkRoot\cmdline-tools\cmdline-tools") {
    New-Item -ItemType Directory -Force -Path "$AndroidSdkRoot\cmdline-tools\latest" | Out-Null
    Copy-Item -Recurse -Force -Path "$AndroidSdkRoot\cmdline-tools\cmdline-tools\*" -Destination "$AndroidSdkRoot\cmdline-tools\latest"
}

$env:ANDROID_HOME = $AndroidSdkRoot
$env:Path = "$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\platform-tools;$env:Path"

Write-Host "==> Accepting Android SDK licenses"
1..200 | ForEach-Object { 'y' } | & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=$env:ANDROID_HOME --licenses

Write-Host "==> Installing SDK packages"
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=$env:ANDROID_HOME `
    "platform-tools" "platforms;android-34" "build-tools;34.0.0"

Write-Host "==> Writing local.properties"
"sdk.dir=$($AndroidSdkRoot -replace '\\','\\\\')" | Set-Content -Encoding ASCII (Join-Path $ProjectRoot "local.properties")

Write-Host "==> Done. You can now run: .\gradlew testDebugUnitTest or .\gradlew assembleDebug"
