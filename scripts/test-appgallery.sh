#!/usr/bin/env bash
# Teste l'APK AppGallery sur un émulateur Android SANS services Google (image « default », pas « google_apis »).
# Usage : bash scripts/test-appgallery.sh chemin/vers/app-release-signed.apk
# Résultat : code de sortie 0 = tout est bon ; fichiers dans out/ (journal, capture d'écran, rapport).
set -u
APK="${1:?chemin de APK manquant}"
PKG=io.github.webnour2026.salat
mkdir -p out
R=out/rapport.txt
: > "$R"
fail=0
say() { echo "$*" | tee -a "$R"; }

say "== 1. L'émulateur n'a ni services Google ni Play Store (sinon le test ne prouve rien) =="
g=$(adb shell pm list packages | tr -d '\r' | grep -E "com.google.android.gms|com.android.vending" || true)
if [ -z "$g" ]; then say "OK"; else say "ÉCHEC : l'émulateur contient Google : $g"; fail=1; fi

say "== 2. Installation =="
if adb install -r "$APK" 2>&1 | tee -a "$R" | grep -q Success; then say "OK"; else say "ÉCHEC : installation"; fail=1; fi

say "== 3. Lancement (30 s) =="
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 30
adb exec-out screencap -p > out/ecran.png 2>/dev/null || true
adb logcat -d > out/logcat.txt 2>&1 || true
if [ -n "$(adb shell pidof "$PKG" | tr -d '\r')" ]; then say "OK : l'appli tourne"; else say "ÉCHEC : l'appli ne tourne plus"; fail=1; fi
top=$(adb shell dumpsys activity activities | tr -d '\r' | grep -m1 -E 'topResumedActivity|mResumedActivity' || true)
say "Écran au premier plan : $top"

say "== 4. Plantages =="
if grep -A8 "FATAL EXCEPTION" out/logcat.txt | grep -q "$PKG"; then
  say "ÉCHEC : plantage de l'appli"; grep -A12 "FATAL EXCEPTION" out/logcat.txt | head -40 | tee -a "$R"; fail=1
else say "OK : aucun plantage"; fi
if grep -E "NoClassDefFoundError|ClassNotFoundException" out/logcat.txt | grep -q "com.google"; then
  say "ÉCHEC : une classe Google est appelée"; grep -E "NoClassDefFoundError|ClassNotFoundException" out/logcat.txt | head -5 | tee -a "$R"; fail=1
else say "OK : aucune classe Google manquante"; fi

say "== 5. Information : alarmes programmées par l'appli (non bloquant) =="
nal=$(adb shell dumpsys alarm | tr -d '\r' | grep -c "$PKG" || true)
say "Alarmes citant l appli : $nal"

say "== 6. Webview =="
w=$(adb shell pm list packages | tr -d '\r' | grep -i webview || true)
say "Paquets webview : ${w:-aucun}"

if [ "$fail" -eq 0 ]; then say "RÉSULTAT : SUCCÈS"; else say "RÉSULTAT : ÉCHEC"; fi
exit "$fail"
