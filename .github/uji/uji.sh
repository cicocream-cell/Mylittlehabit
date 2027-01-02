#!/usr/bin/env bash
set -u
mkdir -p hasil; fail=0
BT=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1)
PKG=$($BT/aapt dump badging lama.apk | sed -n "s/^package: name='\([^']*\)'.*/\1/p")
cek(){ echo "$1: $2" | tee -a hasil/ringkasan.txt; }
ui(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml hasil/$1.xml >/dev/null 2>&1; adb exec-out screencap -p > hasil/$1.png; }
buka(){ adb shell am force-stop $PKG; adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25; }
ver(){ adb shell dumpsys package $PKG | grep -m1 versionName | tr -d ' \r'; }
lewati(){ for i in 1 2 3; do ui tmp; b=$(grep -oE 'text="(Lewati|Mulai)"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' hasil/tmp.xml | head -1 | grep -oE '[0-9]+' | tail -4 | tr '\n' ' '); [ -z "$b" ] && break; set -- $b; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 5; done; rm -f hasil/tmp.*; }
adb logcat -c
adb install -g lama.apk || exit 1
buka; lewati; buka; ui 1-versi-lama
cek "Versi terpasang awal" "$(ver)"
grep -q "Versi baru tersedia" hasil/1-versi-lama.xml && cek "Jendela pembaruan di 3.4" MUNCUL || { cek "Jendela pembaruan di 3.4" "TIDAK TERLIHAT"; fail=1; }
adb root >/dev/null; sleep 5
adb shell "echo penanda > /data/data/$PKG/files/penanda.txt || (mkdir -p /data/data/$PKG/files && echo penanda > /data/data/$PKG/files/penanda.txt)"
adb shell ls /data/data/$PKG/databases > hasil/db-sebelum.txt
adb install -r -g baru.apk && cek "Timpa tanpa uninstall" BERHASIL || { cek "Timpa tanpa uninstall" GAGAL; exit 1; }
buka; ui 2-versi-baru
cek "Versi setelah ditimpa" "$(ver)"
[ "$(adb shell cat /data/data/$PKG/files/penanda.txt | tr -d '\r')" = penanda ] && cek "Berkas penanda" "MASIH ADA" || { cek "Berkas penanda" HILANG; fail=1; }
adb shell ls /data/data/$PKG/databases > hasil/db-sesudah.txt
cek "Database sebelum/sesudah" "$(tr '\n' ' ' < hasil/db-sebelum.txt)/ $(tr '\n' ' ' < hasil/db-sesudah.txt)"
[ -n "$(adb shell pidof $PKG)" ] && cek "Aplikasi 3.6 berjalan" YA || { cek "Aplikasi 3.6 berjalan" TIDAK; fail=1; }
grep -q "Versi baru tersedia" hasil/2-versi-baru.xml && { cek "Jendela pembaruan di 3.6" "MUNCUL (tidak seharusnya)"; fail=1; } || cek "Jendela pembaruan di 3.6" "tidak muncul"
adb logcat -d | grep -E "FATAL EXCEPTION|UpdateChecker" -A8 > hasil/log.txt || true
exit $fail
