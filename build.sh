#!/usr/bin/env bash
# Builds a signed APK without Gradle, using the Android command-line tools.
# On Ubuntu/Debian: sudo apt-get install aapt dalvik-exchange zipalign apksigner android-sdk-platform-23
set -euo pipefail
cd "$(dirname "$0")"

# ((1.0) The SDK's own build tools and platform when they're there (Android 36, for the Play Store's target level);
# else the Debian packages, as before.)
SDK="${ANDROID_SDK_ROOT:-/opt/android-sdk}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
if [ -x "$BT/aapt" ]; then AAPT="$BT/aapt"; ZIPALIGN="$BT/zipalign"; APKSIGNER="$BT/apksigner"; D8="$BT/d8"; else AAPT=aapt; ZIPALIGN=zipalign; APKSIGNER=apksigner; D8=""; fi
if [ -z "${ANDROID_JAR:-}" ]; then
    if [ -f "$SDK/platforms/android-36/android.jar" ]; then ANDROID_JAR="$SDK/platforms/android-36/android.jar"
    else ANDROID_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; fi
fi
# The signing key. A release for the Play Store is signed with your own upload key, kept out of the repository:
#   KEYSTORE=~/keys/upload.jks KS_PASS=... KEY_ALIAS=upload ./build.sh
# Without one it falls back to the debug key, fine for trying it on a phone but refused by the store.
KEYSTORE="${KEYSTORE:-keystore/debug.keystore}"
KS_PASS="${KS_PASS:-android}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
OUT="${OUT:-release/ZombieCitySandbox.apk}"

rm -rf build/gen build/classes build/apk
mkdir -p build/gen build/classes build/apk "$(dirname "$OUT")"

echo "==> Packaging resources"
"$AAPT" package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -F build/apk/unsigned.apk

echo "==> Compiling Java"
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath "$ANDROID_JAR" \
    -d build/classes $(find src build/gen -name '*.java')

echo "==> Dexing"
if [ -n "$D8" ]; then
    "$D8" --min-api 21 --release --lib "$ANDROID_JAR" --output build/apk $(find build/classes -name '*.class')
else
    dalvik-exchange --dex --min-sdk-version=21 --output=build/apk/classes.dex build/classes
fi

echo "==> Building APK"
(cd build/apk && "$AAPT" add unsigned.apk classes.dex >/dev/null)
"$ZIPALIGN" -f -p 4 build/apk/unsigned.apk build/apk/aligned.apk
"$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --ks-key-alias "$KEY_ALIAS" \
    --v4-signing-enabled false --out "$OUT" build/apk/aligned.apk
"$APKSIGNER" verify "$OUT"
if [ "$KEYSTORE" = keystore/debug.keystore ]; then echo "==> (Signed with the debug key: fine on a phone, not for the Play Store.)"; fi
echo "==> Built $OUT ($(du -h "$OUT" | cut -f1))"
