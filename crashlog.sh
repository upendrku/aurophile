#!/bin/bash
# Opens Aurora Chaser on the plugged-in phone and saves any crash report to crash.log.
cd "$(dirname "$0")"
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
"$ADB" logcat -c
"$ADB" shell monkey -p com.aurorafairbanks.app -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
sleep 5
{
  echo "== crash buffer =="
  "$ADB" logcat -d -b crash
  echo "== app log =="
  "$ADB" logcat -d | grep -i -E "aurorafairbanks|AndroidRuntime|FATAL|WM-" | tail -200
} > crash.log 2>&1
echo "Saved crash.log. Tell Claude 'done'."
