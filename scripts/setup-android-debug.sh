#!/usr/bin/env bash
set -euo pipefail

# Bootstrap and preflight check for local Android Studio debug APK builds.
# Matches signingConfigs.debugConfig in app/build.gradle.kts verbatim:
#   storeFile     = ${rootDir}/debug.keystore
#   storePassword = android
#   keyAlias      = androiddebugkey
#   keyPassword   = android

CHECK_ONLY=0
if [[ "${1:-}" == "--check" ]]; then
  CHECK_ONLY=1
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KEYSTORE_PATH="${ROOT_DIR}/debug.keystore"
GOOGLE_SERVICES_PATH="${ROOT_DIR}/app/google-services.json"
LOCAL_PROPS_PATH="${ROOT_DIR}/local.properties"

MISSING=0

echo "== Trill Safe Hood Android Debug Preflight =="
echo "Project root: ${ROOT_DIR}"

# 1. Java & keytool
if command -v java >/dev/null 2>&1; then
  JAVA_VER="$(java -version 2>&1 | head -n 1)"
  echo "[OK] java: ${JAVA_VER}"
else
  echo "[MISSING] java not found on PATH (install JDK 17 or 21, or use Android Studio JBR)."
  MISSING=1
fi

if command -v keytool >/dev/null 2>&1; then
  echo "[OK] keytool available"
else
  echo "[MISSING] keytool not found on PATH."
  MISSING=1
fi

# 2. Android SDK
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "${SDK_DIR}" && -f "${LOCAL_PROPS_PATH}" ]]; then
  SDK_DIR="$(grep -E '^sdk\.dir=' "${LOCAL_PROPS_PATH}" | head -n 1 | cut -d'=' -f2- || true)"
fi

if [[ -n "${SDK_DIR}" && -d "${SDK_DIR}" ]]; then
  echo "[OK] Android SDK: ${SDK_DIR}"
  if [[ -d "${SDK_DIR}/platforms/android-37" ]]; then
    echo "[OK] SDK Platform android-37 installed"
  else
    echo "[WARN] SDK Platform android-37 not found at ${SDK_DIR}/platforms/android-37 (required by compileSdk 37)."
  fi
else
  echo "[WARN] Android SDK not configured yet. Set ANDROID_HOME or copy local.properties.example -> local.properties."
  MISSING=1
fi

# 3. debug.keystore
if [[ -f "${KEYSTORE_PATH}" ]]; then
  echo "[OK] debug.keystore exists: ${KEYSTORE_PATH}"
else
  if [[ "${CHECK_ONLY}" -eq 1 ]]; then
    echo "[MISSING] debug.keystore not found at ${KEYSTORE_PATH}"
    MISSING=1
  elif command -v keytool >/dev/null 2>&1; then
    echo "[INFO] Generating debug.keystore at ${KEYSTORE_PATH} ..."
    keytool -genkeypair \
      -v \
      -keystore "${KEYSTORE_PATH}" \
      -storepass android \
      -alias androiddebugkey \
      -keypass android \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US"
    echo "[OK] Generated debug.keystore"
  else
    echo "[MISSING] Cannot generate debug.keystore without keytool."
    MISSING=1
  fi
fi

# 4. Print debug fingerprints for Firebase Google Sign-In registration
if [[ -f "${KEYSTORE_PATH}" ]] && command -v keytool >/dev/null 2>&1; then
  echo ""
  echo "== Debug Certificate Fingerprints (add to Firebase Android app) =="
  keytool -list -v \
    -keystore "${KEYSTORE_PATH}" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android | grep -E 'SHA1:|SHA256:' || true
  echo ""
fi

# 5. Firebase google-services.json
if [[ -f "${GOOGLE_SERVICES_PATH}" ]]; then
  echo "[OK] app/google-services.json found"
  if command -v python3 >/dev/null 2>&1; then
    if python3 -c "
import json, sys
data = json.load(open(sys.argv[1], encoding='utf-8'))
clients = data.get('client', [])
pkg_ok = any(c.get('client_info', {}).get('android_client_info', {}).get('package_name') == 'com.trillai.trillestradio' for c in clients)
web_ok = any(o.get('client_type') == 3 for c in clients for o in c.get('oauth_client', []))
print('[OK] Package com.trillai.trillestradio present' if pkg_ok else '[WARN] Package com.trillai.trillestradio not found in google-services.json')
print('[OK] OAuth Web client (client_type 3) present for Google Sign-In' if web_ok else '[WARN] No OAuth Web client (client_type 3) found — default_web_client_id may be missing for Google Sign-In')
" "${GOOGLE_SERVICES_PATH}"; then
      :
    else
      echo "[MISSING] app/google-services.json is not valid JSON."
      MISSING=1
    fi
  fi
else
  echo "[MISSING] app/google-services.json not found."
  echo "          Download it from Firebase Console for package 'com.trillai.trillestradio'"
  echo "          and place it at: ${GOOGLE_SERVICES_PATH}"
  MISSING=1
fi

# 6. Gradle wrapper executable bit
if [[ -f "${ROOT_DIR}/gradlew" ]]; then
  if [[ ! -x "${ROOT_DIR}/gradlew" && "${CHECK_ONLY}" -eq 0 ]]; then
    chmod +x "${ROOT_DIR}/gradlew"
  fi
  echo "[OK] gradlew present"
else
  echo "[MISSING] gradlew not found"
  MISSING=1
fi

echo ""
if [[ "${MISSING}" -eq 0 ]]; then
  echo "READY: Run './gradlew assembleDebug' to build app/build/outputs/apk/debug/app-debug.apk"
  exit 0
else
  echo "INCOMPLETE: Resolve the [MISSING] items above, then run './gradlew assembleDebug'"
  exit 1
fi
