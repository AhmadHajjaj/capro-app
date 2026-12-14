#!/usr/bin/env bash
# تجهيز المشروع لأول مرة (على الماك)
# Ahmed A A Hajjaj
set -euo pipefail
cd "$(dirname "$0")/.."

# مجلدات iOS و Android
if [ ! -d ios ] || [ ! -d android ]; then
  flutter create . --org com.hajjaj --project-name capro --platforms ios,android
  rm -f test/widget_test.dart
fi

# الخط
mkdir -p assets/fonts
fonts=https://github.com/google/fonts/raw/main/ofl/ibmplexsansarabic
for w in Regular Medium SemiBold Bold; do
  f="assets/fonts/IBMPlexSansArabic-$w.ttf"
  [ -f "$f" ] || curl -fsSL -o "$f" "$fonts/IBMPlexSansArabic-$w.ttf"
done

# بيانات قراءة النص
mkdir -p assets/tessdata
for l in ara eng; do
  f="assets/tessdata/$l.traineddata"
  [ -f "$f" ] || curl -fsSL -o "$f" "https://github.com/tesseract-ocr/tessdata_fast/raw/main/$l.traineddata"
done

# أندرويد
gradle=android/app/build.gradle.kts
[ -f "$gradle" ] && perl -pi -e 's/minSdk = flutter\.minSdkVersion/minSdk = 24/' "$gradle"

activity=$(find android/app/src/main -name MainActivity.kt | head -1)
if [ -n "$activity" ]; then
  perl -pi -e 's/\bFlutterActivity\b/FlutterFragmentActivity/g' "$activity"
fi

manifest=android/app/src/main/AndroidManifest.xml
grep -q USE_BIOMETRIC "$manifest" || perl -0pi -e 's/(<application)/<uses-permission android:name="android.permission.USE_BIOMETRIC" \/>\n    $1/' "$manifest"

# iOS
plist=ios/Runner/Info.plist
pb=/usr/libexec/PlistBuddy
if [ -x "$pb" ]; then
  set_key() { "$pb" -c "Delete :$1" "$plist" 2>/dev/null || true; "$pb" -c "Add :$1 string $2" "$plist"; }
  set_key NSCameraUsageDescription "لتصوير المستندات"
  set_key NSFaceIDUsageDescription "لقفل مستنداتك"
  set_key NSPhotoLibraryUsageDescription "لاستيراد الصور"
  set_key CFBundleDevelopmentRegion ar
fi
perl -pi -e "s/^# platform :ios.*/platform :ios, '13.0'/" ios/Podfile 2>/dev/null || true

flutter pub get
echo "جاهز. باقي خطوة وحدة في Xcode: اسحب مجلد assets/tessdata داخل Runner كـ Folder Reference."
