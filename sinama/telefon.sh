#!/usr/bin/env bash
# Sanal telefonda uçtan uca sınama: uyarı doğru dakikada, ekran kapalı ve telefon sessizken geliyor mu?
P=tr.derszili; HATA=0
bak() { if eval "$2"; then echo "GECTI  $1"; else echo "KALDI  $1"; HATA=1; fi; }
sh_() { adb shell "$@" | tr -d '\r'; }
yazilar() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | sed 's/>/>\n/g' | grep "package=\"$P\"" \
  | sed -nE 's/.* text="([^"]*)".* content-desc="([^"]*)".* bounds="([^"]*)".*/\3 | \1 | \2/p' | grep -v '| *| *$'; }
siradaki() { sh_ dumpsys alarm | grep -A6 "RTC_WAKEUP.*$P" | grep -oE "origWhen=[0-9-]+ [0-9:.]+" | head -1; }
dokun() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
  local b; b=$(adb shell cat /sdcard/u.xml | sed 's/>/>\n/g' | grep "text=\"$1\"" | grep -oE 'bounds="[^"]*"' | tail -1 | grep -oE '[0-9]+' | tr '\n' ' ')
  [ -z "$b" ] && { echo "bulunamadı: $1"; HATA=1; return; }
  set -- $b; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 2; }
saat_kur() { adb shell "date $1" ; sleep 4; }

adb root; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0
adb shell cmd alarm set-timezone Europe/Istanbul || adb shell setprop persist.sys.timezone Europe/Istanbul
adb install -r "$1"; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb logcat -c

echo "== Pazartesi: ders yok, sıradaki Salı 07:57 olmalı"
saat_kur 122109002026.00
adb shell am start -W -n $P/.AnaEkran | grep -E "Status|TotalTime"; sleep 4
S=$(siradaki); echo "$S"; bak "pazartesi uyarı yok" '[[ "$S" == *"2026-12-22 07:57:00"* ]]'

echo "== Salı 11:40, 393dp telefon: ekran, susturma, dakika seçimi"
adb shell wm size 1080x2400; adb shell wm density 440
saat_kur 121511402026.00
adb shell am force-stop $P; adb shell am start -W -n $P/.AnaEkran >/dev/null; sleep 4
Y=$(yazilar); echo "$Y"; bak "sıradaki ders 12:03 8A MAT" '[[ "$Y" == *"| 12:03 |"* && "$Y" == *"8A MAT · 7. ders"* ]]'
bak "kalan süre 23 dakika" '[[ "$Y" == *"| 23 dakika kaldı |"* ]]'
saat_kur 121511412026.58; sleep 4; Y=$(yazilar); echo "$Y" | sed -n 2,6p; bak "kalan süre kendiliğinden yenilendi" '[[ "$Y" == *"| 21 dakika kaldı |"* ]]'
ust() { echo "$Y" | grep "| $1" | head -1 | sed -E 's/^\[[0-9]+,([0-9]+)\].*/\1/'; }
bak "tabloda saat ile ders aynı hizada" '[ -n "$(ust "07:58")" ] && [ "$(ust "07:58")" = "$(ust "5A&#10;MAT | Salı 1")" ]'
dokun "Sustur"; dokun "Yalnızca bugün"; S=$(siradaki); echo "$S"; bak "bugün susturuldu" '[[ "$S" == *"2026-12-16 07:57:00"* ]]'
dokun 'Sustur[^"]*'; S=$(siradaki); bak "yeniden açıldı" '[[ "$S" == *"2026-12-15 12:02:00"* ]]'
bak "açık olanlarda tik var" '[[ "$Y" == *"1 dk önce"*"✓"*"Önce, açık"* || "$Y" == *"1 dk önce, açık"* ]] && [[ "$Y" == *"Sonra, kapalı"* && "$Y" == *"Titreşim, açık"* ]]'
dokun '1 dk önce[^"]*'; dokun "5 dakika önce"; S=$(siradaki); bak "5 dakika önce" '[[ "$S" == *"2026-12-15 11:58:00"* ]]'
dokun '5 dk önce[^"]*'; dokun "1 dakika önce"; S=$(siradaki); bak "1 dakikaya dönüş" '[[ "$S" == *"2026-12-15 12:02:00"* ]]'

dokun "Sonra"; dokun "2 dakika sonra"; Y=$(yazilar); echo "$Y" | tail -7; bak "2 dk sonra seçildi" '[[ "$Y" == *"2 dk sonra, açık"* ]]'

echo "== Salı 12:01:20, sıradaki 12:02 olmalı"
saat_kur 121512012026.20
adb shell am force-stop $P; adb shell am start -W -n $P/.AnaEkran >/dev/null; sleep 4
S=$(siradaki); echo "$S"; bak "uyarı 12:02:00 için kurulu" '[[ "$S" == *"2026-12-15 12:02:00"* ]]'

echo "== Telefon sessizde, ekran kapalı, derin uykuda"
adb shell cmd audio set-ringer-mode SILENT; sh_ dumpsys audio | grep -iE "mode \(external\)|ringer mode" | head -3
adb shell input keyevent 3; sleep 1; adb shell input keyevent 223; sleep 2
adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle
sh_ dumpsys power | grep -m1 "mWakefulness="
while [ "$(sh_ date +%H%M%S)" -lt 120204 ]; do sleep 1; done
date_=$(sh_ date +%T); echo "saat $date_"
U=$(sh_ dumpsys power | grep -m1 "mWakefulness="); echo "$U"; bak "ekran kendiliğinden açıldı" '[[ "$U" == *Awake* ]]'
A=$(sh_ dumpsys activity activities | grep -m2 ResumedActivity); echo "$A"; bak "tam ekran uyarı açık" '[[ "$A" == *UyariEkrani* ]]'
T=$(sh_ dumpsys vibrator_manager | grep "$P" | tail -4); echo "$T"; bak "sessizde titreşim başladı" '[[ "$T" == *"$P"* ]]'
echo "-- uyarı ekranı"; Y=$(yazilar); echo "$Y"; bak "doğru ders yazıyor" '[[ "$Y" == *"8A MAT"* && "$Y" == *"7. ders"* && "$Y" == *"12:03"* ]]'
bak "uyarı ekranında kenar boşluğu var" '! echo "$Y" | grep -qE "^\[0,"'
N=$(sh_ dumpsys notification --noredact | grep -cE "NotificationRecord.*pkg=$P"); bak "bildirim var" '[ "$N" -ge 1 ]'

echo "== Tamam'a bas"
dokun "Tamam"
N=$(sh_ dumpsys notification --noredact | grep -cE "NotificationRecord.*pkg=$P"); bak "bildirim kapandı" '[ "$N" -eq 0 ]'
echo "-- titreşim geçmişi"; sh_ dumpsys vibrator_manager | grep "$P" | tail -4
S=$(siradaki); echo "$S"; bak "sıradaki uyarı zilden 2 dk sonra" '[[ "$S" == *"2026-12-15 12:05:00"* ]]'
echo "== Zilden sonraki uyarı"
saat_kur 121512042026.40
adb shell input keyevent 223; while [ "$(sh_ date +%H%M%S)" -lt 120503 ]; do sleep 1; done
Y=$(yazilar); echo "$Y"; bak "zil sonrası uyarı doğru" '[[ "$Y" == *"2 dakika önce başladı"* && "$Y" == *"8A MAT"* ]]'
N=$(sh_ dumpsys notification --noredact | grep -cE "NotificationRecord.*pkg=$P"); bak "zil sonrası bildirim var" '[ "$N" -ge 1 ]'
sleep 4; T=$(sh_ dumpsys vibrator_manager | grep -iE "mCurrentVibration|CurrentVibration *[=:]" | head -3); echo "$T"; bak "titreşim kısa sürdü ve bitti" '[[ "$T" != *"$P"* ]]'
sh_ dumpsys vibrator_manager | grep -E "$P" | grep -iE "duration|FINISHED" | tail -3
dokun "Tamam"
S=$(siradaki); echo "$S"; bak "sıradaki Çarşamba 07:57" '[[ "$S" == *"2026-12-16 07:57:00"* ]]'

echo "== Telefon kullanılırken (ekran açık) deneme uyarısı"
adb shell input keyevent 224; adb shell wm dismiss-keyguard; sleep 1
adb shell am start -W -n $P/.AnaEkran >/dev/null; sleep 3; dokun "Dene"; adb shell input keyevent 3; sleep 14
N=$(sh_ dumpsys notification --noredact | grep -cE "NotificationRecord.*pkg=$P"); bak "ekran açıkken bildirim geldi" '[ "$N" -ge 1 ]'

echo "== Yeniden başlatma"
adb reboot; sleep 5; adb wait-for-device
for i in $(seq 1 90); do [ "$(sh_ getprop sys.boot_completed)" = 1 ] && break; sleep 2; done; sleep 25
sh_ date; S=$(siradaki); echo "$S"; bak "yeniden başlatınca uyarı uygulama açılmadan kuruldu" '[[ "$S" == *" "*":"* ]]'

echo "== Çökme kaydı"
C=$(adb logcat -d -b crash | grep -A12 "$P"); echo "$C"; bak "çökme yok" '[ -z "$C" ]'
exit $HATA
