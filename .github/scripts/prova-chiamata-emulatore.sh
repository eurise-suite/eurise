#!/usr/bin/env bash
# Prova della fine chiamata del Telefono (12 dicembre 2026, docs/SICUREZZA.md): a fine chiamata foto e nome «scappano» in
# alto a sinistra sul telefono del proprietario. Sull'emulatore, con le animazioni accese, «prima» e «dopo»:
# chiamata in uscita verso un numero finto (la rete dell'emulatore la accetta con `gsm accept`), poi tre modi di finire:
#   A. chiude l'altro (gsm cancel) con la schermata della chiamata davanti;
#   B. si tocca «Chiudi»;
#   C. si va alla Home durante la chiamata (la bolla si apre, com'è giusto) e poi chiude l'altro.
# Di ogni fine si filma lo schermo: un foglio di fotogrammi (12 al secondo) va nel registro in base64, con le righe del
# sistema su bolla (pinned) e transizioni, e la posizione della foto nei fotogrammi (dove sta il cerchio della foto).
# Esito: «NO» se dopo la fine compare la bolla o la finestra della chiamata si rimpicciolisce verso un angolo.
set -uo pipefail

PK=eu.eurise.phone.debug
NUM=3331234567
rm -rf foto; mkdir -p foto
ESITI=0

nota() { echo "     $*"; }
ok() { echo "OK   $*"; }
ko() { echo "NO   $*"; ESITI=1; }

vista() { adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; adb shell cat /sdcard/v.xml 2>/dev/null; }
centro() { # selettore → "x y" del primo nodo
  vista | tr '>' '>\n' | grep -m1 "$1" | grep -o 'bounds="[^"]*"' | head -1 |
    sed -E 's/bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]"/\1 \2 \3 \4/' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'
}
tocca() { local p; p=$(centro "$1"); [ -n "$p" ] && adb shell input tap $p; }

prepara() { # apk (sopra quello di prima, senza disinstallare: Telecom tiene il legame con il Telefono predefinito)
  adb install -r -d -g "$1" | tail -1
  for p in CALL_PHONE READ_CALL_LOG WRITE_CALL_LOG READ_CONTACTS WRITE_CONTACTS READ_PHONE_STATE READ_CALENDAR POST_NOTIFICATIONS; do
    adb shell pm grant $PK android.permission.$p 2>/dev/null
  done
  adb shell appops set $PK USE_FULL_SCREEN_INTENT allow 2>/dev/null
  adb shell cmd role add-role-holder android.app.role.DIALER $PK 2>&1 | head -2
  echo "  dialer: $(adb shell cmd role get-role-holders android.app.role.DIALER | tr -d '\r')"
}

chiama() { # → 0 se la chiamata è attiva e la schermata della chiamata è davanti
  adb emu gsm cancel $NUM >/dev/null 2>&1
  sleep 5
  # Una finestra d'errore di Telecom rimasta dalla chiamata di prima (Android 16) si chiude.
  adb shell dumpsys activity activities | tr -d '\r' | grep -q "topResumedActivity.*ErrorDialogActivity" && { adb shell input keyevent KEYCODE_BACK; sleep 2; }
  adb shell input keyevent KEYCODE_HOME; sleep 1
  adb shell am start -a android.intent.action.CALL -d tel:$NUM >/dev/null 2>&1
  sleep 4
  adb emu gsm accept $NUM >/dev/null 2>&1
  sleep 4
  local top; top=$(adb shell dumpsys activity activities | tr -d '\r' | grep -m1 -E "topResumedActivity|mResumedActivity" )
  echo "  in primo piano: $top"
  echo "$top" | grep -q "CallActivity"
}

# Filma la fine: $1 nome, $2 comando che fa finire la chiamata
filma_fine() {
  local nome=$1 fine=$2 t0 t1 ss
  adb logcat -c
  adb shell rm -f /sdcard/fine.mp4
  adb shell screenrecord --time-limit 9 --bit-rate 4000000 /sdcard/fine.mp4 &
  local rec=$!
  t0=$(date +%s.%N); sleep 1.5
  t1=$(date +%s.%N)
  eval "$fine"
  # Bolla nei secondi dopo la fine (la si cerca più volte: compare e sparisce in fretta).
  local pin=0
  for _ in $(seq 1 14); do
    adb shell dumpsys activity activities 2>/dev/null | tr -d '\r' | grep -q "mode=pinned\|windowingMode=pinned" && pin=$((pin + 1))
    sleep 0.25
  done
  wait $rec 2>/dev/null
  adb pull /sdcard/fine.mp4 "foto/$fase-$nome.mp4" >/dev/null 2>&1
  ss=$(echo "$t1 - $t0 - 0.4" | bc)
  echo "  $fase $nome: controlli con la bolla aperta dopo la fine: $pin su 14"
  adb logcat -d 2>/dev/null | grep -i -E "pinned|enterPip|PipTransition|PictureInPicture|auto.?enter|TRANSIT_(CLOSE|TO_BACK|PIP)|ShellTransitions.*(type|PIP)" |
    grep -v -i "uiautomator" | head -14 | cut -c1-220 | sed "s/^/  $fase $nome sistema: /"
  if [ -f "foto/$fase-$nome.mp4" ]; then
    ffmpeg -loglevel error -y -ss "$ss" -i "foto/$fase-$nome.mp4" -t 3 -vf "fps=12,scale=108:-1,tile=12x3:padding=2:color=white" -frames:v 1 "foto/$fase-$nome-foglio.jpg"
    [ -f "foto/$fase-$nome-foglio.jpg" ] && echo "FOGLIO $fase-$nome $(base64 -w0 "foto/$fase-$nome-foglio.jpg")"
    # Dove sta la foto: per ogni fotogramma, il centro dei punti chiari del cerchio della foto (lo sfondo è blu notte).
    python3 .github/scripts/fine_chiamata.py "foto/$fase-$nome.mp4" "$ss" "$fase $nome" 2>&1 | sed 's/^/  /'
  fi
  if [ "$nome" != "C-bolla" ]; then
    if [ "$pin" -gt 0 ]; then ko "$fase $nome: a fine chiamata la schermata va nella bolla (foto e nome verso l'angolo)"
    else ok "$fase $nome: a fine chiamata nessuna bolla"; fi
  else
    if [ "$pin" -gt 3 ]; then ko "$fase $nome: la bolla resta aperta dopo la fine della chiamata"
    else ok "$fase $nome: la bolla si chiude con la chiamata"; fi
  fi
  sleep 3
}

for fase in prima dopo; do
  apk=$(ls apk-$fase/*.apk 2>/dev/null | head -1)
  [ -n "$apk" ] || { ko "$fase: manca l'APK del Telefono"; continue; }
  echo "=== $fase ($apk, $(stat -c %s "$apk") byte) ==="
  prepara "$apk"
  adb shell settings put global window_animation_scale 1
  adb shell settings put global transition_animation_scale 1
  adb shell settings put global animator_duration_scale 1

  if chiama; then filma_fine A-chiude-l-altro "adb emu gsm cancel $NUM"; else ko "$fase: la chiamata A non parte"; vista | head -c 600; echo; fi
  if chiama; then filma_fine B-tasto-chiudi "tocca 'text=\"Chiudi\"'"; else ko "$fase: la chiamata B non parte"; fi
  if chiama; then
    adb shell input keyevent KEYCODE_HOME; sleep 3
    echo "  $fase C: bolla aperta con la chiamata in corso: $(adb shell dumpsys activity activities | tr -d '\r' | grep -c 'mode=pinned\|windowingMode=pinned')"
    filma_fine C-bolla "adb emu gsm cancel $NUM"
  else ko "$fase: la chiamata C non parte"; fi
  adb emu gsm cancel $NUM >/dev/null 2>&1
done

exit $ESITI
