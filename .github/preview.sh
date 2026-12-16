P=io.github.saddexrnx.radardz
mkdir -p shots
shot() { sleep ${2:-2}; adb exec-out screencap -p > shots/$1.png; }
tap() { # tap the element whose text or description is $1
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull -q /sdcard/u.xml u.xml >/dev/null 2>&1
  python3 - "$1" <<'PY' > t.txt
import re,sys,html
t=html.unescape(open('u.xml',encoding='utf8').read())
m=re.search(r'(?:text|content-desc)="'+re.escape(sys.argv[1])+r'"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t)
print(*( [(int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2] if m else [] ))
PY
  if [ -s t.txt ] && [ "$(wc -w < t.txt)" = 2 ]; then adb shell input tap $(cat t.txt); else echo "NOT FOUND: $1" | tee -a shots/notes.txt; fi; sleep 1.5; }
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n $P/.MainActivity | tee -a shots/notes.txt
shot 01-start 12
tap "Update (about 10 MB)"; shot 02-data 30
adb shell input swipe 400 1200 800 1500 400; shot 03-dragged 4
tap "Latest"; shot 04-latest 2
adb shell input keyevent 4; sleep 1
tap "Near me"; shot 05-near 2
adb shell input keyevent 4; sleep 1
adb emu geo fix 4.46 36.46; adb shell pm grant $P android.permission.ACCESS_FINE_LOCATION; adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION
tap "Near me"; (for i in 1 2 3 4 5 6; do adb emu geo fix 4.46 36.46; sleep 2; done) ; shot 06-near-found 3
adb shell input keyevent 4; sleep 1
tap "Emergency"; shot 07-emergency 2
adb shell input keyevent 4; sleep 1
tap "Search"; adb shell input text bejaia; shot 08-search 2
tap "Béjaïa"; shot 09-bejaia 8
tap "How it works"; shot 10-about 2
adb shell input keyevent 4; sleep 1
tap "EN"; tap "العربية"; shot 11-arabic 3
tap "الأحدث"; shot 12-arabic-latest 2
python3 - <<'PY' > t.txt
PY
adb shell input tap 540 1100; shot 13-card 9
adb shell am force-stop $P; adb shell svc wifi disable; adb shell svc data disable; adb shell am start -W -n $P/.MainActivity >/dev/null; shot 14-offline 8
adb logcat -d | grep -E "FATAL|AndroidRuntime|$P.*(E|W)/" | head -40 | tee -a shots/notes.txt
adb shell dumpsys gfxinfo $P | grep -E "Janky|Total frames|90th" | tee -a shots/notes.txt
true
