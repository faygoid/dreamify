#!/usr/bin/env bash
# Build Dreamify.apk tanpa Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Butuh JDK 17 dan Android SDK (platform android-34, build-tools 34.0.0).
set -euo pipefail
KS_PASS="${DREAMIFY_KS_PASS:?Set DREAMIFY_KS_PASS dulu}"
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/workspace/tools/android-sdk}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
OUT="build"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/dreamify-unsigned.apk" -I "$JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$OUT/gen" --min-sdk-version 23 --target-sdk-version 34 \
  "$OUT/res.zip"

find app/src/main/java "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 -classpath "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$JAR" --min-api 23 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

cd "$OUT"
zip -q dreamify-unsigned.apk -j dex/classes.dex
cd ..
"$BT/zipalign" -f 4 "$OUT/dreamify-unsigned.apk" "$OUT/dreamify-aligned.apk"

if [ ! -f dreamify-debug.keystore ]; then
  keytool -genkeypair -keystore dreamify-debug.keystore -alias dreamify \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Dreamify, O=Faygo, C=ID" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks dreamify-debug.keystore --ks-pass "pass:$KS_PASS" \
  --key-pass "pass:$KS_PASS" --out Dreamify.apk "$OUT/dreamify-aligned.apk"
"$BT/apksigner" verify Dreamify.apk
echo "Selesai: $(pwd)/Dreamify.apk"
