#!/usr/bin/env bash
# Store screenshots: builds the demo in a language, walks its path afresh and saves the screens to docs/screenshots/<lang>/.
#   tools/capture.sh ru|en
set -e
lang=${1:-ru}
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
export JAVA_HOME=${JAVA_HOME:-"/c/Program Files/Android/Android Studio/jbr"}
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
./gradlew assembleDebug -Pdemo -Pshots -Pdemolang=$lang -q
bash tools/install.sh app/build/outputs/apk/debug/app-debug.apk | tail -1
adb shell pm clear app.marginalia.demo >/dev/null
adb shell monkey -p app.marginalia.demo -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 20
out=docs/screenshots/$lang; mkdir -p $out
shot() { adb shell am force-stop app.marginalia.demo; adb shell am start -n app.marginalia.demo/app.marginalia.MainActivity --es open "$1" >/dev/null 2>&1; sleep ${3:-6}; adb exec-out screencap -p > "$out/$2.png"; }
shot path 1-path
shot book 2-book
shot read:12 3-read
shot satchel 4-satchel
shot margins 5-margins
shot map 6-map
shot postcard:wanted 7-postcard 7
shot she:satchel 8-she
shot he:path 0-tmp
rm -f "$out/0-tmp.png"
adb shell am force-stop app.marginalia.demo
echo "saved $out"
