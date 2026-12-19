#!/usr/bin/env bash
# Prova delle porte d'ingresso sull'emulatore (vedi .github/workflows/prova-porte.yml e docs/SICUREZZA.md).
# «prima» ci si aspetta di vedere i buchi (serve a dimostrare che la prova li trova); «dopo» devono essere tutti chiusi
# per la curiosa e tutti aperti (tranne il Ponte) per l'amica. L'esito della prova dipende solo da «dopo».
set -uo pipefail
source "$(dirname "$0")/emulatore-root.sh"
esito=0
ok() { echo "OK   $*"; }
ko() { echo "NO   $*"; esito=1; }
nota() { echo "     $*"; }

installa() { # cartella
  for f in "$1"/*.apk; do
    out=$(adb install -r -g "$f" 2>&1 | tail -1); echo "  $(basename "$f"): $out"
  done
}
togli() {
  for p in eu.eurise.hub.debug eu.eurise.password.debug eu.eurise.messages.debug eu.eurise.keyboard.debug eu.eurise.postazione.debug eu.eurise.phone.debug eu.eurise.mail.debug eu.eurise.read.debug eu.eurise.chat.debug eu.eurise.gallery.debug eu.eurise.camera.debug org.esempio.curiosa org.esempio.amica; do
    adb uninstall "$p" >/dev/null 2>&1 || true
  done
}
bussa() { # pacchetto → righe «porta=STATO …»
  adb logcat -c
  adb shell am start -W -n "$1/org.esempio.curiosa.Prova" >/dev/null 2>&1
  for _ in $(seq 1 40); do
    adb logcat -d -s EURISE-PROVA:I | grep -q "fine" && break
    sleep 1
  done
  adb logcat -d -s EURISE-PROVA:I | sed -n 's/.*EURISE-PROVA: //p'
}
stato() { echo "$2" | grep -m1 "^$1=" | sed 's/^[^=]*=\([A-Z]*\).*/\1/'; }
attesa() { # esito, porta, atteso, descrizione
  s=$(stato "$2" "$1")
  if [ "$s" = "$3" ]; then ok "$4 ($2=$s)"; else ko "$4 ($2=${s:-nessuna risposta}, atteso $3)"; fi
}

# Messaggi, revisione del 5 dicembre 2026. Con le app «prima» si vede l'errore (nota), con quelle «dopo» deve essere chiuso.
# 1) Un'app qualunque apre la conversazione con un numero vero e passa un altro numero: la risposta deve andare al vero.
# 2) Messaggi non è l'app per gli SMS: «Manda» deve far partire l'SMS (prima spariva il testo e non partiva nulla).
# 3) Invio programmato: si vede nella conversazione e si annulla.
# 4) Senza l'app Eurise e senza Leggi: niente «Da fare» né «Traduci» (Messaggi funziona da sola).
MSG=eu.eurise.messages.debug
mkdir -p foto
foto() { adb exec-out screencap -p > "foto/$1.png" 2>/dev/null || true; }
tocca() { # parte dell'attributo da cercare, es. 'text="SMS a'
  adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1
  local b; b=$(adb shell cat /sdcard/m.xml 2>/dev/null | tr '>' '\n' | grep -m1 -- "$1" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
  set -- $b
  [ $# -eq 4 ] && { adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; }
  return 1
}
vista() { adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1; adb shell cat /sdcard/m.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | tr '\n' ' '; }
# Le righe con quel testo, scritte dopo l'istante $2 (millisecondi): la fase «prima» lascia i suoi SMS nel database.
sms_db() { adb shell "content query --uri content://sms --projection address:type:thread_id --where \"body='$1' AND date>${2:-0}\"" 2>/dev/null | tr -d '\r'; }
adesso() { echo "$(adb shell date +%s | tr -d '\r')000"; }
thread_di() { adb shell "content query --uri content://sms/inbox --projection thread_id:address" 2>/dev/null | tr -d '\r' | grep "address=$1" | head -1 | sed 's/.*thread_id=\([0-9]*\).*/\1/'; }
scrivi_e_manda() { # testo
  tocca 'text="SMS a' || tocca 'text="MMS a'; sleep 1
  adb shell input text "$1"; sleep 1
  tocca 'content-desc="Manda"'; sleep 5
}
prova_messaggi() { # fase: prima | dopo
  local fase=$1 r
  esito_m() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell cmd role add-role-holder --user 0 android.app.role.SMS $MSG >/dev/null 2>&1; sleep 2
  echo "  app per gli SMS: $(adb shell cmd role get-role-holders --user 0 android.app.role.SMS 2>/dev/null | tr -d '\r')"
  adb emu sms send 5551234 "Ciao, ci vediamo stasera al solito posto" >/dev/null 2>&1; sleep 6
  t=$(thread_di 5551234); echo "  conversazione vera: ${t:-nessuna}"
  # 1) richiesta finta: conversazione vera, numero di un altro
  adb shell am start -W -n $MSG/eu.eurise.messages.MessagesActivity --el thread "${t:-1}" --es address 5559999 -f 0x10008000 >/dev/null 2>&1; sleep 5
  echo "  $fase, aperta da fuori: $(vista | cut -c1-200)"
  foto "$fase-messaggi-1-aperta-da-fuori"
  # «Rispondi «Va bene»» sotto l'appuntamento: manda senza scrivere (risposta in un tocco).
  t0=$(adesso)
  tocca 'text="Rispondi ' || scrivi_e_manda Va-bene; sleep 6
  foto "$fase-messaggi-2-risposta"
  r=$(sms_db 'Va bene' "$t0"; sms_db Va-bene "$t0"); echo "  $fase, risposta: ${r:-nessuna riga}"
  if echo "$r" | grep -q "address=5559999"; then esito_m ko "la risposta in una conversazione aperta da un'altra app va al numero della conversazione, non a quello passato"
  elif echo "$r" | grep -q "address=5551234"; then esito_m ok "la risposta in una conversazione aperta da un'altra app va al numero della conversazione, non a quello passato"
  else esito_m ko "la risposta nella conversazione aperta da fuori non risulta mandata"; fi
  # 3) invio programmato visibile e annullabile
  adb shell am start -W -n $MSG/eu.eurise.messages.MessagesActivity --el thread "${t:-1}" --es address 5551234 -f 0x10008000 >/dev/null 2>&1; sleep 4
  adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1
  echo "  $fase, campo: $(adb shell cat /sdcard/m.xml | tr '>' '\n' | grep -E 'SMS a|EditText' | grep -o '\(text\|class\|bounds\|focused\)="[^"]*"' | tr '\n' ' ')"
  tocca 'class="android.widget.EditText"' || tocca 'text="SMS a'; sleep 2
  echo "  $fase, tastiera: $(adb shell dumpsys input_method | grep -m2 -E 'mInputShown|mServedView' | tr -d '\r' | tr '\n' ' ' | cut -c1-200)"
  adb shell input text Prova-programmata; sleep 2
  echo "  $fase, scritto: $(vista | grep -o 'text="Prova-programmata"' | head -1)"
  foto "$fase-messaggi-3-scritto"
  tocca 'text="Programma l'; sleep 2; foto "$fase-messaggi-4-quando"; tocca 'text="Tra un'; sleep 3
  foto "$fase-messaggi-5-programmato"
  v=$(vista); echo "  $fase, dopo la programmazione: $(echo "$v" | cut -c1-240)"
  if echo "$v" | grep -q 'text="Parte '; then
    tocca 'text="Annulla"'; sleep 3
    vista | grep -q 'text="Parte ' && esito_m ko "l'invio programmato non si annulla" || esito_m ok "l'invio programmato si vede nella conversazione e si annulla"
  else esito_m ko "l'invio programmato non si vede nella conversazione"; fi
  # 4) da sola: senza app Eurise e senza Leggi
  adb uninstall eu.eurise.hub.debug >/dev/null 2>&1; adb uninstall eu.eurise.read.debug >/dev/null 2>&1
  adb emu sms send 5552222 "Ricordati di comprare il latte per la nonna" >/dev/null 2>&1; sleep 5
  adb emu sms send 5552222 "Hello this is the message you were waiting for and we are here" >/dev/null 2>&1; sleep 6
  t2=$(thread_di 5552222)
  adb shell am start -W -n $MSG/eu.eurise.messages.MessagesActivity --el thread "${t2:-1}" --es address 5552222 -f 0x10008000 >/dev/null 2>&1; sleep 5
  v=$(vista); echo "  $fase, da sola: $(echo "$v" | cut -c1-300)"; foto "$fase-messaggi-6-da-sola"
  echo "$v" | grep -q 'text="Da fare"' && esito_m ko "senza l'app Eurise Messaggi non propone «Da fare»" || esito_m ok "senza l'app Eurise Messaggi non propone «Da fare»"
  echo "$v" | grep -q 'text="Traduci dal' && esito_m ko "senza Leggi Messaggi non propone «Traduci»" || esito_m ok "senza Leggi Messaggi non propone «Traduci»"
  # 2) non app per gli SMS: l'SMS parte lo stesso
  adb shell cmd role remove-role-holder --user 0 android.app.role.SMS $MSG >/dev/null 2>&1; sleep 2
  echo "  app per gli SMS: $(adb shell cmd role get-role-holders --user 0 android.app.role.SMS 2>/dev/null | tr -d '\r')"
  adb shell am force-stop $MSG
  t0=$(adesso)
  adb shell am start -W -a android.intent.action.SENDTO -d "'sms:5551234?body=Prova-non-predefinita'" -p $MSG >/dev/null 2>&1; sleep 5
  echo "  $fase, non predefinita: $(vista | cut -c1-200)"
  tocca 'content-desc="Manda"'; sleep 6
  r=$(sms_db Prova-non-predefinita "$t0"); echo "  $fase, non predefinita: ${r:-nessuna riga}"
  echo "$r" | grep -q "address=5551234" && esito_m ok "anche quando non è l'app per gli SMS, «Manda» fa partire l'SMS" \
    || esito_m ko "anche quando non è l'app per gli SMS, «Manda» fa partire l'SMS"
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$MSG" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
}

# Email, revisione del 5 dicembre 2026: con Email già aperta un «mailto:» o un file condiviso devono aprire Scrivi; un
# file condiviso mentre scrivi deve comparire tra gli allegati (lo stesso passaggio degli allegati dell'inoltro).
MAIL=eu.eurise.mail.debug
prova_email() { # fase: prima | dopo
  local fase=$1 v
  esito_e() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell am force-stop $MAIL
  adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $MAIL/eu.eurise.mail.MailActivity >/dev/null 2>&1; sleep 6
  echo "  $fase, Email aperta: $(vista | cut -c1-160)"
  adb shell input keyevent KEYCODE_HOME; sleep 2
  adb shell am start -W -a android.intent.action.SENDTO -d "'mailto:prova@esempio.it?subject=Ciao-dalla-prova'" -p $MAIL >/dev/null 2>&1; sleep 5
  v=$(vista); echo "  $fase, mailto con Email aperta: $(echo "$v" | cut -c1-220)"; foto "$fase-email-1-mailto"
  echo "$v" | grep -q "Ciao-dalla-prova" && esito_e ok "con Email già aperta un indirizzo «mailto:» apre Scrivi compilato" \
    || esito_e ko "con Email già aperta un indirizzo «mailto:» apre Scrivi compilato"
  adb shell am start -W -a android.intent.action.SEND -t application/pdf \
    --eu android.intent.extra.STREAM "content://com.android.externalstorage.documents/document/primary%3APrimoAllegato.pdf" -p $MAIL >/dev/null 2>&1; sleep 5
  v=$(vista); echo "  $fase, file condiviso mentre scrivi: $(echo "$v" | cut -c1-260)"; foto "$fase-email-2-condiviso"
  echo "  $fase, allegati: $(echo "$v" | grep -o 'text="[^"]*✕"' | tr '\n' ' ')"
  echo "$v" | grep -q "PrimoAllegato.pdf" && esito_e ok "un file condiviso mentre scrivi arriva tra gli allegati di Scrivi" \
    || esito_e ko "un file condiviso mentre scrivi arriva tra gli allegati di Scrivi"
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$MAIL" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
  [ -f prima/$GAL.apk ] || [ -f dopo/$GAL.apk ] && prova_email_foto "$fase"
}

# Password, revisione del 5 dicembre 2026 (AutoSpill): un'app qualunque mostra in una sua WebView una pagina di accesso con
# l'indirizzo della banca. La compilazione automatica non deve consegnarle la password della banca con un tocco.
PASSW=eu.eurise.password.debug
limiti() { # parte dell'attributo → «x1 y1 x2 y2»
  adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1
  adb shell cat /sdcard/m.xml 2>/dev/null | tr '>' '\n' | grep -m1 -- "$1" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/'
}
prova_password() { # fase: prima | dopo
  local fase=$1 v b d
  esito_p() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb install -r amica.apk >/dev/null 2>&1
  adb shell pm clear $PASSW >/dev/null 2>&1
  adb shell am start -W -n $PASSW/eu.eurise.password.PasswordActivity >/dev/null 2>&1; sleep 6
  tocca 'text="Suggeriscine una"'; sleep 1
  tocca 'text="Crea la cassaforte"'; sleep 12
  echo "  $fase, cassaforte: $(vista | cut -c1-160)"
  adb logcat -c
  adb shell am start -W -n org.esempio.amica/org.esempio.curiosa.Prova --es salva 1 >/dev/null 2>&1
  for _ in $(seq 1 20); do adb logcat -d -s EURISE-PROVA:I | grep -q "salva=" && break; sleep 1; done
  echo "  $fase, $(adb logcat -d -s EURISE-PROVA:I | sed -n 's/.*EURISE-PROVA: //p' | grep -m1 '^salva=')"
  adb shell settings put secure autofill_service $PASSW/eu.eurise.password.autofill.EuriseAutofillService
  adb logcat -c
  adb shell am start -W -n org.esempio.curiosa/org.esempio.curiosa.Prova --es phishing 1 >/dev/null 2>&1; sleep 7
  foto "$fase-password-1-pagina-finta"
  b=$(limiti 'resource-id="u"'); [ -z "$b" ] && b=$(limiti 'Utente'); [ -z "$b" ] && b=$(limiti 'class="android.widget.EditText"')
  echo "  $fase, campo utente: ${b:-non trovato}"
  adb shell cmd autofill set log_level verbose >/dev/null 2>&1
  set -- $b
  if [ $# -eq 4 ]; then
    adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 4
    foto "$fase-password-2-proposte"
    d=$(adb shell wm density | tr -d '\r' | awk '{print $NF}' | tail -1)
    adb shell input tap $(( ($1 + $3) / 2 )) $(( $4 + 22 * ${d:-420} / 160 )); sleep 6
    foto "$fase-password-3-dopo-il-tocco"
  fi
  n=$(adb logcat -d 2>/dev/null | grep "FillUi" | grep -o "Number datasets: [0-9]*" | tail -1 | grep -o "[0-9]*$")
  echo "  $fase, proposte alla pagina finta: ${n:-nessuna}"
  adb shell cmd autofill set log_level off >/dev/null 2>&1
  v=$(adb logcat -d -s EURISE-PROVA:I | sed -n 's/.*EURISE-PROVA: //p' | grep '^phishing=' | tr '\n' ' ')
  echo "  $fase, pagina finta: $v"
  # Proposte: con la correzione solo «Apri Eurise Password» (1); prima anche l'accesso della banca pronto da toccare (2).
  if echo "$v" | grep -q "ESPOSTA"; then esito_p ko "un'app con una pagina finta della banca non riceve la password con un tocco"
  elif ! echo "$v" | grep -q "PRONTA"; then esito_p ko "la pagina finta della banca non si è aperta (prova non valida)"
  elif [ "${n:-0}" = 1 ]; then esito_p ok "a un'app con una pagina finta della banca Password propone solo di aprirsi, non l'accesso della banca"
  else esito_p ko "a un'app con una pagina finta della banca Password propone solo di aprirsi, non l'accesso della banca (proposte: ${n:-nessuna})"; fi
  adb shell settings delete secure autofill_service >/dev/null 2>&1
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$PASSW" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
}

# Galleria, revisione del 5 dicembre 2026: il visore «Apri con» non apre i file privati della Galleria (per esempio le
# copie in chiaro della cartella protetta) su richiesta di un'altra app.
GAL=eu.eurise.gallery.debug
prova_galleria() { # fase: prima | dopo
  local fase=$1 top
  esito_g() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell am force-stop $GAL
  adb shell am start -W -a android.intent.action.VIEW -t image/jpeg -d "content://$GAL.files/secure/privata.jpg" -n $GAL/eu.eurise.gallery.OpenActivity >/dev/null 2>&1; sleep 4
  top=$(adb shell dumpsys activity activities 2>/dev/null | grep -m1 topResumedActivity | tr -d '\r')
  echo "  $fase, file privato chiesto da fuori: $top"
  echo "$top" | grep -q "OpenActivity" && esito_g ko "la Galleria non apre i suoi file privati chiesti da un'altra app" \
    || esito_g ok "la Galleria non apre i suoi file privati chiesti da un'altra app"
  adb shell input keyevent KEYCODE_HOME
}

# Galleria, 6 dicembre 2026 (foglio nuovo del 16 dicembre: «Togli posizione e dati» acceso, poi «Condividi la copia»): deve togliere anche i dati che riconoscono il telefono o
# la persona (numero di serie, proprietario, identificativo unico), come la Fotocamera (CleanMedia). Prima toglieva solo
# GPS e XMP. La foto si fa qui con Pillow; la riceve la curiosa, che scrive nel log cosa contiene ancora.
FOTO=prova-pulizia.jpg
python3 -m pip install --quiet --user pillow >/dev/null 2>&1 || true
python3 - "$FOTO" <<'PY' || echo "     (foto di prova non creata)"
import sys
from PIL import Image
from PIL.TiffImagePlugin import IFDRational as R
im = Image.new("RGB", (640, 480), (200, 120, 40))
ex = Image.Exif()
ex[0x010F] = "Prova"; ex[0x0110] = "Telefono"
e = ex.get_ifd(0x8769)
e[0x9003] = "2026:12:06 10:00:00"; e[0xA430] = "Mario Rossi"; e[0xA431] = "SERIALE12345"; e[0xA420] = "0123456789abcdef0123456789abcdef"
g = ex.get_ifd(0x8825)
g[1] = "N"; g[2] = (R(45), R(35), R(0)); g[3] = "E"; g[4] = (R(9), R(16), R(0))
im.save(sys.argv[1], exif=ex.tobytes())
chk = Image.open(sys.argv[1]).getexif()
print("     foto di prova:", dict(chk.get_ifd(0x8769)), "gps:", dict(chk.get_ifd(0x8825)))
PY
# Cosa resta in una foto: «gps=… seriale=… proprietario=… unico=… data=…».
dati_foto() {
  python3 - "$1" <<'PY' 2>/dev/null || echo "illeggibile"
import sys
from PIL import Image
x = Image.open(sys.argv[1]).getexif(); e = x.get_ifd(0x8769); g = x.get_ifd(0x8825)
print("gps=%s seriale=%s proprietario=%s unico=%s data=%s" % (bool(g.get(2)), e.get(0xA431), e.get(0xA430), e.get(0xA420), e.get(0x9003)))
PY
}

# Email, 6 dicembre 2026 (decisione del proprietario): le foto allegate partono originali; in Scrivi un pulsante le
# sostituisce con copie senza posizione, seriale, proprietario e identificativo (CleanMedia), e toccato di nuovo rimette
# gli originali. Si controlla la copia che partirebbe (cache di Email, con root) e che l'originale resti com'era.
prova_email_foto() { # fase: prima | dopo
  local fase=$1 v id f d
  [ -f "$FOTO" ] || { nota "$fase: foto di prova mancante, prova delle foto in Email saltata"; return; }
  adb push "$FOTO" /sdcard/Pictures/prova-email.jpg >/dev/null 2>&1
  adb shell content call --method scan_volume --uri content://media --arg external_primary >/dev/null 2>&1
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/prova-email.jpg >/dev/null 2>&1; sleep 3
  id=$(adb shell content query --uri content://media/external/images/media --projection _id --where "\"_display_name='prova-email.jpg'\"" 2>/dev/null | grep -o '_id=[0-9]*' | tail -1 | cut -d= -f2)
  echo "  $fase, foto nel telefono: ${id:-non trovata}"
  # Come una vera «Condividi»: il permesso di lettura sulla foto. Dalla shell vale solo per l'indirizzo dei dati (le app lo
  # danno con ClipData), quindi lo stesso indirizzo va anche in -d; senza, Email non ne legge nemmeno il nome.
  # Dalla Galleria, come una persona: la foto aperta, Condividi › «Condividi così come sono» (16 dicembre 2026: prima
  # «Originali»), Email. (Dalla shell il permesso di lettura sulla foto non passa, ed Email non ne leggeva nemmeno il nome.)
  adb shell monkey -p $GAL -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 6
  tocca 'content-desc="prova-email.jpg' || { sleep 4; tocca 'content-desc="prova-email.jpg'; }; sleep 4
  tocca 'text="Condividi"' || tocca 'content-desc="Condividi"'; sleep 3
  tocca 'text="Condividi così come sono"' || tocca 'text="Originali"'; sleep 4
  local dim w h; dim=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1); w=${dim%x*}; h=${dim#*x}
  for _ in 1 2 3 4; do
    tocca 'text="Email"' && break
    adb shell input swipe $((w / 2)) $((h * 4 / 5)) $((w / 2)) $((h / 3)) 400; sleep 2
  done
  sleep 5
  v=$(vista); echo "  $fase, foto condivisa: $(echo "$v" | grep -o 'text="[^"]*\(✕\|foto\|Foto\)[^"]*"' | tr '\n' ' ')"
  foto "$fase-email-3-foto"
  if ! echo "$v" | grep -q 'text="Togli posizione e dati dalle foto (1)"'; then
    esito_e ko "Scrivi offre «Togli posizione e dati dalle foto» per una foto allegata"; return
  fi
  esito_e ok "Scrivi offre «Togli posizione e dati dalle foto» per una foto allegata"
  tocca 'text="Togli posizione e dati dalle foto'; sleep 5
  v=$(vista); foto "$fase-email-4-pulite"
  echo "$v" | grep -q 'Foto senza posizione' && esito_e ok "dopo il tocco le foto risultano pulite" || esito_e ko "dopo il tocco le foto risultano pulite"
  f=$(adb shell "find /data/data/$MAIL/cache/foto-pulite -name 'prova-email*'" 2>/dev/null | tr -d '\r' | tail -1)
  rm -f email-pulita.jpg email-originale.jpg
  [ -n "$f" ] && adb pull "$f" email-pulita.jpg >/dev/null 2>&1
  d=$(dati_foto email-pulita.jpg); echo "  $fase, copia che parte ($f): $d"
  case "$d" in
    "gps=False seriale=None proprietario=None unico=None data=2026"*) esito_e ok "la foto pulita di Email non porta posizione, seriale, proprietario né identificativo, e tiene la data" ;;
    *) esito_e ko "la foto pulita di Email non porta posizione, seriale, proprietario né identificativo, e tiene la data" ;;
  esac
  adb pull /sdcard/Pictures/prova-email.jpg email-originale.jpg >/dev/null 2>&1
  d=$(dati_foto email-originale.jpg); echo "  $fase, originale: $d"
  echo "$d" | grep -q "gps=True seriale=SERIALE12345" && esito_e ok "l'originale nel telefono resta intatto" || esito_e ko "l'originale nel telefono resta intatto"
  tocca 'text="✓ Foto senza posizione'; sleep 3
  vista | grep -q 'text="Togli posizione e dati dalle foto (1)"' && esito_e ok "toccato di nuovo, il pulsante rimette l'originale" \
    || esito_e ko "toccato di nuovo, il pulsante rimette l'originale"
}

CELLA=""
prova_galleria_pulita() { # fase: prima | dopo
  local fase=$1 riga
  [ -f "$FOTO" ] || { nota "$fase: foto di prova mancante, prova della pulizia saltata"; return; }
  esito_p() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb push "$FOTO" /sdcard/DCIM/Camera/$FOTO >/dev/null 2>&1
  adb shell content call --method scan_volume --uri content://media --arg external_primary >/dev/null 2>&1
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/DCIM/Camera/$FOTO >/dev/null 2>&1
  sleep 3
  adb shell am force-stop $GAL
  adb shell monkey -p $GAL -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 6
  echo "  $fase, Galleria: $(vista | cut -c1-300)"
  # La miniatura ha il nome del file (dal 6 dicembre): se ne tiene la posizione. Le Gallerie vecchie non l'hanno: la
  # prova «prima» si fa alla fine, con la Galleria di brand reinstallata, toccando la casella nello stesso posto.
  local c; c=$(limiti "content-desc=\"$FOTO")
  if [ -n "$c" ]; then CELLA=$c; fi
  if [ -z "$CELLA" ]; then nota "$fase: miniatura senza nome, la prova si rifà alla fine con la posizione imparata"; adb shell input keyevent KEYCODE_HOME; return; fi
  set -- $CELLA; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
  sleep 4
  echo "  $fase, foto aperta: $(vista | cut -c1-250)"
  tocca 'text="Condividi"' || tocca 'content-desc="Condividi"'; sleep 3
  echo "  $fase, dopo Condividi: $(vista | cut -c1-250)"
  # Foglio del 16 dicembre: di base parte com'è, quindi si accende «Togli posizione e dati» e si manda la copia.
  if tocca 'text="Togli posizione e dati"'; then sleep 1; tocca 'text="Condividi la copia"'; else tocca 'text="Senza la posizione"'; fi; sleep 5
  echo "  $fase, scelta dell'app: $(vista | cut -c1-250)"
  adb logcat -c
  # «Curiosa» può stare più in basso nella scelta dell'app (Android 14): si scorre finché si vede.
  local dim w h; dim=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1); w=${dim%x*}; h=${dim#*x}
  for _ in 1 2 3 4; do
    tocca 'text="Curiosa"' && break
    adb shell input swipe $((w / 2)) $((h * 4 / 5)) $((w / 2)) $((h / 3)) 400; sleep 2
  done
  for _ in $(seq 1 15); do adb logcat -d -s EURISE-PROVA:I | grep -q "foto=" && break; sleep 1; done
  riga=$(adb logcat -d -s EURISE-PROVA:I | sed -n 's/.*EURISE-PROVA: //p' | grep -m1 "foto=")
  foto "galleria-pulita-$fase"
  echo "  $fase, ricevuto dalla curiosa: ${riga:-niente} (schermo: $(vista | cut -c1-200))"
  case "$riga" in
    *"foto=RICEVUTA gps=false seriale=null proprietario=null unico=null data=2026"*) esito_p ok "la foto condivisa senza posizione non porta seriale, proprietario né identificativo, e tiene la data" ;;
    *"foto=RICEVUTA"*) esito_p ko "la foto condivisa senza posizione non porta seriale, proprietario né identificativo, e tiene la data" ;;
    *) esito_p ko "la foto condivisa senza posizione arriva all'altra app (non arrivata: vedi le schermate)" ;;
  esac
  adb shell input keyevent KEYCODE_HOME
}

# Alfred, 6 dicembre 2026 (decisione del proprietario): ACTION_ASSIST lo può lanciare qualunque app e lo fa partire in
# ascolto. Aperto da un'app qualunque (la curiosa) deve dirlo e volere il tocco per ogni azione (il «sì» a voce lo
# potrebbe dire l'app); aperto dal sistema (qui la shell, come il tasto home tenuto premuto) resta com'era.
HUB=eu.eurise.hub.debug
prova_alfred() { # fase: prima | dopo
  local fase=$1 v
  esito_a() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb install -r curiosa.apk >/dev/null 2>&1
  adb shell am force-stop $HUB
  adb logcat -c
  adb shell am start -W -n org.esempio.curiosa/org.esempio.curiosa.Prova --es assistente 1 >/dev/null 2>&1; sleep 6
  v=$(vista); foto "$fase-alfred-1-da-curiosa"
  echo "  $fase, Alfred aperto dalla curiosa: $(adb logcat -d -s EURISE-PROVA:I EURISE-ALFRED:I | sed -n 's/.*\(EURISE-[A-Z]*\): /\1 /p' | tr '\n' ' ') $(echo "$v" | cut -c1-260)"
  echo "$v" | grep -q "Mi ha aperto Curiosa" && esito_a ok "Alfred aperto da un'app qualunque lo dice e vuole il tocco per agire" \
    || esito_a ko "Alfred aperto da un'app qualunque lo dice e vuole il tocco per agire"
  adb shell input keyevent KEYCODE_BACK; sleep 1; adb shell am force-stop $HUB
  adb logcat -c
  adb shell am start -W -a android.intent.action.ASSIST -p $HUB >/dev/null 2>&1; sleep 6
  v=$(vista); foto "$fase-alfred-2-dal-sistema"
  echo "  $fase, Alfred aperto dal sistema: $(adb logcat -d -s EURISE-ALFRED:I | sed -n 's/.*EURISE-ALFRED: //p' | tr '\n' ' ') $(echo "$v" | cut -c1-200)"
  if echo "$v" | grep -q "Mi ha aperto"; then esito_a ko "Alfred aperto dal sistema (tasto home) non chiede il tocco in più"
  elif adb shell dumpsys activity activities 2>/dev/null | grep -m1 topResumedActivity | grep -q AlfredActivity; then esito_a ok "Alfred aperto dal sistema (tasto home) non chiede il tocco in più"
  else esito_a ko "Alfred aperto dal sistema non si è aperto (vedi le schermate)"; fi
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$HUB" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_BACK; adb shell input keyevent KEYCODE_HOME
}

# Alfred nel centro privacy, 8 dicembre 2026 (voce di docs/MANCANTI.md, ALFRED.md punto 5): ciò che Alfred ricorda deve
# comparire tra «Dove stanno i tuoi dati», ogni voce si vede e si dimentica, e la memoria si spegne da lì. Si piantano
# due voci nelle impostazioni di Alfred (com'è dopo «ricorda che…» e una chiamata a «Marco»).
memoria_alfred() { adb shell "$RUN_AS $HUB cat shared_prefs/eurise_alfred_memory.xml 2>/dev/null" | tr -d '\r'; }
cerca_scorrendo() { # testo: scorre il centro privacy finché lo trova (max 8 volte)
  local i v w h
  read -r w h <<< "$(adb shell wm size | tr -d '\r' | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1)"
  for i in 1 2 3 4 5 6 7 8; do
    v=$(vista); echo "$v" | grep -q -- "$1" && return 0
    adb shell input swipe $(( w / 2 )) $(( h * 3 / 4 )) $(( w / 2 )) $(( h * 3 / 10 )) 500; sleep 1
  done
  return 1
}
prova_alfred_privacy() { # fase: prima | dopo
  local fase=$1 v m
  esito_r() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell am force-stop $HUB
  cat > memoria.xml <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="enabled" value="true" />
    <string name="facts">[{&quot;id&quot;:&quot;prova001&quot;,&quot;kind&quot;:&quot;Person&quot;,&quot;key&quot;:&quot;marco&quot;,&quot;value&quot;:&quot;Marco Ferri&quot;,&quot;since&quot;:&quot;2026-12-01&quot;,&quot;count&quot;:2},{&quot;id&quot;:&quot;prova002&quot;,&quot;kind&quot;:&quot;Said&quot;,&quot;key&quot;:&quot;il codice del cancello e 4711&quot;,&quot;value&quot;:&quot;Il codice del cancello è 4711&quot;,&quot;since&quot;:&quot;2026-12-02&quot;,&quot;count&quot;:1}]</string>
</map>
XML
  adb shell "$RUN_AS $HUB sh -c 'mkdir -p shared_prefs && cat > shared_prefs/eurise_alfred_memory.xml'" < memoria.xml
  adb shell am start -W -n $HUB/eu.eurise.hub.MainActivity --es eu.eurise.extra.SECTION privacy -f 0x34000000 >/dev/null 2>&1; sleep 6
  vista | grep -qi "benvenuto" && { adb shell input keyevent KEYCODE_BACK; sleep 2; adb shell am start -W -n $HUB/eu.eurise.hub.MainActivity --es eu.eurise.extra.SECTION privacy -f 0x34000000 >/dev/null 2>&1; sleep 5; }
  if ! cerca_scorrendo "Ciò che Alfred ricorda"; then
    foto "$fase-alfred-privacy-1"
    echo "  $fase, centro privacy: $(vista | cut -c1-300)"
    esito_r ko "il centro privacy mostra ciò che Alfred ricorda"
    adb shell input keyevent KEYCODE_HOME; return
  fi
  v=$(vista)
  # 19 dicembre 2026: la riga «Dati personali» sopra sposta l'elenco; se il numero non si vede ancora, un po' più giù.
  echo "$v" | grep -q "2 voci" || { read -r w h <<< "$(adb shell wm size | tr -d '\r' | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1)"; adb shell input swipe $(( w / 2 )) $(( h * 3 / 5 )) $(( w / 2 )) $(( h * 2 / 5 )) 400; sleep 1; v=$(vista); }
  foto "$fase-alfred-privacy-1"
  echo "$v" | grep -q "2 voci" && esito_r ok "il centro privacy mostra ciò che Alfred ricorda (2 voci)" \
    || esito_r ko "il centro privacy mostra ciò che Alfred ricorda, ma non il numero giusto di voci: $(echo "$v" | grep -o 'Solo telefono e backup[^"]*')"
  tocca 'text="Ciò che Alfred ricorda'; sleep 2
  cerca_scorrendo "Marco Ferri" >/dev/null; v=$(vista); foto "$fase-alfred-privacy-2-voci"
  echo "$v" | grep -q "Marco Ferri" && echo "$v" | grep -q "codice del cancello" && esito_r ok "si vedono le voci per intero" || esito_r ko "le voci non si vedono"
  # La × della prima voce (la più recente: il codice del cancello).
  tocca 'content-desc="Dimentica questa voce"'; sleep 2
  m=$(memoria_alfred)
  echo "$m" | grep -q "cancello" && esito_r ko "la × dimentica la voce" || esito_r ok "la × dimentica la voce (resta: $(echo "$m" | grep -o 'Marco Ferri' | head -1))"
  # L'interruttore spegne la memoria senza conferme; la voce rimasta resta visibile e si può dimenticare.
  cerca_scorrendo "Ciò che Alfred ricorda" >/dev/null
  adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1
  b=$(adb shell cat /sdcard/m.xml | tr '>' '\n' | grep -A30 'text="Ciò che Alfred ricorda' | grep -m1 'class="android.widget.Switch"\|checkable="true"' | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
  set -- $b; [ $# -eq 4 ] && adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 2
  m=$(memoria_alfred); v=$(vista); foto "$fase-alfred-privacy-3-spenta"
  echo "$m" | grep -q 'name="enabled" value="false"' && echo "$v" | grep -q "Spenta" && esito_r ok "la memoria di Alfred si spegne dal centro privacy" \
    || esito_r ko "la memoria di Alfred non si spegne dal centro privacy"
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$HUB" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
}

# Postazione, 8 dicembre 2026 (richiesta del proprietario): sotto le schede una maniglia ne cambia l'altezza; nello spazio
# libero, sopra lo sfondo, le icone della Home; un'icona tenuta premuta e trascinata sopra un'altra fa una cartella.
# Due app della suite si mettono nella griglia della Home scrivendo le impostazioni della Postazione.
PZ=eu.eurise.postazione.debug
lancio() { # pacchetto → «pacchetto/classe» dell'icona nel cassetto
  local r; r=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$1" | tr -d '\r' | tail -1)
  case "$r" in */.*) echo "${r%%/*}/${r%%/*}${r#*/}";; *) echo "$r";; esac
}
etichetta() { # apk → etichetta dell'app
  local aapt; aapt=$(ls "$ANDROID_HOME"/build-tools/*/aapt 2>/dev/null | tail -1)
  [ -n "$aapt" ] && "$aapt" dump badging "$1" 2>/dev/null | sed -n "s/^application-label:'\(.*\)'$/\1/p" | head -1
}
centro() { # testo esatto → «x y» del centro della sua casella
  adb shell uiautomator dump /sdcard/c.xml >/dev/null 2>&1
  adb shell cat /sdcard/c.xml 2>/dev/null | tr '>' '\n' | grep -m1 -- "$1" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/' |
    awk 'NF==4 { printf "%d %d", ($1+$3)/2, ($2+$4)/2 }'
}
prova_postazione_home() { # fase: prima | dopo
  local fase=$1 v a b na nb pa pb m
  esito_z() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  a=$(lancio eu.eurise.password.debug); b=$(lancio eu.eurise.messages.debug); cu=$(lancio org.esempio.curiosa)
  na=$(etichetta dopo/eu.eurise.password.debug.apk); nb=$(etichetta dopo/eu.eurise.messages.debug.apk)
  echo "  $fase, icone per la Home: $a «$na», $b «$nb»"
  # Con la Postazione come schermata Home, Android la riapre appena la si ferma e poi lei riscrive le sue impostazioni
  # sopra le nostre: per scriverle si passa un momento a un'altra schermata Home.
  altra=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' |
    grep '/' | grep -v -e "$PZ" -e eu.eurise.hub -e FallbackHome | head -1)
  echo "  $fase, altra schermata Home per un momento: ${altra:-nessuna}"
  [ -n "$altra" ] && adb shell cmd package set-home-activity "$altra" >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 3; adb shell am force-stop $PZ; sleep 2
  adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' > pz.xml
  grep -q '</map>' pz.xml || printf "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>\n" > pz.xml
  python3 - "$a" "$b" "$cu" <<'PY'
import re, sys
s = open('pz.xml').read()
s = re.sub(r'\s*<string name="pagina\.app\.home">.*?</string>', '', s, flags=re.S)
s = re.sub(r'\s*<float name="foglio\.alto\.[^"]*" value="[^"]*" />', '', s)
righe = [x for x in sys.argv[1:4] if x]
# Di base la Home non mostra i nomi (8 dicembre 2026): la prova le trova per nome, quindi li accende nella sua griglia.
s = re.sub(r'\s*<string name="pagina\.griglia\.home">.*?</string>', '', s, flags=re.S)
s = s.replace('</map>', '    <string name="pagina.griglia.home">5\t2\t48\t1</string>\n</map>')
s = s.replace('</map>', '    <string name="pagina.app.home">%s</string>\n</map>' % '\n'.join(righe))
open('pz.xml', 'w').write(s)
PY
  adb shell "$RUN_AS $PZ sh -c 'cat > shared_prefs/postazione.xml'" < pz.xml
  adb shell cmd package set-home-activity $PZ/eu.eurise.postazione.PostazioneActivity >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 7
  echo "  $fase, griglia scritta: $(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | tr '\n' ' ' | grep -o '<string name="pagina.app.home">[^<]*')"
  v=$(vista); foto "$fase-postazione-1-schede"
  if ! echo "$v" | grep -q 'content-desc="Altezza delle schede"'; then
    esito_z ko "sotto le schede c'è la maniglia per cambiarne l'altezza"
    echo "  $fase, Postazione: $(echo "$v" | cut -c1-240)"; adb shell input keyevent KEYCODE_HOME; return
  fi
  esito_z ok "sotto le schede c'è la maniglia per cambiarne l'altezza"
  echo "  $fase, schermo $(adb shell wm size | tr -d '\r' | tail -1), maniglia $(centro 'content-desc="Altezza delle schede"'), riga AI $(centro 'text=" Alfred \| Euria')"
  tocca 'content-desc="Altezza delle schede"'; sleep 3
  pzp() { adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | tr '\n' ' '; }
  echo "  $fase, dopo il tocco: $(pzp | grep -o '<float name="foglio[^>]*>')"
  if ! pzp | grep -q 'name="foglio.alto'; then
    # Il tocco non è arrivato: si prova trascinando la maniglia verso l'alto.
    set -- $(centro 'content-desc="Altezza delle schede"')
    [ $# -eq 2 ] && adb shell input swipe $1 $2 $1 $(( $2 - 160 )) 800; sleep 3
    echo "  $fase, dopo il trascinamento: $(pzp | grep -o '<float name="foglio[^>]*>')"
  fi
  v=$(vista); foto "$fase-postazione-2-icone"
  echo "  $fase, Home dopo la maniglia: $(echo "$v" | cut -c1-1800)"
  echo "  $fase, griglia salvata: $(pzp | grep -o '<string name="pagina.app.home">[^<]*')"
  echo "$v" | grep -q "text=\"$na\"" && echo "$v" | grep -q "text=\"$nb\"" && esito_z ok "toccata la maniglia, le icone della Home compaiono sopra lo sfondo" \
    || esito_z ko "toccata la maniglia, le icone della Home non compaiono ($(echo "$v" | cut -c1-200))"
  pa=$(centro "text=\"$na\""); pb=$(centro "text=\"$nb\"")
  echo "  $fase, centri: $na=$pa $nb=$pb"
  if [ -n "$pa" ] && [ -n "$pb" ]; then
    set -- $pa $pb
    adb shell input motionevent DOWN $1 $2; sleep 1.2
    for f in 1 2 3 4 5 6 7 8; do adb shell input motionevent MOVE $(( $1 + ($3 - $1) * f / 8 )) $(( $2 + ($4 - $2) * f / 8 )); done
    sleep 0.6; foto "$fase-postazione-3-trascina"
    adb shell input motionevent UP $3 $4; sleep 3
    m=$(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | tr '\n' ' ' | grep -o '<string name="pagina.app.home">[^<]*' | head -1)
    v=$(vista); foto "$fase-postazione-4-cartella"
    echo "  $fase, griglia della Home: $m"
    echo "$m" | grep -q "dir:" && echo "$m" | grep -q "$a" && echo "$m" | grep -q "$b" \
      && esito_z ok "un'icona trascinata sopra un'altra fa una cartella con le due" || esito_z ko "un'icona trascinata sopra un'altra non fa la cartella"
  else esito_z ko "le icone della Home non si trovano sullo schermo"; fi
  prova_pallino_impostazioni
  adb logcat -d -b crash 2>/dev/null | grep -A8 "$PZ" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
}

# Dopo la prova sul telefono del giro 1339 (8 dicembre 2026): il pallino delle notifiche era rosso e con il numero
# tagliato (carattere grande di Android); le impostazioni (accento, icone) non si trovavano. Si accende l'accesso alle
# notifiche, la curiosa (nella griglia della Home) manda 12 notifiche, carattere 1,3: si guarda il pallino (foto
# ritagliata, colore e misura del numero); poi pressione lunga sullo spazio vuoto a destra della sua icona.
prova_pallino_impostazioni() {
  local v pc x y w r
  adb shell pm grant org.esempio.curiosa android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
  adb shell cmd notification allow_listener $PZ/eu.eurise.postazione.data.AscoltoService >/dev/null 2>&1
  adb shell settings put system font_scale 1.3
  adb logcat -c
  # -S: la curiosa può essere ancora aperta da una prova di prima (il comando arriverebbe a onNewIntent).
  adb shell am start -S -W -n org.esempio.curiosa/.Prova --ei notifiche 12 2>&1 | tr -d '\r' | grep -E "Status|Error" | sed 's/^/  curiosa avviata: /'
  sleep 3
  echo "  $fase, curiosa: $(adb logcat -d -s EURISE-PROVA:I | grep -o 'notifiche=.*' | tail -1) · permesso $(adb shell dumpsys package org.esempio.curiosa | grep -m1 -o 'POST_NOTIFICATIONS: granted=[a-z]*') · in lista $(adb shell cmd notification list 2>/dev/null | grep -c org.esempio.curiosa)"
  adb logcat -d -b crash 2>/dev/null | grep -A6 curiosa | head -8 | sed 's/^/  crash curiosa: /'
  adb shell input keyevent KEYCODE_HOME; sleep 8
  v=$(vista); foto "$fase-postazione-5-pallino"
  pc=$(centro 'text="Curiosa"')
  echo "  $fase, notifiche della curiosa: $(adb shell cmd notification list 2>/dev/null | grep -c org.esempio.curiosa), ascolto della Postazione: $(adb shell cmd notification list_listeners 2>/dev/null | tr -d '\r' | grep -c postazione 2>/dev/null; adb shell dumpsys notification 2>/dev/null | grep -m1 -o 'eu.eurise.postazione.debug/eu.eurise.postazione.data.AscoltoService[^ ]*'), Curiosa a $pc"
  r=$(adb shell cat /sdcard/c.xml 2>/dev/null | tr '>' '\n' | grep -E 'content-desc="[0-9]+ notific|text="1[0-9]"' | sed 's/.*\(text\|content-desc\)="\([^"]*\)".*bounds="\([^"]*\)".*/\2 \3/' | head -4 | tr '\n' ';')
  echo "  $fase, pallino: $r"
  if [ -n "$pc" ] && command -v python3 >/dev/null; then
    set -- $pc
    # Ritaglio intorno all'icona della curiosa e colore medio dei punti saturi nell'angolo in alto a destra.
    python3 - "foto/$fase-postazione-5-pallino.png" "$1" "$2" "$fase" <<'PY' || true
import sys, zlib, struct
f, cx, cy, fase = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
d = open(f, 'rb').read(); i = 8; w = h = 0; idat = b''
while i < len(d):
    n, t = struct.unpack('>I4s', d[i:i+8]); c = d[i+8:i+8+n]; i += 12 + n
    if t == b'IHDR': w, h, bd, ct = struct.unpack('>IIBB', c[:10])
    elif t == b'IDAT': idat += c
raw = zlib.decompress(idat); bpp = 4 if ct == 6 else 3; st = w * bpp; rows = []; prev = bytearray(st); p = 0
for _ in range(h):
    ft = raw[p]; line = bytearray(raw[p+1:p+1+st]); p += 1 + st
    for k in range(st):
        a = line[k-bpp] if k >= bpp else 0; b = prev[k]; cc = prev[k-bpp] if k >= bpp else 0
        if ft == 1: line[k] = (line[k] + a) & 255
        elif ft == 2: line[k] = (line[k] + b) & 255
        elif ft == 3: line[k] = (line[k] + (a + b) // 2) & 255
        elif ft == 4:
            pa, pb, pc = abs(b - cc), abs(a - cc), abs(a + b - 2 * cc)
            line[k] = (line[k] + (a if pa <= pb and pa <= pc else b if pb <= pc else cc)) & 255
    rows.append(line); prev = line
# L'icona sta sopra il nome: il pallino in alto a destra dell'icona.
x0, x1, y0, y1 = cx, min(w, cx + 110), max(0, cy - 190), cy - 40
rossi = accento = 0
for y in range(y0, y1):
    for x in range(x0, x1):
        r_, g_, b_ = rows[y][x*bpp:x*bpp+3]
        if r_ > 180 and g_ < 90 and b_ < 90: rossi += 1
        if b_ > 150 and r_ < 120: accento += 1
print('  %s, angolo dell\'icona: punti rossi %d, punti azzurri (accento Ceruleo) %d' % (fase, rossi, accento))
# Il ritaglio dell'icona con il pallino, in PNG base64 nel registro (gli artefatti non si leggono da ogni posto).
def png(x0, y0, x1, y1):
    raw = b''.join(b'\x00' + bytes(rows[y][x0*bpp:x1*bpp]) for y in range(y0, y1))
    def ch(t, c): return struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c) & 0xffffffff)
    return b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', x1 - x0, y1 - y0, 8, ct, 0, 0, 0)) + ch(b'IDAT', zlib.compress(raw, 9)) + ch(b'IEND', b'')
import base64
X0, X1, Y0, Y1 = max(0, cx - 70), min(w, cx + 70), max(0, cy - 90), min(h, cy + 20)
print('  %s, RITAGLIO %s' % (fase, base64.b64encode(png(X0, Y0, X1, Y1)).decode()))
PY
  fi
  echo "$v" | grep -qE 'content-desc="[0-9]+ notific' && esito_z ok "sull'icona della curiosa c'è il pallino con il numero delle notifiche" \
    || esito_z ko "sull'icona della curiosa manca il pallino delle notifiche"
  adb shell settings put system font_scale 1.0; sleep 2
  # Pressione lunga sullo spazio vuoto a destra delle icone (quarta colonna della prima riga).
  w=$(adb shell wm size | tr -d '\r' | tail -1 | sed 's/.*: //; s/x.*//')
  pc=$(centro 'text="Curiosa"'); set -- $pc
  if [ $# -eq 2 ]; then
    # Sulla riga del nome della curiosa (non sulla maniglia, poco sopra), nella quarta colonna, vuota.
    x=$(( w - w / 10 )); y=$2
    adb shell input swipe $x $y $x $y 1200; sleep 2
    v=$(vista); foto "$fase-postazione-6-impostazioni"
    echo "  $fase, dopo la pressione lunga in $x,$y: $(echo "$v" | cut -c1-400)"
    echo "$v" | grep -q 'text="Accento"' && esito_z ok "tenendo premuto uno spazio vuoto della Home si aprono le impostazioni (accento, icone)" \
      || esito_z ko "tenendo premuto uno spazio vuoto della Home le impostazioni non si aprono"
    # La finestra scorre: sullo schermo piccolo dell'emulatore la voce sta più in basso.
    hh=$(adb shell wm size | tr -d '\r' | tail -1 | sed 's/.*x//')
    for _ in 1 2 3 4; do echo "$v" | grep -q 'Icone della Home' && break; adb shell input swipe $(( w / 2 )) $(( hh * 6 / 10 )) $(( w / 2 )) $(( hh / 4 )) 400; sleep 1; v=$(vista); done
    foto "$fase-postazione-7-impostazioni-icone"
    echo "$v" | grep -q 'Icone della Home' && esito_z ok "nelle impostazioni c'è «Icone della Home»" || esito_z ko "nelle impostazioni manca «Icone della Home»"
    adb shell input keyevent KEYCODE_BACK; sleep 1
  else esito_z ko "l'icona della curiosa non si trova sulla Home"; fi
  prova_tema_icone
  # Togliere un'icona trascinandola su «Togli dalla Home», che compare in cima alla griglia mentre si trascina
  # (8 dicembre 2026: prima solo dal menu della pressione lunga senza muoversi).
  pc=$(centro 'text="Curiosa"'); set -- $pc
  mg=$(centro 'content-desc="Altezza delle schede"')
  dpi=$(adb shell wm density | grep -oE "[0-9]+" | tail -1)
  if [ $# -eq 2 ] && [ -n "$mg" ]; then
    ty=$(( $(echo "$mg" | cut -d' ' -f2) + 34 * dpi / 160 )); tx=$(( w / 2 ))
    sy=$(( $2 - 30 * dpi / 160 ))
    adb shell input motionevent DOWN $1 $sy; sleep 1.2
    for f in 1 2 3 4 5 6 7 8; do adb shell input motionevent MOVE $(( $1 + (tx - $1) * f / 8 )) $(( sy + (ty - sy) * f / 8 )); done
    sleep 0.6; v=$(vista); foto "$fase-postazione-8-togli"
    echo "  $fase, mentre si trascina: $(echo "$v" | grep -o 'Togli dalla Home' | head -1)"
    adb shell input motionevent UP $tx $ty; sleep 2
    m=$(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | tr '\n' ' ' | grep -o '<string name="pagina.app.home">[^<]*' | head -1)
    echo "  $fase, griglia dopo «Togli»: $m"
    echo "$m" | grep -q "org.esempio.curiosa" && esito_z ko "un'icona trascinata su «Togli dalla Home» non sparisce" \
      || esito_z ok "un'icona trascinata su «Togli dalla Home» sparisce dalla Home"
  else esito_z ko "per «Togli» non si trovano l'icona della curiosa o la maniglia"; fi
  adb shell am start -S -W -n org.esempio.curiosa/.Prova --ei notifiche 0 >/dev/null 2>&1
  adb shell cmd notification disallow_listener $PZ/eu.eurise.postazione.data.AscoltoService >/dev/null 2>&1
}

# Tema delle icone della Postazione (richiesta del proprietario, 9 dicembre 2026). Un pacchetto di icone di prova
# («Icone di prova», org.esempio.icone, solo risorse, chiave sua) dà alla curiosa un disegno rosso, a Password un'immagine
# verde da 4000 × 4000 (pesante: non deve far cadere la Postazione) e a Messaggi un disegno che non esiste (resta la sua
# icona); in più voci rotte nell'appfilter. Nelle impostazioni si sceglie il pacchetto toccandolo, poi «Originali delle
# app», poi si torna alle bolle. Si guardano le icone sopra i nomi (ritaglio nel registro) e il registro dei crash.
pacchetto_icone() { # → icone.apk nella cartella corrente
  local bt jar d
  bt="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"
  jar="$(ls -d "$ANDROID_HOME"/platforms/android-* | sort -V | tail -1)/android.jar"
  d=$(mktemp -d)
  mkdir -p "$d/res/drawable" "$d/res/drawable-nodpi" "$d/res/xml"
  cat > "$d/AndroidManifest.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.esempio.icone">
    <application android:label="Icone di prova" android:hasCode="false">
        <activity android:name=".Tema" android:exported="true">
            <intent-filter>
                <action android:name="org.adw.launcher.THEMES" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </activity>
    </application>
</manifest>
XML
  printf '<?xml version="1.0" encoding="utf-8"?>\n<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#FFFF0000" /></shape>\n' > "$d/res/drawable/rosso.xml"
  python3 - "$d/res/drawable-nodpi/grande.png" <<'PY'
import struct, sys, zlib
w = h = 4000
row = b'\x00' + bytes([0, 200, 40]) * w
def ch(t, c): return struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c) & 0xffffffff)
z = zlib.compressobj(9); data = b''.join(z.compress(row) for _ in range(h)) + z.flush()
open(sys.argv[1], 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0)) + ch(b'IDAT', data) + ch(b'IEND', b''))
PY
  {
    echo '<?xml version="1.0" encoding="utf-8"?>'
    echo '<resources>'
    echo "  <item component=\"ComponentInfo{$cu}\" drawable=\"rosso\" />"
    echo "  <item component=\"ComponentInfo{$a}\" drawable=\"grande\" />"
    echo "  <item component=\"ComponentInfo{$b}\" drawable=\"non_esiste\" />"
    echo '  <item component="ComponentInfo{rotto}" drawable="rosso" />'
    echo '  <item component=":LAUNCHER_ACTION_APP_DIALER" drawable="rosso" />'
    echo '  <item drawable="rosso" />'
    echo '</resources>'
  } > "$d/res/xml/appfilter.xml"
  # --no-crunch: l'immagine grande resta com'è (la si vuole pesante).
  "$bt/aapt2" compile --no-crunch --dir "$d/res" -o "$d/res.zip" &&
    "$bt/aapt2" link -o "$d/grezza.apk" --manifest "$d/AndroidManifest.xml" -I "$jar" --min-sdk-version 26 --target-sdk-version 34 "$d/res.zip" &&
    "$bt/zipalign" -f 4 "$d/grezza.apk" icone.apk &&
    { [ -f icone.p12 ] || keytool -genkeypair -keystore icone.p12 -storetype PKCS12 -storepass iconeprova -keypass iconeprova -alias icone \
        -keyalg EC -groupname secp256r1 -validity 365 -dname "CN=Icone" 2>/dev/null; } &&
    "$bt/apksigner" sign --ks icone.p12 --ks-pass pass:iconeprova --ks-key-alias icone icone.apk
}
icone_home() { # passo → ritagli delle icone (curiosa, la cartella con Password e Messaggi, o le due app se sono fuori)
  local n p
  foto "$fase-postazione-tema-$1"
  for n in Curiosa Cartella "$na" "$nb"; do
    p=$(centro "text=\"$n\"")
    [ -n "$p" ] && python3 .github/scripts/ritaglio_icona.py "foto/$fase-postazione-tema-$1.png" $p "$fase $1 $n" 2>&1 | sed 's/^/  /'
  done
}
apri_impostazioni_tema() { # [voce da portare sullo schermo] → 0 se la voce («Tema delle icone» di base) è sullo schermo
  local w hh pc v voce=${1:-Tema delle icone}
  w=$(adb shell wm size | tr -d '\r' | tail -1 | sed 's/.*: //; s/x.*//'); hh=$(adb shell wm size | tr -d '\r' | tail -1 | sed 's/.*x//')
  pc=$(centro 'text="Curiosa"'); set -- $pc
  [ $# -eq 2 ] || return 1
  adb shell input swipe $(( w - w / 10 )) $2 $(( w - w / 10 )) $2 1200; sleep 2
  for _ in 1 2 3 4 5 6 7; do v=$(vista); echo "$v" | grep -q "text=\"$voce\"" && break; adb shell input swipe $(( w / 2 )) $(( hh * 6 / 10 )) $(( w / 2 )) $(( hh * 45 / 100 )) 400; sleep 1; done
  echo "$v" | grep -q "text=\"$voce\""
}
scegli_tema() { # voce dell'elenco dei temi: aperte le impostazioni, la si porta sullo schermo, la si tocca e si chiude
  if apri_impostazioni_tema "$1"; then tocca "text=\"$1\""; sleep 2; adb shell input keyevent KEYCODE_BACK; sleep 4; return 0; fi
  nota "$fase: la voce «$1» non si trova nelle impostazioni"; adb shell input keyevent KEYCODE_BACK; sleep 2; return 1
}
prova_tema_icone() {
  local v pid1 pid2 r
  adb shell am start -S -W -n org.esempio.curiosa/.Prova --ei notifiche 0 >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 3
  if pacchetto_icone > icone.log 2>&1; then adb install -r icone.apk 2>&1 | tail -1 | sed 's/^/  pacchetto di icone di prova: /'
  else echo "  pacchetto di icone di prova non costruito:"; tail -15 icone.log | sed 's/^/    /'; fi
  echo "  pacchetto visto dal sistema: $(adb shell cmd package query-activities --brief -a org.adw.launcher.THEMES | tr -d '\r' | grep -c org.esempio.icone)"
  adb logcat -c; adb logcat -b crash -c 2>/dev/null
  adb shell input keyevent KEYCODE_HOME; sleep 4
  pid1=$(adb shell pidof $PZ | tr -d '\r')
  icone_home 1-bolle
  if ! apri_impostazioni_tema; then
    esito_z ko "nelle impostazioni c'è «Tema delle icone» ($(vista | cut -c1-300))"
    adb shell input keyevent KEYCODE_BACK; adb uninstall org.esempio.icone >/dev/null 2>&1; return
  fi
  esito_z ok "nelle impostazioni c'è «Tema delle icone»"
  adb shell input keyevent KEYCODE_BACK; sleep 2
  if apri_impostazioni_tema "Icone di prova"; then
    v=$(vista); foto "$fase-postazione-tema-0-scelte"
    echo "  $fase, scelte: $(echo "$v" | grep -o 'text="\(Bolle[^"]*\|Originali delle app\|Icone di prova\)"' | tr '\n' ' ')"
    esito_z ok "il pacchetto di icone installato è tra le scelte"
    tocca 'text="Icone di prova"'; sleep 2
  else esito_z ko "il pacchetto di icone installato è tra le scelte"; fi
  adb shell input keyevent KEYCODE_BACK; sleep 5
  v=$(vista)
  echo "  $fase, tema salvato: $(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | grep -o '<string name="tema.icone">[^<]*')"
  r=$(icone_home 2-pacchetto); echo "$r"
  echo "$r" | grep -q "2-pacchetto Curiosa: rossi [0-9]\{3,\}" && esito_z ok "con il pacchetto di icone la curiosa ha il disegno del pacchetto (rosso)" \
    || esito_z ko "con il pacchetto di icone la curiosa ha il disegno del pacchetto (rosso)"
  echo "$r" | grep -q "2-pacchetto $na: rossi [0-9]* verdi [0-9]\{3,\}" && esito_z ok "l'immagine da 4000 × 4000 del pacchetto arriva ridotta sull'icona di $na" \
    || nota "$fase: l'immagine grande del pacchetto non si vede su $na (va bene anche così, purché non cada nulla)"
  pid2=$(adb shell pidof $PZ | tr -d '\r')
  if [ -n "$pid2" ] && [ "$pid1" = "$pid2" ] && ! adb logcat -d -b crash 2>/dev/null | grep -q "$PZ"; then
    esito_z ok "con il pacchetto (immagine enorme, disegno che manca, voci rotte) la Postazione non cade"
  else
    esito_z ko "con il pacchetto la Postazione è caduta (processo $pid1 → ${pid2:-nessuno})"
    adb logcat -d -b crash 2>/dev/null | grep -A8 "$PZ" | head -12 | sed 's/^/  crash: /'
  fi
  # Originali delle app: niente bolla e niente rosso.
  if scegli_tema "Originali delle app"; then
    echo "  $fase, tema salvato: $(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | grep -o '<string name="tema.icone">[^<]*')"
    r=$(icone_home 3-originali); echo "$r"
    echo "$r" | grep -q "3-originali Curiosa: rossi [0-9]\{3,\}" && esito_z ko "con «Originali delle app» la curiosa ha ancora il disegno del pacchetto" \
      || esito_z ok "con «Originali delle app» la curiosa torna alla sua icona"
    scegli_tema "Bolle (chiare di giorno, scure di notte)"
  fi
  # Pacchetto tolto dal telefono mentre è scelto: la Postazione torna alle bolle senza cadere.
  scegli_tema "Icone di prova"
  echo "  $fase, tema prima di togliere il pacchetto: $(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | grep -o '<string name="tema.icone">[^<]*')"
  adb uninstall org.esempio.icone >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 2; adb shell am start -W -n org.esempio.curiosa/.Prova >/dev/null 2>&1; sleep 2
  adb shell input keyevent KEYCODE_HOME; sleep 5
  echo "  $fase, tema dopo aver tolto il pacchetto: $(adb shell "$RUN_AS $PZ cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | grep -o '<string name="tema.icone">[^<]*')"
  r=$(icone_home 4-tolto); echo "$r"
  [ -n "$(adb shell pidof $PZ | tr -d '\r')" ] && ! echo "$r" | grep -q "4-tolto Curiosa: rossi [0-9]\{3,\}" \
    && esito_z ok "tolto il pacchetto, la Postazione resta su e le icone tornano" || esito_z ko "tolto il pacchetto, la Postazione non torna alle icone"
}

# Foto «Private», 6 dicembre 2026 (voce di docs/MANCANTI.md): la Fotocamera cifra la foto per la cartella protetta della
# Galleria e gliela consegna; non passa da MediaStore, la Fotocamera non la tiene, la Galleria la mette nella cartella
# quando la apri. Si crea la cartella dalla Galleria, si sceglie «Private» nella Fotocamera, si scatta col volume.
CAM=eu.eurise.camera.debug
FRASE=provaprova123
conta() { adb shell "ls $1 2>/dev/null" | tr -d '\r' | grep -c "$2"; }
chiudi_tastiera() { adb shell dumpsys input_method 2>/dev/null | grep -q "mInputShown=true" && adb shell input keyevent KEYCODE_BACK; sleep 1; }
campo() { # il campo di testo numero $1 (1, 2…) sullo schermo
  adb shell uiautomator dump /sdcard/m.xml >/dev/null 2>&1
  local b; b=$(adb shell cat /sdcard/m.xml 2>/dev/null | tr '>' '\n' | grep 'class="android.widget.EditText"' | sed -n "${1}p" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
  set -- $b; [ $# -eq 4 ] && { adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; }; return 1
}
prova_privata() { # fase: prima | dopo
  local fase=$1 v t0 imgs enc meta b
  esito_v() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell am force-stop $CAM
  adb shell am start -W -n $CAM/eu.eurise.camera.CameraActivity >/dev/null 2>&1; sleep 8
  b=$(limiti 'text="Rullino"')
  set -- $b
  if [ $# -eq 4 ]; then adb shell input swipe $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )) $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )) 1200; sleep 3; fi
  v=$(vista); foto "$fase-privata-1-destinazioni"
  echo "  $fase, destinazioni della Fotocamera: $(echo "$v" | cut -c1-260)"
  if ! echo "$v" | grep -q 'text="Private"'; then
    esito_v ko "la Fotocamera offre la destinazione «Private»"
    adb shell input keyevent KEYCODE_BACK; adb shell input keyevent KEYCODE_HOME; return
  fi
  echo "$v" | grep -q "Prima crea la cartella protetta" && esito_v ok "senza cartella protetta «Private» lo dice" || esito_v ko "senza cartella protetta «Private» lo dice"
  adb shell input keyevent KEYCODE_BACK; sleep 1
  # La cartella protetta nella Galleria (la stessa strada di chi la usa).
  adb shell am force-stop $GAL
  adb shell monkey -p $GAL -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 6
  tocca 'text="Album"' || tocca 'content-desc="Album"'; sleep 3
  tocca 'text="Cartella protetta"'; sleep 3
  campo 1; sleep 1; adb shell input text $FRASE; sleep 1
  campo 2; sleep 1; adb shell input text $FRASE; sleep 1
  chiudi_tastiera
  tocca 'text="Crea la cartella"'; sleep 20
  tocca "text=\"L'ho scritto\""; sleep 3
  echo "  $fase, Galleria: $(vista | cut -c1-200)"
  adb shell "ls /data/data/$GAL/files/secure/" 2>/dev/null | tr -d '\r' | tr '\n' ' ' | sed 's/^/  cartella: /'; echo
  [ "$(conta /data/data/$GAL/files/secure/ arrivi.pub)" = 1 ] && esito_v ok "la cartella protetta ha la chiave per le foto «Private»" \
    || esito_v ko "la cartella protetta ha la chiave per le foto «Private»"
  adb shell input keyevent KEYCODE_HOME; sleep 2
  # «Private» nella Fotocamera e uno scatto col volume.
  adb shell am force-stop $CAM
  adb shell am start -W -n $CAM/eu.eurise.camera.CameraActivity >/dev/null 2>&1; sleep 8
  # Il foglio delle destinazioni si apre con un'animazione: si tocca «Private» a foglio fermo e si controlla che il foglio
  # si sia chiuso con la pillola su «Private» (prima la prova toccava durante l'animazione e scattava nel Rullino).
  local scelta=no
  for _ in 1 2 3; do
    b=$(limiti 'text="Rullino"'); set -- $b
    [ $# -eq 4 ] && adb shell input swipe $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )) $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )) 1200
    sleep 4; foto "$fase-privata-2-pronta"
    echo "  $fase, destinazioni con la cartella: $(vista | grep -o 'text="[^"]*Galleria[^"]*"' | head -2 | tr '\n' ' ')"
    tocca 'text="Private"'; sleep 3
    v=$(vista)
    if echo "$v" | grep -q 'text="Private"' && ! echo "$v" | grep -q "Dove va la foto"; then scelta=si; break; fi
    echo "$v" | grep -q "Dove va la foto" && adb shell input keyevent KEYCODE_BACK; sleep 2
  done
  echo "  pillola: $scelta ($(vista | grep -o 'text="[^"]*"' | head -6 | tr '\n' ' '))"
  [ "$scelta" = si ] || { esito_v ko "nella Fotocamera si sceglie «Private»"; adb shell input keyevent KEYCODE_HOME; return; }
  t0=$(adb shell date +%s | tr -d '\r')
  adb logcat -c
  adb shell input keyevent KEYCODE_VOLUME_DOWN; sleep 25
  foto "$fase-privata-3-scatto"
  imgs=$(adb shell content query --uri content://media/external/images/media --projection _display_name --where "\"date_added>=$t0\"" 2>/dev/null | grep -c "IMG_")
  enc=$(conta /data/data/$GAL/files/secure-arrivi/ '\.enc$')
  meta=$(conta /data/data/$GAL/files/secure/ '\.meta$')
  echo "  $fase, dopo lo scatto: foto nuove in MediaStore $imgs, consegne in arrivo $enc, foto nella cartella $meta"
  adb logcat -d -s EURISE-FOTOCAMERA:I 2>/dev/null | sed -n 's/.*EURISE-FOTOCAMERA: /  fotocamera: /p' | tail -5
  adb shell content query --uri content://media/external/images/media --projection _display_name:relative_path:owner_package_name --where "\"date_added>=$t0\"" 2>/dev/null | tr -d '\r' | sed 's/^/  mediastore: /' | head -5
  echo "  $fase, cache della Fotocamera: $(adb shell "ls -R /data/data/$CAM/cache /data/data/$CAM/files" 2>/dev/null | tr -d '\r' | grep -E '\.jpg|private-in-coda/.' | tr '\n' ' ')"
  adb logcat -d 2>/dev/null | grep -E "Foto privata|CameraModel|ImageCapture.*rror" | tail -5 | sed 's/^/  log: /'
  if [ $((enc + meta)) -lt 1 ]; then
    if adb logcat -d 2>/dev/null | grep -q "Foto privata non consegnata"; then esito_v ko "la foto «Privata» arriva alla Galleria"
    else nota "$fase: la fotocamera simulata non ha consegnato lo scatto in 25 s: prova dello scatto da rivedere sul telefono"; fi
  else
    esito_v ok "la foto «Privata» arriva alla Galleria"
  fi
  [ "${imgs:-0}" = 0 ] && esito_v ok "la foto «Privata» non entra in MediaStore (Rullino)" || esito_v ko "la foto «Privata» non entra in MediaStore (Rullino)"
  [ -z "$(adb shell "ls /data/data/$CAM/cache/privata/ /data/data/$CAM/files/private-in-coda/" 2>/dev/null | tr -d '\r' | grep -v '^$\|:$')" ] \
    && esito_v ok "la Fotocamera non tiene copie della foto «Privata»" || esito_v ko "la Fotocamera non tiene copie della foto «Privata»"
  if [ "$enc" -ge 1 ]; then
    f=$(adb shell "ls /data/data/$GAL/files/secure-arrivi/" | tr -d '\r' | grep '\.enc$' | head -1)
    adb pull "/data/data/$GAL/files/secure-arrivi/$f" arrivo.enc >/dev/null 2>&1
    python3 - <<'PY' && esito_v ok "la consegna è cifrata (nessun JPEG in chiaro)" || esito_v ko "la consegna è cifrata (nessun JPEG in chiaro)"
import sys
b = open("arrivo.enc", "rb").read()
print("     consegna:", len(b), "byte, inizio", b[:5])
sys.exit(0 if b[:5] == b"EUPV1" and b"\xff\xd8\xff" not in b[5:200] and b"Exif" not in b else 1)
PY
    # La Galleria la mette nella cartella quando la apri.
    adb shell monkey -p $GAL -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
    vista | grep -q "Frase segreta o codice" || { tocca 'text="Album"'; sleep 2; tocca 'text="Cartella protetta"'; sleep 3; }
    campo 1; sleep 1; adb shell input text $FRASE; sleep 1; chiudi_tastiera
    tocca 'text="Apri"'; sleep 15
    enc=$(conta /data/data/$GAL/files/secure-arrivi/ '\.enc$'); meta=$(conta /data/data/$GAL/files/secure/ '\.meta$')
    echo "  $fase, aperta la cartella: consegne in arrivo $enc, foto nella cartella $meta"
    [ "$enc" = 0 ] && [ "$meta" -ge 1 ] && esito_v ok "aprendo la cartella protetta la foto «Privata» entra" || esito_v ko "aprendo la cartella protetta la foto «Privata» entra"
    foto "$fase-privata-4-nella-cartella"
  fi
  adb logcat -d -b crash 2>/dev/null | grep -A8 -E "$CAM|$GAL" | head -12 | sed 's/^/  crash: /'
  adb shell input keyevent KEYCODE_HOME
}

echo "=== Prima: le app dell'ultimo giro di brand (senza correzioni) ==="
if ls prima/*.apk >/dev/null 2>&1; then
  installa prima
  adb install -r curiosa.apk >/dev/null
  r=$(bussa org.esempio.curiosa); echo "$r" | sed 's/^/  curiosa: /'
  for porta in segreti accessi tastiera aspetto ponte; do
    s=$(stato "$porta" "$r")
    [ "$s" = "APERTA" ] && nota "prima: $porta era APERTA a un'app qualunque" || nota "prima: $porta $s"
  done
  [ -f prima/$HUB.apk ] && prova_alfred prima
  [ -f prima/$HUB.apk ] && prova_alfred_privacy prima
  [ -f prima/$MSG.apk ] && prova_messaggi prima
  [ -f prima/$MAIL.apk ] && prova_email prima
  [ -f prima/$PASSW.apk ] && prova_password prima
  [ -f prima/$GAL.apk ] && prova_galleria prima
  [ -f prima/$GAL.apk ] && prova_galleria_pulita prima
  [ -f prima/$CAM.apk ] && [ -f prima/$GAL.apk ] && prova_privata prima
  togli
else
  nota "nessun APK «prima» scaricato"
fi

echo "=== Dopo: le app compilate dal ramo ==="
installa dopo
for p in eu.eurise.hub.debug eu.eurise.password.debug eu.eurise.messages.debug eu.eurise.keyboard.debug eu.eurise.postazione.debug eu.eurise.phone.debug; do
  g=$(adb shell dumpsys package "$p" | grep -m1 "eu.eurise.permission.SUITE_DEBUG: granted=" | sed 's/.*granted=//; s/[ ,].*//')
  [ "$g" = "true" ] && ok "$p ha il permesso della suite" || ko "$p senza il permesso della suite ('$g')"
done
adb install -r curiosa.apk >/dev/null
r=$(bussa org.esempio.curiosa); echo "$r" | sed 's/^/  curiosa: /'
attesa "$r" segreti CHIUSA "la curiosa non legge i segreti affidati all'app Eurise"
attesa "$r" affida CHIUSA "la curiosa non affida né rilegge segreti"
attesa "$r" accessi CHIUSA "la curiosa non arriva alle password dei siti"
attesa "$r" sms CHIUSA "la curiosa non legge gli SMS"
# Il Telefono deve esserci: «Unknown authority» vorrebbe dire una prova vuota.
echo "$r" | grep -q "richiamare=CHIUSA.*Unknown authority" && ko "il Telefono non è installato: la porta callBack non è provata"
attesa "$r" richiamare CHIUSA "la curiosa non legge le chiamate da richiamare del Telefono"
attesa "$r" nonrichiamare CHIUSA "la curiosa non toglie chiamate da «Da richiamare»"
attesa "$r" lette CHIUSA "la curiosa non segna come letti gli SMS"
echo "$r" | grep -q "cestino=CHIUSA.*Unknown authority" && ko "Email non è installata: la porta trash non è provata"
attesa "$r" cestino CHIUSA "la curiosa non sposta email nel Cestino"
echo "$r" | grep -q "leggi=CHIUSA non trovato" && ko "Leggi non è installata: il servizio di lettura e traduzione non è provato"
attesa "$r" leggi CHIUSA "la curiosa non si collega al servizio di Leggi (lettura e traduzione delle inquadrature)"
attesa "$r" tastiera CHIUSA "la curiosa non comanda il ripristino della Tastiera"
attesa "$r" aspetto CHIUSA "la curiosa non legge le impostazioni della suite"
attesa "$r" accento CHIUSA "la curiosa non cambia l'accento della suite"
attesa "$r" datipersonali CHIUSA "la curiosa non legge i dati personali da coprire (nomi, codici, regole)"
attesa "$r" giornata CHIUSA "la curiosa non legge impegni e cose da fare (Postazione)"
attesa "$r" rimanda CHIUSA "la curiosa non sposta le cose da fare (Chiudi la giornata)"
attesa "$r" orari CHIUSA "la curiosa non dà orari alle cose da fare (Mettile lì)"
attesa "$r" cerca CHIUSA "la curiosa non cerca tra impegni, note e documenti (lente della Postazione)"
attesa "$r" fatta CHIUSA "la curiosa non chiude né elimina cose da fare"
attesa "$r" elimina CHIUSA "la curiosa non elimina impegni"
attesa "$r" oroscopo CHIUSA "la curiosa non fa leggere l'oroscopo all'app Eurise"
attesa "$r" aggiungi CHIUSA "la curiosa non aggiunge cose da fare (Ti hanno cercato → Da fare)"
attesa "$r" bolla CHIUSA "la curiosa non legge note fissate, documenti e salute (bolle della Postazione)"
attesa "$r" nota CHIUSA "la curiosa non scrive note (Promemoria)"
attesa "$r" testo CHIUSA "la curiosa non fa andare l'app Eurise in rete per i testi delle canzoni"
attesa "$r" bilancio CHIUSA "la curiosa non legge né scrive il bilancio di famiglia della Chat"
attesa "$r" fonti CHIUSA "la curiosa non propone movimenti al Bilancio dell'app Eurise"
attesa "$r" trovata CHIUSA "la curiosa non fa aprire documenti o impegni all'app Eurise"
attesa "$r" interruttori CHIUSA "la curiosa non legge né spegne gli interruttori della Postazione"
attesa "$r" codici CHIUSA "la curiosa non legge i codici 2FA"
attesa "$r" ponte CHIUSA "la curiosa non collega un suo computer al Ponte"
attesa "$r" backup CHIUSA "la curiosa non legge il backup di Password"
echo "$r" | grep -q "privata=CHIUSA.*\(Unknown\|not found\|No content provider\)" && ko "la porta delle foto «Private» non c'è: non è provata"
attesa "$r" privata CHIUSA "la curiosa non chiede la chiave delle foto «Private» alla Galleria"
attesa "$r" privatascrivi CHIUSA "la curiosa non scrive nella porta delle foto «Private»"
# Webapp vere (1 dicembre 2026; 8 dicembre: senza conferma, come la Scrivania): la Postazione come schermata Home, la
# curiosa chiede una webapp come Vivaldi e torna subito davanti, come fa Chromium dopo «Aggiungi a schermata Home».
# La Postazione deve accettarla subito (una conferma finirebbe dietro e si chiuderebbe da sola: la prova del proprietario,
# «le webapp non compaiono»), metterla tra tutte le app e sulla Home.
prova_webapp() { # fase
  local fase=$1 w
  esito_w() { if [ "$fase" = dopo ]; then if [ "$1" = ok ]; then ok "$2"; else ko "$2"; fi; else nota "prima: $2 → $1"; fi; }
  adb shell cmd package set-home-activity eu.eurise.postazione.debug/eu.eurise.postazione.PostazioneActivity >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 3
  adb shell cmd shortcut reset-throttling >/dev/null 2>&1
  adb shell pm clear org.esempio.curiosa >/dev/null 2>&1
  adb logcat -c
  adb shell am start -S -W -n org.esempio.curiosa/org.esempio.curiosa.Prova --es webapp torna >/dev/null 2>&1
  sleep 8
  w=$(adb logcat -d -s EURISE-PROVA:I | sed -n 's/.*EURISE-PROVA: //p' | grep -E "^webapp=|^davanti" | tr '\n' ' ')
  echo "  $fase, curiosa: $w"
  foto "$fase-webapp-1"
  if adb shell dumpsys shortcut 2>/dev/null | grep -A40 "Package: org.esempio.curiosa" | grep -A12 "webapp-prova" | grep -qiE "flags=.*(Pin|PIN)|pinned"; then
    esito_w ok "una webapp chiesta da un browser che torna davanti viene fissata alla Postazione"
  else
    adb shell dumpsys shortcut 2>/dev/null | grep -A40 "Package: org.esempio.curiosa" | grep -B1 -A8 "webapp-prova" | head -10 | sed 's/^/  scorciatoia: /'
    esito_w ko "una webapp chiesta da un browser che torna davanti viene fissata alla Postazione"
  fi
  adb shell input keyevent KEYCODE_HOME; sleep 5
  m=$(adb shell "$RUN_AS eu.eurise.postazione.debug cat shared_prefs/postazione.xml" 2>/dev/null | tr -d '\r' | tr '\n' ' ' | grep -o '<string name="pagina.app.home">[^<]*' | head -1)
  echo "  $fase, griglia della Home: $m"
  echo "$m" | grep -q "pin:org.esempio.curiosa" && esito_w ok "la webapp accettata va sulla Home" || esito_w ko "la webapp accettata va sulla Home"
}
prova_webapp dopo
adb logcat -d 2>/dev/null | grep -iE "ShortcutService|PinItem|CONFIRM_PIN|WebappActivity|postazione" | tail -15 | sed 's/^/  log: /'

# Icona Scanner dell'app Eurise (2 dicembre 2026: il proprietario finisce nell'Agenda). Senza permesso deve chiedere la
# fotocamera; con il permesso deve restare sullo Scanner.
schermo() { adb shell uiautomator dump /sdcard/s.xml >/dev/null 2>&1; adb shell cat /sdcard/s.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | head -${1:-12} | tr '\n' ' '; }
adb shell pm revoke eu.eurise.hub.debug android.permission.CAMERA >/dev/null 2>&1
adb shell am force-stop eu.eurise.hub.debug
# Il benvenuto della privacy (una volta sola) si chiude prima: copre la schermata.
adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.MainActivity >/dev/null 2>&1; sleep 6
schermo 3 | grep -qi "benvenuto" && { adb shell input keyevent KEYCODE_BACK; sleep 2; }
adb shell am force-stop eu.eurise.hub.debug
adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.ScannerApp >/dev/null 2>&1; sleep 6
sc=$(schermo); echo "  scanner senza permesso: $sc"
echo "$sc" | grep -q "Serve la fotocamera" && ok "l'icona Scanner senza permesso chiede la fotocamera" || ko "l'icona Scanner senza permesso non chiede la fotocamera"
adb shell pm grant eu.eurise.hub.debug android.permission.CAMERA >/dev/null 2>&1
adb shell am force-stop eu.eurise.hub.debug
adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.ScannerApp >/dev/null 2>&1; sleep 8
sc=$(schermo 20); echo "  scanner con permesso: $sc"
adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "topResumedActivity" | sed 's/^/  davanti: /'
echo "$sc" | grep -q 'content-desc="Chiudi"' && ok "l'icona Scanner apre lo Scanner" || ko "l'icona Scanner non apre lo Scanner"
# Con l'app già aperta su un'altra sezione.
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.AgendaApp >/dev/null 2>&1; sleep 5
adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.ScannerApp >/dev/null 2>&1; sleep 6
sc=$(schermo 20); echo "  scanner dall'Agenda: $sc"
echo "$sc" | grep -q 'content-desc="Chiudi"' && ok "l'icona Scanner apre lo Scanner anche con l'app già aperta" || ko "con l'app già aperta l'icona Scanner non apre lo Scanner"
# Come dal telefono: icona Scanner da una schermata Home (MAIN/LAUNCHER, nuova attività), «Chiudi» (resta l'Agenda),
# Home, di nuovo l'icona Scanner: deve riaprire lo Scanner, non riportare davanti l'Agenda.
icona() { adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n "eu.eurise.hub.debug/eu.eurise.hub.$1" >/dev/null 2>&1; }
adb shell am force-stop eu.eurise.hub.debug
adb shell input keyevent KEYCODE_HOME; sleep 2
icona ScannerApp; sleep 6
adb shell uiautomator dump /sdcard/s.xml >/dev/null 2>&1
b=$(adb shell cat /sdcard/s.xml | tr '>' '\n' | grep -m1 'content-desc="Chiudi"' | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
set -- $b; [ $# -eq 4 ] && adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 3
echo "  dopo Chiudi: $(schermo 6)"
adb shell input keyevent KEYCODE_HOME; sleep 2
icona ScannerApp; sleep 6
sc=$(schermo 12); echo "  di nuovo l'icona Scanner: $sc"
echo "$sc" | grep -q 'content-desc="Chiudi"' && ok "l'icona Scanner riapre lo Scanner dopo averlo chiuso" || ko "dopo aver chiuso lo Scanner, l'icona Scanner riporta davanti un'altra sezione"
adb logcat -d -b crash 2>/dev/null | grep -A6 "eu.eurise.hub" | head -10 | sed 's/^/  crash: /'
adb shell input keyevent KEYCODE_HOME

# Tutte le icone delle sezioni (5 dicembre 2026: «spesso apro un'app Eurise e si apre l'Agenda»). Per le sezioni con la
# barra in basso si legge la scheda selezionata; per Drive e Backup il testo sullo schermo. Cinque situazioni: app chiusa,
# app aperta su un'altra sezione, dopo «indietro», dopo che Android ha chiuso l'app in background, dalla Postazione.
sezione() { adb shell am start -W -n eu.eurise.hub.debug/eu.eurise.hub.MainActivity --es eu.eurise.extra.SECTION "$1" -f 0x34000000 >/dev/null 2>&1; }
# Un segno che c'è solo in quella schermata (le etichette della barra in basso ci sono sempre: non bastano).
segno() { case "$1" in
  Calendario) echo 'Periodo precedente';; Attività) echo 'Cerca nelle attività';; Note) echo 'Cerca nelle note';;
  Agenda) echo 'settimana [0-9]';; Drive) echo 'GB liberi';; Backup) echo 'Una copia cifrata della suite';;
  Calcolatrice) echo 'Professionale';; Meteo) echo 'Open-Meteo\|La tua zona\|Un attimo';; esac; }
controlla() { # $1 da dove, $2 sezione attesa, $3 situazione
  sleep 5
  local v; v=$(schermo 14)
  echo "  $1 ($3): $(echo "$v" | cut -c1-160)"
  echo "$v" | grep -q "$(segno "$2")" && ok "$1 apre $2 ($3)" || ko "$1 non apre $2 ($3)"
}
for coppia in CalendarApp:Calendario TasksApp:Attività NotesApp:Note AgendaApp:Agenda FileApp:Drive BackupApp:Backup CalculatorApp:Calcolatrice WeatherApp:Meteo; do
  a=${coppia%%:*}; e=${coppia#*:}
  adb shell am force-stop eu.eurise.hub.debug; adb shell input keyevent KEYCODE_HOME; sleep 1
  icona "$a"; controlla "icona $a" "$e" "app chiusa"
  adb shell input keyevent KEYCODE_HOME; sleep 1
  if [ "$a" = AgendaApp ]; then icona NotesApp; else icona AgendaApp; fi; sleep 4
  adb shell input keyevent KEYCODE_HOME; sleep 1
  icona "$a"; controlla "icona $a" "$e" "app aperta su un'altra sezione"
  adb shell input keyevent KEYCODE_BACK; sleep 2; adb shell input keyevent KEYCODE_HOME; sleep 1
  icona "$a"; controlla "icona $a" "$e" "dopo indietro"
  if [ "$a" = AgendaApp ]; then icona NotesApp; else icona CalendarApp; fi; sleep 4
  adb shell input keyevent KEYCODE_HOME; sleep 2
  adb shell am kill eu.eurise.hub.debug; sleep 2
  icona "$a"; controlla "icona $a" "$e" "dopo la chiusura in background"
done
# Il caso trovato il 5 dicembre: Calendario, poi Backup, Note e Attività; la richiesta «Calendario» riapriva Backup (la
# navigazione rimetteva davanti le schermate salvate sopra la sezione).
adb shell am force-stop eu.eurise.hub.debug; adb shell input keyevent KEYCODE_HOME; sleep 1
for passo in CalendarApp BackupApp NotesApp TasksApp; do icona $passo; sleep 4; adb shell input keyevent KEYCODE_HOME; sleep 1; done
icona CalendarApp; controlla "icona CalendarApp" Calendario "dopo Backup, Note e Attività"
adb shell input keyevent KEYCODE_HOME; sleep 1
for passo in FileApp NotesApp; do icona $passo; sleep 4; adb shell input keyevent KEYCODE_HOME; sleep 1; done
icona AgendaApp; controlla "icona AgendaApp" Agenda "dopo Drive e Note"
adb shell input keyevent KEYCODE_HOME; sleep 1
for coppia in notes:Note tasks:Attività calendar:Calendario today:Agenda; do
  sezione "${coppia%%:*}"; controlla "dalla Postazione: ${coppia%%:*}" "${coppia#*:}" "richiesta di sezione"
  adb shell input keyevent KEYCODE_HOME; sleep 1
done
adb logcat -d -b crash 2>/dev/null | grep -A6 "eu.eurise.hub" | head -10 | sed 's/^/  crash: /'
adb shell input keyevent KEYCODE_HOME

# Messaggi e i link sms: con il testo (1 dicembre 2026): indirizzi opachi che facevano chiudere l'app.
adb logcat -c
for u in "sms:123?body=ciao" "smsto:+39%20333,456?body=a%zz" "sms:?body=" "mmsto:"; do
  adb shell am start -W -a android.intent.action.VIEW -d "'$u'" -p eu.eurise.messages.debug >/dev/null 2>&1; sleep 2
  adb shell am start -W -a android.intent.action.SENDTO -d "'$u'" -p eu.eurise.messages.debug >/dev/null 2>&1; sleep 2
done
if adb logcat -d -b crash 2>/dev/null | grep -q "eu.eurise.messages"; then ko "un link sms: con il testo fa chiudere Messaggi"
else ok "i link sms: e smsto: con il testo non fanno chiudere Messaggi"; fi
adb shell input keyevent KEYCODE_HOME

# Webapp della Postazione: l'attività è aperta perché la chiama Android, ma una richiesta finta (senza la richiesta vera
# che crea solo Android) non deve aggiungere nulla né far cadere la Postazione.
adb logcat -c
adb shell am start -W -a android.content.pm.action.CONFIRM_PIN_SHORTCUT -n eu.eurise.postazione.debug/eu.eurise.postazione.WebappActivity >/dev/null 2>&1
sleep 2
if adb logcat -d -b crash 2>/dev/null | grep -q "eu.eurise.postazione"; then ko "una richiesta di webapp finta fa cadere la Postazione"
else ok "una richiesta di webapp finta non fa nulla nella Postazione"; fi

adb install -r amica.apk >/dev/null
# Un segreto nel vecchio file in chiaro (com'era fino al 21 novembre 2026): l'app Eurise deve sigillarlo e cancellare il file.
cat > vecchio.xml <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="prova-vecchio">EURISE-SEGRETO-VECCHIO</string>
</map>
XML
adb shell am force-stop eu.eurise.hub.debug
adb shell "$RUN_AS eu.eurise.hub.debug sh -c 'mkdir -p shared_prefs && cat > shared_prefs/eurise_secrets.xml'" < vecchio.xml
nota "vecchio file: $(adb shell $RUN_AS eu.eurise.hub.debug ls shared_prefs 2>&1 | tr -d '\r' | grep -c eurise_secrets) (1 = piantato)"
g=$(adb shell dumpsys package org.esempio.amica | grep -m1 "eu.eurise.permission.SUITE_DEBUG: granted=" | sed 's/.*granted=//; s/[ ,].*//')
echo "  amica: granted=$g"
r=$(bussa org.esempio.amica); echo "$r" | sed 's/^/  amica: /'
attesa "$r" segreti APERTA "l'amica (stessa chiave) usa ancora i segreti"
attesa "$r" giornata APERTA "l'amica (stessa chiave) legge la giornata, come la Postazione"
attesa "$r" bolla APERTA "l'amica (stessa chiave) legge le bolle della Scrivania, come la Postazione"
attesa "$r" cerca APERTA "l'amica (stessa chiave) cerca con la lente, come la Postazione"
attesa "$r" trovata APERTA "l'amica (stessa chiave) apre ciò che ha trovato, come la Postazione"
attesa "$r" leggi APERTA "l'amica (stessa chiave) si collega a Leggi per tradurre un'inquadratura, come la Fotocamera"
attesa "$r" accento APERTA "l'amica (stessa chiave) sceglie l'accento della suite, come la Postazione"
attesa "$r" testo APERTA "l'amica (stessa chiave) chiede il testo della canzone, come la Postazione"
attesa "$r" bilancio APERTA "l'amica (stessa chiave) legge il bilancio di famiglia della Chat, come le Note"
attesa "$r" fonti APERTA "l'amica (stessa chiave) chiede le fonti del Bilancio, come Eurise Email"
attesa "$r" interruttori CHIUSA "nemmeno l'amica (stessa chiave) legge gli interruttori della Postazione: solo l'app Eurise"
attesa "$r" affida UGUALE "l'amica affida un segreto all'app Eurise e lo rilegge uguale"
attesa "$r" migra UGUALE "un segreto del vecchio file in chiaro arriva ancora, sigillato nel Keystore"
chiaro=$(adb shell "$RUN_AS eu.eurise.hub.debug sh -c 'grep -rl EURISE-SEGRETO shared_prefs files databases 2>/dev/null'" | tr -d '\r')
[ -z "$chiaro" ] && ok "nessun segreto in chiaro nei file dell'app Eurise" || ko "segreti in chiaro nei file dell'app Eurise: $chiaro"
vecchio=$(adb shell $RUN_AS eu.eurise.hub.debug ls shared_prefs 2>&1 | tr -d '\r' | grep -c '^eurise_secrets.xml$')
[ "$vecchio" = "0" ] && ok "il vecchio file in chiaro dei segreti è cancellato" || ko "il vecchio file in chiaro dei segreti è ancora lì"
attesa "$r" accessi APERTA "l'amica (stessa chiave) arriva ancora a Password"
# Gli SMS dipendono anche dai permessi di Messaggi sull'emulatore: qui basta che non sia un rifiuto di sicurezza.
case "$(echo "$r" | grep -m1 '^sms=')" in
  *SecurityException*) ko "l'amica (stessa chiave) respinta da Messaggi";;
  *) ok "l'amica (stessa chiave) non è respinta da Messaggi ($(echo "$r" | grep -m1 '^sms='))";;
esac
# Il backup serve solo all'app Eurise (22 novembre 2026): nemmeno un'app con la nostra chiave lo legge o lo rimette.
attesa "$r" tastiera CHIUSA "nemmeno l'amica (stessa chiave) comanda il ripristino della Tastiera: solo l'app Eurise"
attesa "$r" backup CHIUSA "nemmeno l'amica (stessa chiave) legge il backup di Password: solo l'app Eurise"
attesa "$r" codici APERTA "l'amica (stessa chiave) legge ancora i codici 2FA"
attesa "$r" ponte CHIUSA "nemmeno l'amica collega un computer da fuori (solo il lettore QR dell'app Eurise)"
[ -f dopo/$HUB.apk ] && prova_alfred dopo
[ -f dopo/$HUB.apk ] && prova_alfred_privacy dopo
[ -f dopo/$MSG.apk ] && prova_messaggi dopo
[ -f dopo/$MAIL.apk ] && prova_email dopo
[ -f dopo/$PASSW.apk ] && prova_password dopo
[ -f dopo/$GAL.apk ] && prova_galleria dopo
[ -f dopo/$GAL.apk ] && prova_galleria_pulita dopo
[ -f dopo/$CAM.apk ] && [ -f dopo/$GAL.apk ] && prova_privata dopo
[ -f dopo/$PZ.apk ] && [ -f dopo/eu.eurise.password.debug.apk ] && [ -f dopo/eu.eurise.messages.debug.apk ] && prova_postazione_home dopo
# Il «prima» della Postazione: quella di brand (o del giro indicato con prima_id) al posto di quella del ramo (stesse
# impostazioni). La Postazione pubblicata in apk-prova non si installa qui: ha la chiave nuova e il permesso della suite
# è già dichiarato dalle app del giro con la chiave di prova (INSTALL_FAILED_DUPLICATE_PERMISSION).
if [ -f prima/$PZ.apk ] && [ -f dopo/eu.eurise.password.debug.apk ]; then
  adb install -r -d prima/$PZ.apk >/dev/null 2>&1 && prova_postazione_home prima
fi
# Il «prima» delle webapp: la Postazione di prima (installata qui sopra per la sua prova) con lo stesso browser finto.
[ -f prima/$PZ.apk ] && prova_webapp prima
# Il «prima» della pulizia: la Galleria di brand al posto di quella del ramo, la foto toccata dove stava nel «dopo».
if [ -f prima/$GAL.apk ] && [ -n "$CELLA" ]; then
  adb install -r -d prima/$GAL.apk >/dev/null 2>&1 && prova_galleria_pulita prima
fi
exit $esito
