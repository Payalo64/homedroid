#!/usr/bin/env bash
# Ukrainian phone screenshots for README.uk.md, taken on an Android emulator (see
# .github/workflows/uk-screenshots.yml). Needs adb, a booted emulator image that allows
# `adb root` (google_apis) and an x86_64 Homedroid APK:
#   tools/marketing/phone-shots-uk.sh path/to/homedroid-x86_64.apk out-dir
# Writes phone-main.png, phone-apps.png, phone-settings.png, phone-macropads.png and
# phone-dock.png. The phone runs a fresh install: no modules installed, demo status bar.
set -uo pipefail
apk=$1 out=$2 pkg=dev.homedroid
mkdir -p "$out"
log() { echo "== $*"; }
sh() { adb shell "$@"; }
booted() { for _ in $(seq 1 90); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && return 0; sleep 2; done; return 1; }
shot() { sleep "${2:-4}"; sh screencap -p "/sdcard/$1.png" && adb pull "/sdcard/$1.png" "$out/$1.png" >/dev/null && log "saved $1"; }

log install
for _ in $(seq 1 60); do sh pm path android >/dev/null 2>&1 && break; sleep 2; done
for try in 1 2 3; do adb install -r -g "$apk" && break; [ $try = 3 ] && exit 1; sleep 15; done
sh settings put global window_animation_scale 0
sh settings put global transition_animation_scale 0
sh settings put global animator_duration_scale 0
sh dumpsys deviceidle whitelist +$pkg
sh cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow
sh settings put secure immersive_mode_confirmations confirmed
sh settings put system time_12_24 24
if ! sh getprop persist.sys.locale | grep -q '^uk'; then
  log "switching the emulator to Ukrainian"
  adb root; sleep 3; adb wait-for-device
  sh setprop persist.sys.locale uk-UA
  sh setprop ctl.restart zygote
  sleep 40; adb wait-for-device; booted
  for _ in $(seq 1 60); do sh pm path android >/dev/null 2>&1 && break; sleep 2; done; sleep 10
fi
log "system language: $(sh getprop persist.sys.locale)"

sh pm grant $pkg android.permission.POST_NOTIFICATIONS || true
sh dumpsys deviceidle whitelist +$pkg
sh cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow
log "first start (creates the settings file)"
sh am start -W -n $pkg/.MainActivity
sleep 6
sh am force-stop $pkg

log "Ukrainian language for the app"
adb root; sleep 3; adb wait-for-device; booted
prefs=/data/data/$pkg/shared_prefs/config.xml
uid=$(sh stat -c %u /data/data/$pkg | tr -d '\r')
sh "if [ -f $prefs ] && grep -q 'name=\"language\"' $prefs; then sed -i 's#<string name=\"language\">[^<]*</string>#<string name=\"language\">uk</string>#' $prefs;
    elif [ -f $prefs ]; then sed -i 's#</map>#    <string name=\"language\">uk</string>\n</map>#' $prefs;
    else mkdir -p /data/data/$pkg/shared_prefs; printf '<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?>\n<map>\n    <string name=\"language\">uk</string>\n</map>\n' > $prefs; fi;
    chown $uid:$uid /data/data/$pkg/shared_prefs $prefs; chmod 660 $prefs; restorecon -R /data/data/$pkg/shared_prefs"
sh cat $prefs

log "quiet status bar"
sh settings put global sysui_demo_allowed 1
sh am broadcast -a com.android.systemui.demo -e command enter >/dev/null
sh am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1200 >/dev/null
sh am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e level 4 -e datatype none >/dev/null
sh am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged true >/dev/null
sh am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null

log "start the server"
sh pm grant $pkg android.permission.POST_NOTIFICATIONS || true
sh dumpsys package $pkg | grep -i "POST_NOTIFICATIONS" | head -3
sh am start -W -n $pkg/.MainActivity
sleep 3
sh am start-foreground-service -n $pkg/.ServerService || sh am startservice -n $pkg/.ServerService
sleep 45
sh am start -W -n $pkg/.MainActivity
shot phone-main 8

sh am start -W -n $pkg/.AppsActivity
shot phone-apps 8

sh am start -W -n $pkg/.SettingsActivity
shot phone-settings 5

sh am start -W -n $pkg/.MacroPadActivity
shot phone-macropads 6

log "dock, landscape"
sh settings put system accelerometer_rotation 0
sh settings put system user_rotation 1
sh am start -W -n $pkg/.DockActivity
shot phone-dock 8
sh settings put system user_rotation 0

sh "logcat -d | grep -i -E 'homedroid|AndroidRuntime' | tail -300" > "$out/logcat.txt" 2>&1
ls -la "$out"
