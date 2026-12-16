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
tap "Latest"; for i in 1 2 3 4; do $A input swipe 540 1900 540 700 250; sleep 1; done; shot 02-latest-end
tap "Earthquake [0-9][^\"]*"; shot 03-quake 14; back
tap "Latest"; $A input swipe 540 1900 540 500 300; sleep 1; $A input swipe 540 1900 540 500 300; tap "Adrar[^\"]*"; shot 04-sky 14; back
tap "Emergency"; shot 05-emergency; back
tap "Settings"; tap "Paste your key"; for i in 1 2 3 4; do $A input text 00000000; sleep 2; done; back; tap "Save"; shot 06-badkey 25; back; shot 07-after 3
$A dumpsys gfxinfo $P | grep -E "Janky frames:|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 19-offline 15
adb logcat -d | grep -E "Process: $P|ANR in $P" -A14 | head -60 | tee -a shots/notes.txt
adb logcat -d | grep -iE "mbgl|maplibre|WM-" | grep -E " [EW] " | head -20 | cut -c1-220 | tee -a shots/notes.txt
true
