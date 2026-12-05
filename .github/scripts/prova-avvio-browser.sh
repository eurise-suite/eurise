#!/usr/bin/env bash
# Avvio del Browser sull'emulatore (vedi prova-avvio-browser.yml).
set -uo pipefail
source "$(dirname "$0")/emulatore-root.sh"
pkg=eu.eurise.browser.debug
apk=$(ls browser/build/outputs/apk/debug/*.apk | head -1)
adb install -r "$apk" | tail -1
adb logcat -c
vivo() { adb shell pidof "$pkg" >/dev/null && echo "VIVO: $1" || echo "MORTO: $1"; }
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 20; vivo "primo avvio"
adb shell am start -a android.intent.action.VIEW -d "https://example.org" "$pkg" >/dev/null 2>&1
sleep 20; vivo "dopo una pagina"
adb shell am start -a android.intent.action.VIEW -d "https://www.wikipedia.org" "$pkg" >/dev/null 2>&1
sleep 15; vivo "dopo una seconda pagina"
adb shell am force-stop "$pkg"; sleep 3
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 20; vivo "riapertura con le schede salvate"
# Porta della sincronizzazione (SyncProvider): chi non è della suite (qui la shell) deve essere respinto.
# Come utente «shell» (uid 2000), non root: da quando le prove girano con «adb root» la chiamata passava ogni controllo
# di permesso e la prova diceva «NO» anche con la porta chiusa (6 dicembre 2026).
out=$(adb shell su 2000 content call --uri "content://$pkg.sync" --method sync --extra computer:s:intruso --extra bm:s:'[]' 2>&1)
echo "content call da fuori: $out" | head -3
case "$out" in *SecurityException*|*"not have permission"*|*Permission*) echo "OK: la sincronizzazione respinge chi non è della suite" ;; *) echo "NO: la sincronizzazione risponde a chi non è della suite" ;; esac
# Indirizzi da un'altra app (5 dicembre 2026): un «file:» condiviso non deve aprire i file privati del Browser.
adb shell am start -W -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "file:///data/data/$pkg/shared_prefs/" \
  -n "$pkg/eu.eurise.browser.BrowserActivity" >/dev/null 2>&1
sleep 10
adb shell uiautomator dump /sdcard/b.xml >/dev/null 2>&1
schermo=$(adb shell cat /sdcard/b.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | tr '\n' ' ')
echo "file: condiviso, sullo schermo: $(echo "$schermo" | cut -c1-300)"
case "$schermo" in *"Index of"*|*"shared_prefs/"*xml*) echo "NO: un file: condiviso da un'altra app apre i file privati del Browser" ;;
  *) echo "OK: un file: condiviso da un'altra app non apre i file privati del Browser" ;; esac
# Link delle pagine verso altre app (6 dicembre 2026): «Chiama» toccato apre il telefono; un rimando della pagina da sola
# chiede prima. Le pagine le serve il computer che fa girare l'emulatore (10.0.2.2 visto dall'emulatore).
pagine=$(mktemp -d)
printf '%s' '<meta name="viewport" content="width=device-width"><a href="tel:5551234" style="display:block;height:100vh;font-size:40px">Chiama</a>' > "$pagine/tel.html"
printf '%s' '<meta name="viewport" content="width=device-width"><p>Attendi</p><script>setTimeout(function(){location.href="tel:5559876"},800)</script>' > "$pagine/rimando.html"
(cd "$pagine" && python3 -m http.server 8765 >/dev/null 2>&1) &
server=$!
sleep 2
davanti() { adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "topResumedActivity|mResumedActivity" | tr -d '\r'; }
adb shell am start -W -a android.intent.action.VIEW -d "http://10.0.2.2:8765/tel.html" "$pkg" >/dev/null 2>&1
sleep 10
dim=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1); w=${dim%x*}; h=${dim#*x}
adb shell input tap $((w / 2)) $((h / 2))
sleep 5
d=$(davanti); echo "tel: toccato, davanti: $d"
case "$d" in *dialer*|*Dialer*|*telecom*) echo "OK: un link tel: toccato in una pagina apre il telefono" ;;
  *) echo "NO: un link tel: toccato in una pagina non apre nulla" ;; esac
adb shell am force-stop com.android.dialer >/dev/null 2>&1; adb shell am force-stop com.google.android.dialer >/dev/null 2>&1
adb shell am start -W -a android.intent.action.VIEW -d "http://10.0.2.2:8765/rimando.html" "$pkg" >/dev/null 2>&1
sleep 10
d=$(davanti)
adb shell uiautomator dump /sdcard/b.xml >/dev/null 2>&1
schermo=$(adb shell cat /sdcard/b.xml 2>/dev/null | grep -o 'text="[^"]*"' | grep -v '=""' | tr '\n' ' ')
echo "rimando a tel:, davanti: $d; sullo schermo: $(echo "$schermo" | cut -c1-300)"
case "$d" in *dialer*|*Dialer*) echo "NO: una pagina apre un'altra app da sola, senza chiedere" ;;
  *) case "$schermo" in *"10.0.2.2 vuole aprire"*) echo "OK: una pagina che vuole aprire un'altra app da sola chiede prima, con il nome del sito" ;;
       *"vuole aprire"*) echo "NO: la domanda non dice quale sito vuole aprire l'altra app" ;;
       *) echo "NO: il rimando a un'altra app non apre nulla e non chiede (l'accesso SSO della Chat non tornerebbe all'app)" ;; esac ;; esac
kill $server 2>/dev/null
# Avvio a freddo, tre volte (ms, dal tocco alla prima immagine): il numero da confrontare tra un giro e l'altro.
for n in 1 2 3; do
  adb shell am force-stop "$pkg"; sleep 2
  t=$(adb shell am start -W -n "$pkg/eu.eurise.browser.BrowserActivity" 2>/dev/null | grep -m1 TotalTime | tr -dc '0-9')
  echo "AVVIO A FREDDO $n: ${t:-?} ms"
done
# Il profilo d'uso che ART ha raccolto (classi e metodi usati): base per il profilo di avvio del Browser.
sleep 8
adb root >/dev/null 2>&1; sleep 3
pid=$(adb shell pidof "$pkg" | tr -d '\r')
[ -n "$pid" ] && adb shell kill -s SIGUSR1 "$pid"
sleep 5
adb shell pm dump-profiles --dump-classes-and-methods "$pkg" >/dev/null 2>&1
mkdir -p profilo
adb pull "/data/misc/profman/$pkg-primary.prof.txt" profilo/ >/dev/null 2>&1 && echo "PROFILO: $(wc -l < profilo/$pkg-primary.prof.txt) righe" || echo "PROFILO: non letto"
# Anche nel registro, compresso (l'archivio della prova non sempre si scarica): righe «PROF:».
[ -f "profilo/$pkg-primary.prof.txt" ] && gzip -9c "profilo/$pkg-primary.prof.txt" | base64 -w 400 | sed 's/^/PROF:/'
echo "===== ERRORI ====="
adb logcat -d -b crash | head -150
adb logcat -d | grep -E "AndroidRuntime|FATAL|libc  |DEBUG   |GeckoRuntime|Gecko.*(rror|xception)|$pkg" | head -200
echo "===== ultimo-errore.txt ====="
adb shell $RUN_AS "$pkg" cat files/ultimo-errore.txt 2>/dev/null || echo "(non leggibile: app non debuggable)"
