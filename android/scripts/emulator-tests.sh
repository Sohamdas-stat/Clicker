#!/usr/bin/env bash
set -euo pipefail
mkdir -p screenshots
adb shell wm density 320
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
set +e
adb shell am instrument -w -r io.github.sohamdasstat.clicker.test/androidx.test.runner.AndroidJUnitRunner | tee screenshots/instrumentation.txt
result=${PIPESTATUS[0]}
adb exec-out screencap -p > screenshots/final-screen.png
adb logcat -d > screenshots/logcat.txt
adb shell dumpsys window > screenshots/windows.txt
adb pull /sdcard/Android/data/io.github.sohamdasstat.clicker/files/ screenshots/
set -e
if [ "$result" -ne 0 ] || ! grep -Eq 'OK \(2 tests\)' screenshots/instrumentation.txt; then
  echo "Android interaction tests did not pass. See instrumentation output and screenshots."
  exit 1
fi
