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
$A dumpsys gfxinfo $P reset >/dev/null
tap "Search"; shot 02-search-empty 4; tap "Wilaya or town"; $A input text bejaia; shot 03-search 4
tap "Béjaïa"; shot 04-bejaia 15
tap "Show all of Algeria"; $A input tap 735 850; sleep 4
tap "How it works"; shot 05-about 4; back
$A pm grant $P android.permission.ACCESS_FINE_LOCATION; $A pm grant $P android.permission.ACCESS_COARSE_LOCATION
tap "Near me"; for i in 1 2 3 4 5 6; do adb emu geo fix 5.70 36.15; sleep 2; done; shot 06-near 4
tap "[^\"]*ago · [^\"]*"; shot 07-card 12
$A am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:$P; shot 08-icon 6
$A dumpsys gfxinfo $P | grep -E "Janky|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 15-offline 12
adb logcat -d | grep -E "Process: $P|ANR in $P" -A12 | head -60 | tee -a shots/notes.txt
true
