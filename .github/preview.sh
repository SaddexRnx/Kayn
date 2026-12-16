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
tap "Fires"; shot 02-fires; tap "Fires"
for i in 1 2 3; do $A input swipe 540 1700 540 500 250; sleep 1; done; shot 03-list; back
tap "(Near|[0-9]+ km from) [^\"]*"; shot 04-fire 14; back
tap "Quakes"; tap "Earthquake [^\"]*"; shot 05-quake 12; back
tap "Weather"; tap "[^\"]*, sand and dust[^\"]*|[^\"]*, strong wind[^\"]*|[^\"]*, heavy rain[^\"]*"; shot 06-sky 12; back
tap "My wilaya"; shot 07-pick; $A input text bejaia; sleep 2; tap "B[^\"]*a"; shot 08-wilaya 4
$A input swipe 540 1700 540 500 250; shot 09-wilaya-end
tap "Alerts"; $A input tap 900 420; shot 10-alerts 25
tap "Emergency"; shot 11-emergency; $A input swipe 540 1700 540 500 250; sleep 1; tap "Heater gas"; shot 12-guide; back
$A pm grant $P android.permission.ACCESS_FINE_LOCATION; $A pm grant $P android.permission.ACCESS_COARSE_LOCATION
$A input swipe 540 600 540 1800 250; sleep 1; tap "Show where I am"; for i in 1 2 3 4 5 6; do adb emu geo fix 5.07 36.71; sleep 2; done; shot 13-where 4
tap "New report"; tap "Power cut"; shot 14-report; tap "On the map"; shot 15-place 6; $A input swipe 400 1200 700 1300 400; sleep 2; tap "It's here"; shot 16-placed
tap "Save and send"; shot 17-share 5; back; shot 18-saved 8; back
tap "Map style and layers"; shot 19-layers; tap "Space"; back; shot 20-space 25; tap "Map style and layers"; tap "Simple"; back
tap "Search a town or wilaya"; $A input text oran; shot 21-search 3; back; back
tap "My wilaya"; tap "Settings"; tap "Light"; shot 22-settings; back; tap "Map"; shot 23-light 12
tap "My wilaya"; shot 24-light-wilaya; tap "Settings"; tap "العربية"; back; shot 25-arabic-wilaya; tap "الخريطة"; shot 26-arabic 12; tap "طوارئ|الطوارئ"; shot 27-arabic-emergency; tap "الخريطة"
tap "ولايتي"; tap "الإعدادات"; tap "Français"; tap "Sombre"; back; tap "Carte"; shot 28-french 10
$A dumpsys gfxinfo $P | grep -E "Janky frames:|Total frames|90th" | tee -a shots/notes.txt
$A am force-stop $P; $A svc wifi disable; $A svc data disable; $A am start -W -n $P/.MainActivity >/dev/null; shot 29-offline 15
adb logcat -d | grep -E "Process: $P|ANR in $P" -A14 | head -60 | tee -a shots/notes.txt
adb logcat -d | grep -iE "mbgl|maplibre|WM-" | grep -E " [EW] " | head -20 | cut -c1-220 | tee -a shots/notes.txt
true
