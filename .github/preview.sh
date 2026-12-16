P=io.github.saddexrnx.radardz
mkdir -p shots
A="adb shell"
$A settings put global hide_error_dialogs 1
shot() { sleep ${2:-3}; adb exec-out screencap -p > shots/$1.png; }
tap() { # tap the first element whose text or description matches the pattern $1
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
sleep 45
adb install app/build/outputs/apk/debug/app-debug.apk
$A am start -W -n $P/.MainActivity | tee -a shots/notes.txt
shot 01-start 40
$A input swipe 400 1200 800 1600 600; shot 02-dragged 6
tap "Show the whole country|Whole country"; tap "Last 6 h"; shot 03-sixhours 2; tap "Last 24 h"
tap "Latest"; shot 04-latest 2
tap "[^\"]*ago · [^\"]*"; shot 05-card 12
back
tap "Near me"; shot 06-near 2; back
$A pm grant $P android.permission.ACCESS_FINE_LOCATION; $A pm grant $P android.permission.ACCESS_COARSE_LOCATION
tap "Near me"; for i in 1 2 3 4 5 6; do adb emu geo fix 4.46 36.46; sleep 2; done; shot 07-near-found 3; back
tap "Emergency"; shot 08-emergency 2
tap "Civil Protection"; shot 09-dial 8; back; back
$A am start -n $P/.MainActivity; sleep 3; tap "Map"
tap "Search[^\"]*"; tap "Wilaya[^\"]*|Search[^\"]*"; $A input text bejaia; shot 10-search 3
tap "Béjaïa"; shot 11-bejaia 15
tap "How it works|About[^\"]*"; shot 12-about 3; back
tap "EN|English"; tap "العربية"; shot 13-arabic 4
tap "الأحدث"; shot 14-arabic-latest 3; back
$A dumpsys gfxinfo $P | grep -E "Janky|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 15-offline 12
adb logcat -d | grep -E "Process: $P|ANR in $P" -A12 | head -60 | tee -a shots/notes.txt
true
