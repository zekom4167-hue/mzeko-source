#!/usr/bin/env bash
# خطوات بناء MZEKO — نفس الترتيب اللي التطبيق اتبنى بيه (aapt2 → javac → d8 → zipalign → apksigner).
# ملاحظة: السكربت ده مش متجرّب في بيئة نظيفة حديثًا؛ الملفات في المستودع هي المصدر الفعلي.
# المطلوب: Android SDK build-tools + platform android-33، وجافا 8+.
set -euo pipefail
ANDROID_JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-33/android.jar}"
: "${MZ_KEYSTORE:?set MZ_KEYSTORE}" "${MZ_STORE_PASS:?}" "${MZ_KEY_ALIAS:?}" "${MZ_KEY_PASS:?}"
cd "$(dirname "$0")/.."
mkdir -p app/gen app/out

aapt2 compile --dir app/res -o res.zip
aapt2 link -o base.apk -I "$ANDROID_JAR" --manifest app/AndroidManifest.xml \
  -R res.zip --java app/gen -A app/assets

javac -source 8 -target 8 -cp "$ANDROID_JAR" -d app/out $(find app/gen app/src -name '*.java')

d8 --lib "$ANDROID_JAR" --output app/ $(find app/out -name '*.class')
zip -j base.apk app/classes.dex

zipalign -f 4 base.apk aligned.apk
apksigner sign --ks "$MZ_KEYSTORE" --ks-pass env:MZ_STORE_PASS \
  --ks-key-alias "$MZ_KEY_ALIAS" --key-pass env:MZ_KEY_PASS \
  --out Mzeko.apk aligned.apk

apksigner verify --print-certs Mzeko.apk
echo "تم: Mzeko.apk"
