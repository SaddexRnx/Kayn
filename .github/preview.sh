P=io.github.saddexrnx.radardz
mkdir -p shots; A="adb shell"
$A settings put global hide_error_dialogs 1
sleep 20
adb install app/build/outputs/apk/debug/app-debug.apk
$A am start -W -n $P/.MainActivity
sleep 70; adb exec-out screencap -p > shots/1.png
$A input tap 985 1620; sleep 2; $A input tap 985 1620; sleep 15; adb exec-out screencap -p > shots/2.png
adb logcat -d | grep -iE "mbgl|maplibre" | cut -c1-240 | head -60 > shots/notes.txt
$A dumpsys SurfaceFlinger | grep -m1 GLES >> shots/notes.txt
true
