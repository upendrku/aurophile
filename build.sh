#!/bin/bash
# Builds Aurora Chaser and installs it on a USB-connected Pixel. Output goes to build.log.
cd "$(dirname "$0")"
if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
else
  export JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null)"
fi
export ANDROID_HOME="$HOME/Library/Android/sdk"
ADB="$ANDROID_HOME/platform-tools/adb"
APK="app/build/outputs/apk/release/app-release.apk"

echo "Building Aurora Chaser... The first build downloads tools and can take 5-10 minutes."
if ! bash ./gradlew assembleRelease > build.log 2>&1; then
  echo ""
  echo "Build failed. Tell Claude 'build failed' - the details are saved in build.log."
  exit 1
fi
echo "Build succeeded."
if [ -x "$ADB" ] && "$ADB" devices | grep -q "device$"; then
  if "$ADB" install -r "$APK" >> build.log 2>&1; then
    echo "Installed on your phone. Open Aurora Chaser!"
  else
    echo "Install failed. Tell Claude 'install failed' - details are in build.log."
  fi
else
  echo "No phone found. Plug in your Pixel with USB debugging on, then run this again to install."
fi
