# Android Debug APK Build Guide — Trill Safe Hood

Builds the native Kotlin/Jetpack Compose app in `app/` (`com.trillai.trillestradio`, `versionName "4.0"`, `versionCode 4`). The separate React/Vite web app in `src/` is untouched.

## Requirements

- **Android Studio** (current channel supporting **AGP 9.1.1** and **Gradle 9.3.1**)
- **JDK 17 or 21** (Android Studio bundled JBR works; Kotlin/Java bytecode target is `11`)
- **Android SDK Platform 37** (`compileSdk 37`, `targetSdk 37`, `minSdk 24`)
- **Firebase `app/google-services.json`** for package `com.trillai.trillestradio` (gitignored)

> Do **not** edit or remove the `signingConfigs` block in `app/build.gradle.kts` — it is required for AI Studio compatibility. The debug build expects `${rootDir}/debug.keystore` with alias `androiddebugkey` and password `android`.

---

## Option A: Local Android Studio Build (Recommended)

### 1. Run the bootstrap & preflight script

**macOS / Linux:**
```bash
chmod +x scripts/setup-android-debug.sh
./scripts/setup-android-debug.sh
```

**Windows (PowerShell):**
```powershell
.\scripts\setup-android-debug.ps1
```

This checks JDK, Android SDK, generates `debug.keystore` with the exact credentials required by `app/build.gradle.kts`, prints your debug `SHA1:` / `SHA256:` fingerprints, and validates `app/google-services.json`.

### 2. Configure `local.properties` (if needed)

If opening via CLI without `ANDROID_HOME` set, copy `local.properties.example` to `local.properties` and set `sdk.dir` to your local SDK path. Android Studio writes this automatically on first open.

### 3. Add `app/google-services.json`

1. Open Firebase Console for the project hosting named Firestore DB:
   `ai-studio-android-trillest-9a9405be-1eef-4b90-83f2-067edfa8b8d6`
2. Ensure an Android app exists for package `com.trillai.trillestradio`.
3. Add the debug **SHA-1** (and SHA-256) printed by the setup script so Google Sign-In / Credential Manager works.
4. Make sure a **Web OAuth client** (`client_type: 3`) exists inside the downloaded JSON — `com.google.gms.google-services` uses it to generate `R.string.default_web_client_id`, which `GoogleSignInHelper.kt` requires.
5. Save the file to `app/google-services.json` (gitignored).

### 4. Build the Debug APK

**In Android Studio:**
1. Open the repository root folder (the folder containing `settings.gradle.kts`).
2. Let Gradle Sync finish (install **SDK Platform 37** if prompted).
3. Go to **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

**From CLI (macOS / Linux):**
```bash
./gradlew assembleDebug --no-daemon --stacktrace
```

> **Windows note:** `gradlew.bat` is not included in the repository. Build via Android Studio GUI, or generate `gradlew.bat` once using a local Gradle installation (`gradle wrapper`).

Output artifact:
```
app/build/outputs/apk/debug/app-debug.apk
```

### 5. Sideload onto an Android device

Enable **Developer Options → USB Debugging**, connect via USB, and run:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy `app-debug.apk` onto the phone and install it directly from the Files app (allow *Install unknown apps*).

---

## Option B: GitHub Actions Build (CI Secret Injection)

A workflow is included at `.github/workflows/android-debug-apk.yml`.

### 1. Add the repository secret

Base64-encode your `app/google-services.json` with **no line wraps**:

**macOS:**
```bash
base64 -i app/google-services.json | tr -d '\n'
```

**Linux:**
```bash
base64 -w 0 app/google-services.json
```

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("app\google-services.json"))
```

Save the result in GitHub under **Settings → Secrets and variables → Actions** as:
- Name: `GOOGLE_SERVICES_JSON_BASE64`

### 2. Run the workflow

Push Android changes to `main` or open the **Actions** tab, select **Android Debug APK**, and click **Run workflow**. Download `trill-safe-hood-debug-apk` (`app-debug.apk`) from the run summary artifacts. The workflow deletes `app/google-services.json` and `debug.keystore` in an `always()` cleanup step.

---

## Verified Static Audit Notes

- `app/` contains 95 Kotlin source files, valid XML across all layouts/configs/manifests, and zero missing `libs.versions.toml` aliases.
- `app/src/main/assets/hls_player.html` and launcher mipmaps (`mdpi`–`xxxhdpi` + adaptive XMLs) are intact.
- Only `R.string.default_web_client_id` is absent statically because `google-gms-google-services` generates it from `app/google-services.json` at build time.
- Remember: this app pins `compileSdk`/`targetSdk = 37`, AGP `9.1.1`, Kotlin `2.4.21`, and Compose BOM `2026.06.01`.
