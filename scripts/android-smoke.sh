#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-output
trap 'adb logcat -d > smoke-output/logcat.txt || true; adb exec-out screencap -p > smoke-output/screen.png || true' EXIT
apk="$(find app/build/outputs/apk/debug -name '*.apk' -print -quit)"
test -n "$apk"
adb install -r "$apk"
pkg=com.zkcorp.tube
adb logcat -c
activity="$(adb shell cmd package resolve-activity --brief "$pkg" | tail -1 | tr -d '\r')"
adb shell am start -W -n "$activity"
sleep 20
adb shell pidof "$pkg"
adb shell dumpsys activity activities > smoke-output/activities.txt
adb logcat -d -s AndroidRuntime:E > smoke-output/runtime.txt
if grep -q "Process: $pkg," smoke-output/runtime.txt; then exit 1; fi
adb shell uiautomator dump /sdcard/zk-window.xml
adb pull /sdcard/zk-window.xml smoke-output/window.xml
