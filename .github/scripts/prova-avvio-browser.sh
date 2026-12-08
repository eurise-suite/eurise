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
# Webapp (8 dicembre 2026): WebAppActivity ora è raggiungibile dalle app della suite (la Postazione), con il permesso di
# firma. Da fuori (shell, uid 2000) deve essere respinta.
out=$(adb shell su 2000 am start -W -a android.intent.action.VIEW -d "https://example.com" -n "$pkg/eu.eurise.browser.WebAppActivity" 2>&1)
echo "webapp da fuori: $(echo "$out" | tr -d '\r' | grep -m1 -E "Error|Security|Permission|Status")"
case "$out" in *SecurityException*|*"Permission Denial"*|*"not have permission"*) echo "OK: la webapp del Browser respinge chi non è della suite" ;; *) echo "NO: la webapp del Browser si apre da fuori" ;; esac
adb shell am force-stop "$pkg"; sleep 2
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
# Permessi dei siti (6 dicembre 2026, decisione del proprietario): prima fotocamera, microfono e posizione erano negati a
# tutti senza domande. Ora il sito chiede, con il suo nome; Android chiede il suo permesso solo dopo il sì al sito;
# «Solo questa volta» vale fino alla pagina dopo; le notifiche dei siti restano negate senza domande. Le pagine stanno su
# localhost (adb reverse): per Gecko è un sito sicuro, come serve a fotocamera e posizione.
cat > "$pagine/posizione.html" <<'HTML'
<meta name="viewport" content="width=device-width"><h1 id="r">ATTESA</h1><script>
navigator.geolocation.getCurrentPosition(function(p){r.textContent='POSIZIONE-OK '+p.coords.latitude.toFixed(1)},
  function(e){r.textContent='POSIZIONE-NO '+e.code},{timeout:120000,maximumAge:600000,enableHighAccuracy:true});
</script>
HTML
cat > "$pagine/fotocamera.html" <<'HTML'
<meta name="viewport" content="width=device-width"><h1 id="r">ATTESA</h1><button id="b" style="width:100%;height:70vh;font-size:40px">Fotocamera</button><script>
b.onclick=function(){navigator.mediaDevices.getUserMedia({video:true}).then(function(s){r.textContent='CAMERA-OK';s.getTracks().forEach(function(t){t.stop()})},
  function(e){r.textContent='CAMERA-NO '+e.name})};
</script>
HTML
cat > "$pagine/notifiche.html" <<'HTML'
<meta name="viewport" content="width=device-width"><h1 id="r">ATTESA</h1><button id="b" style="width:100%;height:70vh;font-size:40px">Notifiche</button><script>
b.onclick=function(){Notification.requestPermission().then(function(p){r.textContent='NOTIFICHE-'+p})};
</script>
HTML
adb reverse tcp:8765 tcp:8765 >/dev/null 2>&1
adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb emu geo fix 9.19 45.46 >/dev/null 2>&1
mkdir -p foto
scatta() { adb exec-out screencap -p > "foto/browser-$1.png" 2>/dev/null || true; }
leggi() { adb shell uiautomator dump /sdcard/b.xml >/dev/null 2>&1; adb shell cat /sdcard/b.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | tr '\n' ' '; }
premi() { # parte dell'attributo
  adb shell uiautomator dump /sdcard/b.xml >/dev/null 2>&1
  local b; b=$(adb shell cat /sdcard/b.xml 2>/dev/null | tr '>' '\n' | grep -m1 -- "$1" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
  set -- $b; [ $# -eq 4 ] && { adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; }; return 1
}
consenti_android() { # la finestra di Android, se c'è
  premi 'permission_allow_foreground_only_button' || premi 'permission_allow_button' || premi 'text="While using the app"' || premi 'text="Allow"'
}
aspetta() { # testo atteso nella pagina, secondi
  local i; for i in $(seq 1 "$2"); do leggi | grep -q "$1" && return 0; sleep 1; done; return 1
}
# 1) Posizione, «Solo questa volta»
adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8765/posizione.html" "$pkg" >/dev/null 2>&1
sleep 8; s=$(leggi); scatta 1-posizione-domanda
echo "posizione chiesta, sullo schermo: $(echo "$s" | cut -c1-300)"
if echo "$s" | grep -q "localhost vuole usare: posizione"; then
  echo "OK: un sito che chiede la posizione fa la domanda, con il nome del sito"
  premi 'text="Solo questa volta"'; sleep 3; scatta 2-posizione-android; consenti_android; sleep 2
  # L'emulatore dà una posizione solo quando gliene arriva una: la si rimanda mentre il motore ascolta (prima, una sola
  # volta prima della domanda, la pagina andava in timeout, codice 3). La pagina chiede l'alta precisione: senza, Gecko usa
  # il fornitore di rete, che sull'emulatore non c'è (la posizione finta arriva solo dal GPS).
  for _ in $(seq 1 12); do adb emu geo fix 9.19 45.46 >/dev/null 2>&1; leggi | grep -q "POSIZIONE-" && break; sleep 3; done
  if aspetta "POSIZIONE-OK" 10; then echo "OK: con «Solo questa volta» il sito riceve la posizione"
  else
    # Respinto si vede subito (codice 1); in attesa o in timeout (codice 3) vuol dire permesso dato e nessuna posizione
    # dall'emulatore: la posizione finta di «geo fix» a Gecko non arriva (6 dicembre 2026), si guarda sul telefono.
    p=$(leggi)
    case "$p" in *"POSIZIONE-NO 1"*) echo "NO: con «Solo questa volta» il sito risulta respinto" ;;
      *ATTESA*|*"POSIZIONE-NO 3"*|*"POSIZIONE-NO 2"*) echo "     con «Solo questa volta» il permesso passa (pagina in attesa, non respinta); l'emulatore non dà la posizione a Gecko: da vedere sul telefono" ;;
      *) echo "NO: con «Solo questa volta» il sito non riceve la posizione ($(echo "$p" | cut -c1-200))" ;; esac
  fi
  scatta 3-posizione-data
  # La pagina dopo: «Solo questa volta» non vale più, si chiede di nuovo; con «No» il sito non la riceve.
  adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8765/posizione.html?di-nuovo" "$pkg" >/dev/null 2>&1
  sleep 8; s=$(leggi); scatta 4-posizione-di-nuovo
  if echo "$s" | grep -q "vuole usare: posizione"; then
    echo "OK: «Solo questa volta» vale fino alla pagina dopo (il sito chiede di nuovo)"
    premi 'text="No"'; sleep 3
    aspetta "POSIZIONE-NO 1" 15 && echo "OK: con «No» il sito non riceve la posizione" || echo "NO: con «No» il sito non risulta respinto ($(leggi | cut -c1-200))"
  else echo "NO: dopo «Solo questa volta» la pagina dopo riceve la posizione senza chiedere ($(echo "$s" | cut -c1-200))"; fi
else
  echo "NO: un sito che chiede la posizione non fa nessuna domanda ($(echo "$s" | grep -o 'POSIZIONE-[A-Z]* *[0-9]*' | head -1))"
fi
echo "permessi di Android del Browser: $(adb shell dumpsys package "$pkg" | grep -E 'LOCATION|CAMERA|RECORD_AUDIO' | grep -o '[A-Z_]*: granted=[a-z]*' | tr '\n' ' ')"
# 2) Fotocamera, «Sempre su questo sito» (l'emulatore ha una fotocamera finta; se non c'è, si dice)
adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8765/fotocamera.html" "$pkg" >/dev/null 2>&1
sleep 8; premi 'text="Fotocamera"' || adb shell input tap $((w / 2)) $((h / 2)); sleep 5
s=$(leggi); scatta 5-fotocamera-domanda
echo "fotocamera chiesta, sullo schermo: $(echo "$s" | cut -c1-300)"
if echo "$s" | grep -q "localhost vuole usare: fotocamera"; then
  echo "OK: un sito che chiede la fotocamera fa la domanda prima di Android, con il nome del sito"
  premi 'text="Sempre su questo sito"'; sleep 3; scatta 6-fotocamera-android; consenti_android; sleep 3
  aspetta "CAMERA-OK" 25 && echo "OK: con «Sempre» il sito riceve la fotocamera" || echo "NO: con «Sempre» il sito non riceve la fotocamera ($(leggi | cut -c1-200))"
  adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8765/fotocamera.html?ancora" "$pkg" >/dev/null 2>&1
  sleep 8; premi 'text="Fotocamera"'; sleep 5; s=$(leggi)
  if echo "$s" | grep -q "vuole usare"; then echo "NO: dopo «Sempre» il sito chiede di nuovo"
  else aspetta "CAMERA-OK" 20 && echo "OK: dopo «Sempre» il sito riceve la fotocamera senza chiedere" || echo "NO: dopo «Sempre» il sito non riceve la fotocamera ($(leggi | cut -c1-200))"; fi
elif echo "$s" | grep -q "CAMERA-NO NotFoundError"; then echo "     (l'emulatore non ha una fotocamera: prova saltata)"
else echo "NO: un sito che chiede la fotocamera non fa nessuna domanda ($(echo "$s" | grep -o 'CAMERA-[A-Z]* *[A-Za-z]*' | head -1))"; fi
scatta 7-fotocamera-fine
# 3) Notifiche: negate senza domande
adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8765/notifiche.html" "$pkg" >/dev/null 2>&1
sleep 8; premi 'text="Notifiche"' || adb shell input tap $((w / 2)) $((h / 2)); sleep 5
s=$(leggi); scatta 8-notifiche
if echo "$s" | grep -q "vuole usare"; then echo "NO: un sito che chiede le notifiche fa una domanda (dovevano restare negate)"
elif echo "$s" | grep -q "NOTIFICHE-denied"; then echo "OK: le notifiche dei siti restano negate, senza domande"
else echo "NO: la richiesta di notifiche non ha risposto ($(echo "$s" | cut -c1-200))"; fi
adb reverse --remove tcp:8765 >/dev/null 2>&1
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
