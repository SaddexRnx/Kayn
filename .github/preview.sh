P=io.github.saddexrnx.radardz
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
back() { $A input keyevent 4; sleep 2; }
sleep 30
adb install app/build/outputs/apk/debug/app-debug.apk
$A am start -W -n $P/.MainActivity | tee -a shots/notes.txt
shot 01-start 60
$A dumpsys gfxinfo $P reset >/dev/null
$A input swipe 300 1300 800 1600 500; shot 02-dragged 8
tap "Show all of Algeria"; tap "Map style and layers"; shot 03-layers; tap "From space"; back; shot 04-space 25
tap "Map style and layers"; tap "Streets"; back; shot 05-streets 15
tap "Map style and layers"; tap "Dark"; back
tap "Latest"; $A input swipe 540 1900 540 500 300; sleep 1; $A input swipe 540 1900 540 500 300; shot 06-latest; tap "Earthquake [0-9.]*"; shot 07-quake 12; back
tap "Alerts"; tap "My wilaya"; tap "Search"; $A input text relizane; sleep 2; back; tap "Relizane"; shot 08-home
tap "Send me alerts"; shot 09-alerts 45; back; $A cmd statusbar expand-notifications; shot 10-notes 4; $A cmd statusbar collapse; sleep 2
tap "Alerts"; shot 11-received; back
$A pm grant $P android.permission.ACCESS_FINE_LOCATION; $A pm grant $P android.permission.ACCESS_COARSE_LOCATION
tap "Near me"; for i in 1 2 3 4 5 6; do adb emu geo fix 5.70 36.15; sleep 2; done; shot 12-near 6; back; shot 13-town 12
tap "Report"; tap "[^\"]*Power cut"; $A input swipe 540 1900 540 700 300; sleep 1; tap "Save and send"; shot 14-share 5; back; shot 15-reported 6
tap "Settings"; tap "Paste your key"; $A input text 00000000000000000000000000000000; back; tap "Save"; shot 16-badkey 20; back
tap "Settings"; tap "العربية"; back; tap "عرض الجزائر كاملة"; shot 17-arabic 15; $A input tap 985 1620; sleep 2; $A input tap 985 1620; $A input tap 95 1620; sleep 2; $A input tap 95 1620;  shot 18-arabic-near 15
$A dumpsys gfxinfo $P | grep -E "Janky frames:|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 19-offline 15
adb logcat -d | grep -E "Process: $P|ANR in $P" -A14 | head -60 | tee -a shots/notes.txt
adb logcat -d | grep -iE "mbgl|maplibre|WM-" | grep -E " [EW] " | head -20 | cut -c1-220 | tee -a shots/notes.txt
true
