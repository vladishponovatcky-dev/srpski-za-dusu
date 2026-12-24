#!/bin/bash
set -x
mkdir -p screens
adb install -r shots.apk
adb shell am start -n rs.dusa.srpski.shots/rs.dusa.srpski.MainActivity
sleep 15
D=/sdcard/Android/data/rs.dusa.srpski.shots/files
adb shell mkdir -p $D
adb push model.litertlm $D/gemma-4-E4B-it.litertlm
adb shell ls -la $D
adb logcat -c
python3 tools/ci/model/app.py; R=$?
adb logcat -d | grep -iE "litert|rs.dusa|lowmemorykiller|FATAL" | tail -300 > screens/logcat-model.txt
tail -40 screens/logcat-model.txt
exit $R
