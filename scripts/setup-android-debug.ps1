<#
.SYNOPSIS
  Bootstrap and preflight check for local Windows Android Studio debug APK builds.
  Matches signingConfigs.debugConfig in app/build.gradle.kts verbatim:
    storeFile     = ${rootDir}/debug.keystore
    storePassword = android
    keyAlias      = androiddebugkey
    keyPassword   = android
#>
param(
  [switch]$CheckOnly
)

$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$KeystorePath = Join-Path $RootDir "debug.keystore"
$GoogleServicesPath = Join-Path $RootDir "app\google-services.json"
$LocalPropsPath = Join-Path $RootDir "local.properties"
$Missing = 0

Write-Host "== Trill Safe Hood Android Debug Preflight (Windows) =="
Write-Host "Project root: $RootDir"

# 1. Java & keytool
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if ($javaCmd) {
  Write-Host "[OK] java: $($javaCmd.Source)"
} else {
  Write-Host "[MISSING] java not found on PATH (install JDK 17/21 or use Android Studio JBR)."
  $Missing = 1
}

$keytoolCmd = Get-Command keytool -ErrorAction SilentlyContinue
if ($keytoolCmd) {
  Write-Host "[OK] keytool available"
} else {
  Write-Host "[MISSING] keytool not found on PATH."
  $Missing = 1
}

# 2. Android SDK
$SdkDir = $env:ANDROID_HOME
if (-not $SdkDir) { $SdkDir = $env:ANDROID_SDK_ROOT }
if (-not $SdkDir -and (Test-Path $LocalPropsPath)) {
  $line = Get-Content $LocalPropsPath | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
  if ($line) {
    $SdkDir = ($line -replace '^sdk\.dir=', '').Replace('\\', '\').Replace('\:', ':')
  }
}
if ($SdkDir -and (Test-Path $SdkDir)) {
  Write-Host "[OK] Android SDK: $SdkDir"
  if (Test-Path (Join-Path $SdkDir "platforms\android-37")) {
    Write-Host "[OK] SDK Platform android-37 installed"
  } else {
    Write-Host "[WARN] SDK Platform android-37 not found (required by compileSdk 37)."
  }
} else {
  Write-Host "[WARN] Android SDK not configured. Set ANDROID_HOME or copy local.properties.example -> local.properties."
  $Missing = 1
}

# 3. debug.keystore
if (Test-Path $KeystorePath) {
  Write-Host "[OK] debug.keystore exists: $KeystorePath"
} elseif ($CheckOnly) {
  Write-Host "[MISSING] debug.keystore not found at $KeystorePath"
  $Missing = 1
} elseif ($keytoolCmd) {
  Write-Host "[INFO] Generating debug.keystore at $KeystorePath ..."
  & keytool -genkeypair `
    -v `
    -keystore $KeystorePath `
    -storepass android `
    -alias androiddebugkey `
    -keypass android `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -dname "CN=Android Debug,O=Android,C=US"
  Write-Host "[OK] Generated debug.keystore"
} else {
  Write-Host "[MISSING] Cannot generate debug.keystore without keytool."
  $Missing = 1
}

# 4. Print debug fingerprints
if ((Test-Path $KeystorePath) -and $keytoolCmd) {
  Write-Host ""
  Write-Host "== Debug Certificate Fingerprints (add to Firebase Android app) =="
  & keytool -list -v `
    -keystore $KeystorePath `
    -storepass android `
    -alias androiddebugkey `
    -keypass android | Select-String -Pattern "SHA1:|SHA256:"
  Write-Host ""
}

# 5. google-services.json
if (Test-Path $GoogleServicesPath) {
  Write-Host "[OK] app\google-services.json found"
  try {
    $gs = Get-Content $GoogleServicesPath -Raw | ConvertFrom-Json
    $pkgOk = $false
    $webOk = $false
    foreach ($c in $gs.client) {
      if ($c.client_info.android_client_info.package_name -eq "com.trillai.trillestradio") {
        $pkgOk = $true
      }
      foreach ($o in $c.oauth_client) {
        if ($o.client_type -eq 3) { $webOk = $true }
      }
    }
    if ($pkgOk) { Write-Host "[OK] Package com.trillai.trillestradio present" }
    else { Write-Host "[WARN] Package com.trillai.trillestradio not found in google-services.json" }
    if ($webOk) { Write-Host "[OK] OAuth Web client (client_type 3) present for Google Sign-In" }
    else { Write-Host "[WARN] No OAuth Web client (client_type 3) found — default_web_client_id may be missing" }
  } catch {
    Write-Host "[MISSING] app\google-services.json is not valid JSON."
    $Missing = 1
  }
} else {
  Write-Host "[MISSING] app\google-services.json not found."
  Write-Host "          Download it from Firebase Console for package 'com.trillai.trillestradio'"
  Write-Host "          and place it at: $GoogleServicesPath"
  $Missing = 1
}

# 6. Wrapper check
if (-not (Test-Path (Join-Path $RootDir "gradlew.bat"))) {
  Write-Host "[WARN] gradlew.bat is not in the repo. Open in Android Studio (Build > Build APK(s)) or run 'gradle wrapper' once."
}

Write-Host ""
if ($Missing -eq 0) {
  Write-Host "READY: Open the repo in Android Studio and select Build > Build Bundle(s) / APK(s) > Build APK(s)."
  exit 0
} else {
  Write-Host "INCOMPLETE: Resolve the [MISSING] items above before building."
  exit 1
}
