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
tap "Fires[^\"]*"; shot 02-fires; back
tap "(?:Near|[0-9]+ km from) [^\"]*"; shot 03-fire 14; back
tap "Map style and layers"; tap "Space"; back; shot 04-space 20; tap "Map style and layers"; tap "Simple"; back
tap "My wilaya"; tap "Blida"; tap "Settings"; tap "Dark"; back; shot 05-wilaya; tap "Map"; shot 06-dark 12
tap "New report"; tap "Water cut"; shot 07-report; tap "On the map"; shot 07b-place 8; tap "[^\"]*(?:this place|here|Here)[^\"]*"; shot 07c-placed; tap "Close"
tap "Emergency"; shot 08-emergency; tap "Map"
$A dumpsys gfxinfo $P | grep -E "Janky frames:|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 29-offline 15
N=$(date +%s)000
echo "[{\"id\":\"0\",\"kind\":\"WATER\",\"text\":\"Depuis 8h ce matin\",\"lat\":36.47,\"lng\":2.83,\"at\":$((N-7200000)),\"last\":$((N-600000)),\"yes\":12}]" > r.json
$A am force-stop $P; adb push r.json /data/local/tmp/r.json >/dev/null; $A "run-as $P cp /data/local/tmp/r.json files/reports.json"
$A am start -W -n $P/.MainActivity >/dev/null; sleep 12
tap "Reports"; shot 30-reports; tap "Water cut"; shot 31-water 10; tap "Me too"; shot 32-nonet; back
tap "My wilaya"; shot 33-home; tap "Settings"; tap "العربية"; shot 34-settings; back; tap "الخريطة"; shot 35-arabic 8
adb logcat -d | grep -E "Process: $P|ANR in $P" -A14 | head -60 | tee -a shots/notes.txt
adb logcat -d | grep -iE "mbgl|maplibre|WM-" | grep -E " [EW] " | head -20 | cut -c1-220 | tee -a shots/notes.txt
true
