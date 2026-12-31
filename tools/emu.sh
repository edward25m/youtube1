#!/bin/bash
# Runs the app on an Android 4.4 emulator and records what happens.
exec > out/emu.txt 2>&1; adb wait-for-device; adb root; sleep 3; adb wait-for-device; adb install -r app/build/outputs/apk/emu/debug/app-emu-debug.apk
adb logcat -c; adb shell am start -n mw.edward.youtube1/.Main --ez debug true
sleep 25; adb shell screencap -p /data/local/tmp/a.png; adb pull /data/local/tmp/a.png out/home.png
adb shell input keyevent 20; sleep 1; adb shell input keyevent 23
for n in 1 2; do sleep 22; adb shell screencap -p /data/local/tmp/a.png; adb pull /data/local/tmp/a.png out/play$n.png; done
adb shell input keyevent 23; sleep 3; adb shell screencap -p /data/local/tmp/a.png; adb pull /data/local/tmp/a.png out/bar.png
adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 3; adb shell screencap -p /data/local/tmp/a.png; adb pull /data/local/tmp/a.png out/back.png
adb logcat -v time -d > out/full.txt; grep -E "YT1|AndroidRuntime|Gecko|FATAL|DEBUG|Console|JavaScript" out/full.txt | tail -300 > out/log.txt; tail -c 3000000 out/full.txt | gzip > out/full.gz; rm out/full.txt
