#!/bin/bash
# Снимает скриншоты основных экранов на эмуляторе.
set -x
adb install -r srpski-za-dusu.apk
mkdir -p screens
shot() {
  name=$1; shift
  adb shell am force-stop rs.dusa.srpski.shots
  adb shell am start -n rs.dusa.srpski.shots/rs.dusa.srpski.MainActivity "$@"
  sleep 9
  adb exec-out screencap -p > "screens/$name.png"
}
shot 01-home
shot 02-course --es screen course
shot 03-lesson --es screen lesson/u2l2
shot 04-review --es screen review/due
shot 05-chat-list --es screen chat
shot 06-chat --es screen chat/mup
shot 07-translator --es screen translator
shot 08-reference --es screen reference
shot 09-article --es screen article/cases
shot 10-progress --es screen progress
shot 11-settings --es screen settings
shot 13-library --es screen library
shot 14-pron-list --es screen pron
shot 15-pron-set --es screen pron/stress
# Урок: пролистываем несколько шагов
adb shell am force-stop rs.dusa.srpski.shots
adb shell am start -n rs.dusa.srpski.shots/rs.dusa.srpski.MainActivity --es screen lesson/u1l1
sleep 8
adb exec-out screencap -p > screens/12-lesson-intro.png
adb logcat -d -t 400 '*:E' > screens/logcat-errors.txt
ls -la screens
