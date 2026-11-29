#!/usr/bin/env bash
# Reboot PC - offline APK build (aapt2 + javac + d8 + apksigner).
# No Gradle/AndroidX dependency is required.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

if [[ -f "$ROOT/.buildenv" ]]; then
  # shellcheck disable=SC1091
  source "$ROOT/.buildenv"
fi

find_sdk() {
  local c
  for c in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" \
           "$HOME/Library/Android/sdk" "$HOME/Android/Sdk" "/opt/android-sdk"; do
    [[ -n "$c" && -d "$c/platforms" ]] && { echo "$c"; return 0; }
  done
  return 1
}

SDK="$(find_sdk || true)"
if [[ -z "$SDK" ]]; then
  echo "error: Android SDK not found. Set ANDROID_HOME or create .buildenv" >&2
  exit 1
fi

BT="$SDK/build-tools/35.0.0"
[[ -d "$BT" ]] || BT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
[[ -f "$ANDROID_JAR" ]] || ANDROID_JAR="$(ls "$SDK"/platforms/*/android.jar 2>/dev/null | sort -V | tail -1)"
for t in aapt2 d8 apksigner zipalign; do
  [[ -x "$BT/$t" ]] || { echo "error: missing build tool $t" >&2; exit 1; }
done

BUILD="$ROOT/build"
GEN="$BUILD/gen"
OUT="$BUILD/classes"
DEX="$BUILD/dex"
rm -rf "$BUILD"
mkdir -p "$GEN" "$OUT" "$DEX" "$ROOT/dist"

JAVA_SRC=()
while IFS= read -r f; do JAVA_SRC+=("$f"); done < <(find app/src/main/java -name '*.java' | sort)

echo "[1/7] aapt2 compile"
"$BT/aapt2" compile --dir app/src/main/res -o "$BUILD/res.zip"

echo "[2/7] aapt2 link"
"$BT/aapt2" link \
  -o "$BUILD/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$GEN" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --version-code 1 \
  --version-name 0.1.0-alpha \
  --auto-add-overlay \
  -A app/src/main/assets \
  "$BUILD/res.zip"

echo "[3/7] javac"
javac -source 17 -target 17 -encoding UTF-8 -Xlint:none \
  -cp "$ANDROID_JAR" \
  -d "$OUT" \
  "${JAVA_SRC[@]}" "$GEN/dev/projectreboot/pc/R.java"

echo "[4/7] unit tests (pure JVM)"
TESTCLASSES="$BUILD/testclasses"
mkdir -p "$TESTCLASSES"
TEST_SRC=(
  app/src/main/java/dev/projectreboot/pc/smart/HostProfile.java
  app/src/main/java/dev/projectreboot/pc/smart/SmvRules.java
  app/src/main/java/dev/projectreboot/pc/smart/Recommendation.java
  app/src/main/java/dev/projectreboot/pc/doctor/Diagnosis.java
  app/src/main/java/dev/projectreboot/pc/doctor/VmDoctor.java
  app/src/main/java/dev/projectreboot/pc/engine/QemuCommand.java
  app/src/main/java/dev/projectreboot/pc/engine/QemuSpec.java
  app/src/main/java/dev/projectreboot/pc/engine/VncProtocol.java
  app/src/main/java/dev/projectreboot/pc/data/Vm.java
  app/src/main/java/dev/projectreboot/pc/data/SystemCatalog.java
  app/src/main/java/dev/projectreboot/pc/util/Format.java
  app/src/test/java/dev/projectreboot/pc/TestMain.java
)
javac -source 17 -target 17 -encoding UTF-8 -d "$TESTCLASSES" "${TEST_SRC[@]}"
java -cp "$TESTCLASSES" dev.projectreboot.pc.TestMain

echo "[5/7] d8"
CLASSES=()
while IFS= read -r f; do CLASSES+=("$f"); done < <(find "$OUT" -name '*.class' | sort)
"$BT/d8" --release --min-api 26 --lib "$ANDROID_JAR" --output "$DEX" "${CLASSES[@]}"

echo "[6/7] package + align"
cp "$BUILD/base.apk" "$BUILD/unsigned.apk"
(cd "$DEX" && zip -q -u "$BUILD/unsigned.apk" classes.dex)
if compgen -G "native/libs/*/lib*.so" > /dev/null; then
  mkdir -p "$BUILD/apklib/lib"
  for abi_dir in native/libs/*/; do
    abi="$(basename "$abi_dir")"
    mkdir -p "$BUILD/apklib/lib/$abi"
    cp "$abi_dir"lib*.so "$BUILD/apklib/lib/$abi/"
  done
  (cd "$BUILD/apklib" && zip -q -u "$BUILD/unsigned.apk" lib/*/*.so)
fi
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

echo "[7/7] sign"
KEYSTORE="$ROOT/.keystore/debug.jks"
if [[ ! -f "$KEYSTORE" ]]; then
  mkdir -p "$ROOT/.keystore"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias rebootdebug -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Reboot PC Debug,O=Project Reboot,C=CN" >/dev/null
fi
APK="$ROOT/dist/reboot-pc-0.1.0-alpha.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$APK" "$BUILD/aligned.apk"
"$BT/apksigner" verify --print-certs "$APK" | head -4

echo
echo "APK: $APK"
echo "SHA-256: $(shasum -a 256 "$APK" | awk '{print $1}')"
