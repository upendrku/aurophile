#!/bin/bash
# Builds the Google Play bundle (.aab), installs Aurophile on the plugged-in phone,
# and walks you through capturing store screenshots.
cd "$(dirname "$0")"
# Run with --no-screenshots to only rebuild the bundle and reinstall.
SHOTS=1
[ "$1" = "--no-screenshots" ] && SHOTS=0
if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
else
  export JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null)"
fi
export ANDROID_HOME="$HOME/Library/Android/sdk"
ADB="$ANDROID_HOME/platform-tools/adb"
APK="app/build/outputs/apk/release/app-release.apk"
AAB="app/build/outputs/bundle/play/app-play.aab"

if [ ! -f signing/keystore.properties ]; then
  echo "The Play upload key is missing (signing/keystore.properties). Tell Claude."
  exit 1
fi

echo "Building the Play Store bundle and the phone build..."
if ! bash ./gradlew bundlePlay assembleRelease > build.log 2>&1; then
  echo ""
  echo "Build failed. Tell Claude 'build failed' - the details are saved in build.log."
  exit 1
fi
cp "$AAB" Aurophile-1.1.aab
echo "Play bundle ready: Aurophile-1.1.aab"

if ! { [ -x "$ADB" ] && "$ADB" devices | grep -q "device$"; }; then
  echo "No phone found. Plug in your Pixel, then run this again for the screenshots."
  exit 0
fi
if ! "$ADB" install -r "$APK" >> build.log 2>&1; then
  echo "Install failed. Tell Claude 'install failed' - details are in build.log."
  exit 1
fi
echo "Installed Aurophile on your phone."
"$ADB" shell monkey -p com.aurophile.app -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
if [ "$SHOTS" = "0" ]; then
  echo "Skipped screenshots. Tell Claude 'done'."
  exit 0
fi

mkdir -p play/screenshots/raw
echo ""
echo "Aurophile is open on your phone. First:"
echo "  - Allow notifications if asked."
echo "  - In Settings, set your trip dates and allow the permissions."
read -r -p "Press Return when that's done... "

shoot() {
  echo ""
  echo "$2"
  read -r -p "Press Return to capture (or type s then Return to skip): " ans
  if [ "$ans" = "s" ]; then echo "  skipped"; return; fi
  "$ADB" exec-out screencap -p > "play/screenshots/raw/$1.png" && echo "  captured $1"
}
shoot 1-tonight   "Open the Tonight tab and scroll to the very top."
shoot 2-details   "Scroll down a little so the factor tiles and the hourly chart show."
shoot 3-nights    "Open the 3 Nights tab."
shoot 4-hourly    "Tap a night to open its hour-by-hour page."
shoot 5-spots     "Open the Spots tab."
shoot 6-photo     "Open the Photo tab."
shoot 7-nightmode "Go to Tonight and tap the eye icon (top right) for night-vision mode."
shoot 8-settings  "Turn night-vision mode off again, then open the Settings tab."

echo ""
echo "All done. Tell Claude 'done'."
