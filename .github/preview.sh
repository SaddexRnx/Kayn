P=io.github.saddexrnx.kayn
N=io.github.saddexrnx.kayn
mkdir -p shots
A="adb shell"
$A settings put global hide_error_dialogs 1
shot() { sleep ${2:-3}; adb exec-out screencap -p > shots/$1.png; }
tap() {
  for n in 1 2 3; do
  rm -f u.xml; $A uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull -q /sdcard/u.xml u.xml >/dev/null 2>&1
  python3 - "$1" > t.txt 2>/dev/null <<'PY'
import re,sys,html
t=html.unescape(open('u.xml',encoding='utf8').read())
m=re.search(r'(?:text|content-desc)="(?:'+sys.argv[1]+r')"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t)
if m: print((int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2)
PY
  if [ -s t.txt ]; then $A input tap $(cat t.txt); sleep 2; return; fi; sleep 4; done
  echo "NOT FOUND: $1" | tee -a shots/notes.txt; }
back() { $A input keyevent 4; sleep 2; $A dumpsys window | grep mCurrentFocus | grep -q $P || { echo "RELAUNCH" >> shots/notes.txt; $A am start -W -n $P/$N.MainActivity >/dev/null; sleep 6; }; }
sleep 30
adb root; sleep 5; adb wait-for-device
adb install app/build/outputs/apk/debug/app-debug.apk
$A cmd overlay enable com.android.internal.systemui.navbar.gestural
$A settings put global sysui_demo_allowed 1
demo() { for x in "enter" "clock -e hhmm 0941" "network -e wifi show -e level 4 -e mobile hide" "battery -e level 100 -e plugged false" "notifications -e visible false"; do $A am broadcast -a com.android.systemui.demo -e command $x >/dev/null; done; }
$A pm grant $P android.permission.ACCESS_FINE_LOCATION; $A pm grant $P android.permission.ACCESS_COARSE_LOCATION
adb emu geo fix 3.0588 36.7538
$A am start -W -n $P/$N.MainActivity
sleep 8; for i in 1 2 3; do $A input swipe 540 1800 540 500 300; sleep 1; done; tap "Continue"; sleep 10
demo; tap "Settings"; tap "العربية"
for m in dark light; do
  [ $m = dark ] && w=داكن || w=فاتح
  tap "$w"; shot settings-$m 4; back
  tap "الخريطة"; shot map-$m 25
  tap "الطوارئ"; adb emu geo fix 3.0588 36.7538; shot emergency-$m 8
  $A input swipe 540 1900 540 300 1200; $A input swipe 540 1900 540 300 1200; shot firstaid-$m 4
  tap "التنبيهات"; shot alerts-$m 4
  tap "ولايتي"; shot wilaya-$m 4
  tap "بلاغ جديد"; shot report-$m 8; back
  tap "الخريطة"; sleep 3; tap "الإعدادات"
done
adb logcat -d | grep -E "Process: $P|ANR in $P" -A14 | head -40 | tee -a shots/notes.txt
true
