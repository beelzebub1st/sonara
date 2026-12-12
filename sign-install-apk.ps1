# Rebuild + re-sign with v1+v2+v3 (needed for Samsung File Manager sideload)
$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

Write-Host "Building..."
& .\gradlew.bat assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed" }

$apk = Join-Path $root "app\build\outputs\apk\debug\app-debug.apk"
$aligned = Join-Path $env:TEMP "boost-aligned.apk"
$outDesktop = Join-Path ([Environment]::GetFolderPath("Desktop")) "Sonara-install.apk"
$outProject = Join-Path $root "Sonara-install.apk"
$keystore = Join-Path $env:USERPROFILE ".android\debug.keystore"

& "$sdk\build-tools\35.0.0\zipalign.exe" -f -p 4 $apk $aligned
& "$sdk\build-tools\35.0.0\apksigner.bat" sign `
  --ks $keystore `
  --ks-pass pass:android `
  --ks-key-alias androiddebugkey `
  --key-pass pass:android `
  --min-sdk-version 7 `
  --v1-signing-enabled true `
  --v2-signing-enabled true `
  --v3-signing-enabled true `
  --out $outDesktop `
  $aligned

Copy-Item $outDesktop $outProject -Force
Copy-Item $outDesktop $apk -Force

Write-Host ""
& "$sdk\build-tools\35.0.0\apksigner.bat" verify -v --min-sdk-version 7 $outDesktop
Write-Host ""
Write-Host "Install this file on your phone:"
Write-Host "  $outDesktop"
Write-Host ""
Write-Host "Samsung tip: Settings > Security and privacy > Auto blocker > OFF"
Write-Host "Then open the APK with My Files (allow installs from My Files)."
