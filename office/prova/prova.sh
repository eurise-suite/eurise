#!/usr/bin/env bash
# Prova di apertura di Eurise Office sull'emulatore (lavoro «Office: prova sull'emulatore»).
# Uso: office/prova/prova.sh <apk di Office> <cartella dei risultati>
#
# Per ogni campione (docx, xlsx, pptx, odt, ods, pdf) due vie, come sul telefono:
#   - content: il file in Download, aperto con VIEW e un Uri content:// (come «Apri con» da Eurise File o da un'altra app);
#   - file:    il file copiato nella memoria dell'app e aperto con file:// (prova il motore senza i permessi).
# Per ogni apertura: registro dell'app (logcat), schermata dopo l'attesa, esito in riassunto.md.
set -u
# Office di prova non è più «debuggable»: si entra nei suoi dati con adb root (docs/SICUREZZA.md).
source .github/scripts/emulatore-root.sh
APK=$1
OUT=$2
PKG=${PKG:-eu.eurise.office.debug}
# Strada A: il motore è l'APK compagno «Eurise Office Motore», con il suo processo.
MOTORE_PKG=${MOTORE_PKG:-eu.eurise.office.motore.debug}
# «Apri con» passa da DocumentActivity (LOActivity non è esportata: ci arriva solo Office).
LO=${LO:-eu.eurise.office.home.DocumentActivity}
WAIT=${WAIT:-40}
HERE=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$OUT"
sum="$OUT/riassunto.md"
echo "# Prova di apertura di Eurise Office" > "$sum"

adb wait-for-device
adb logcat -G 32M || true
adb shell getprop ro.product.cpu.abilist | tee -a "$sum"
adb install -r -g "$APK" 2>&1 | tail -2 | tee -a "$sum" || true
# SCHERMO=tablet: lo stesso emulatore con lo schermo di un tablet (tavola OffTablet, 1280×800 a 160 dpi).
if [ "${SCHERMO:-}" = tablet ]; then
	adb shell wm size 1280x800
	adb shell wm density 160
	sleep 3
	echo "schermo: tablet $(adb shell wm size | tail -1)" >> "$sum"
fi
# SCHERMO=grande: un telefono di oggi (1080×2400 a 420 dpi, come il Fairphone del proprietario), per vedere la testata vera.
if [ "${SCHERMO:-}" = grande ]; then
	adb shell wm size 1080x2400
	adb shell wm density 420
	sleep 3
	echo "schermo: telefono grande $(adb shell wm size | tail -1)" >> "$sum"
fi
adb shell pm list packages | grep -q "$PKG" || { echo "Installazione non riuscita" | tee -a "$sum"; exit 0; }
if [ -n "${MOTORE_APK:-}" ] && [ -f "$MOTORE_APK" ]; then
	echo "motore: $(du -m "$MOTORE_APK" | cut -f1) MB" >> "$sum"
	adb install -r -g "$MOTORE_APK" 2>&1 | tail -2 | tee -a "$sum" || true
fi

mime() {
	case "$1" in
	*.docx) echo application/vnd.openxmlformats-officedocument.wordprocessingml.document ;;
	*.xlsx) echo application/vnd.openxmlformats-officedocument.spreadsheetml.sheet ;;
	*.pptx) echo application/vnd.openxmlformats-officedocument.presentationml.presentation ;;
	*.odt) echo application/vnd.oasis.opendocument.text ;;
	*.ods) echo application/vnd.oasis.opendocument.spreadsheet ;;
	*.pdf) echo application/pdf ;;
	esac
}

# Primo avvio dalla schermata iniziale (estrae i file del motore).
adb logcat -c
adb shell am start -W -n "$PKG/${HOME_ACTIVITY:-eu.eurise.office.home.OfficeActivity}" | tee -a "$sum"
sleep 20
adb exec-out screencap -p > "$OUT/00-iniziale.png"
adb logcat -d > "$OUT/00-iniziale.log"
adb shell am force-stop "$PKG"
# COMPLETA=1: «Apri sempre nella modifica completa», così anche Word, Excel e OpenDocument passano dal motore.
if [ -n "${COMPLETA:-}" ]; then
	adb shell "$RUN_AS $PKG mkdir -p shared_prefs"
	echo '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="sempre_completa" value="true" /></map>' |
		adb shell "$RUN_AS $PKG sh -c 'cat > shared_prefs/office.xml'"
	echo "modifica completa per tutti i documenti" >> "$sum"
fi

for f in "$HERE"/campioni/*; do
	name=$(basename "$f")
	type=$(mime "$name")
	adb push "$f" "/sdcard/Download/$name" > /dev/null
	adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Download/$name" > /dev/null
	adb shell "cat > /data/local/tmp/$name" < "$f"
	adb shell "$RUN_AS $PKG mkdir -p files/prova && cat /data/local/tmp/$name | $RUN_AS $PKG sh -c 'cat > files/prova/$name'"
done
sleep 5

# Traduce le righe «EuriseDiag: pila #NN pc SCOSTAMENTO LIBRERIA» con le librerie non ripulite di $SIMBOLI.
simbolizza() {
	[ -n "${SIMBOLI:-}" ] && [ -d "$SIMBOLI" ] || return 0
	local sym
	sym=$(command -v llvm-symbolizer || ls "${ANDROID_NDK_HOME:-/nonexistent}"/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-symbolizer 2>/dev/null | head -1)
	[ -n "$sym" ] || { echo "(llvm-symbolizer non trovato)"; return 0; }
	echo "--- pila tradotta ---"
	# Le righe di debuggerd («#05 pc 0000000001234abc  /data/app/.../liblo-native-code.so (…)») e quelle di EuriseDiag.
	{
		grep -oE "#[0-9]+ pc [0-9a-f]+ +[^ ]+\.so" "$1" "$2" 2>/dev/null | sed -E 's/^[^#]*#([0-9]+) pc ([0-9a-f]+) +(.*)$/pila #\1 pc \2 \3/'
		grep -oE "pila #[0-9]+ pc [0-9a-f]+ [^ ]+" "$1"
	} | awk '!seen[$0]++' | head -60 | while read -r _ n _ off lib; do
		base=$(basename "$lib")
		if [ -f "$SIMBOLI/$base" ]; then
			echo "$n $base+0x$off $("$sym" --obj="$SIMBOLI/$base" --functions=linkage --demangle "0x$off" 2>/dev/null | head -1)"
		else
			echo "$n $base+0x$off"
		fi
	done
}

open_one() { # via nome uri tipo
	local via=$1 name=$2 uri=$3 type=$4 tag="$2-$1"
	adb logcat -c; adb logcat -b crash -c
	echo "## $name ($via)" >> "$sum"
	echo '```' >> "$sum"
	adb shell am start -W -a android.intent.action.VIEW -t "$type" -d "'$uri'" \
		--grant-read-uri-permission --grant-write-uri-permission -n "$PKG/$LO" 2>&1 | tee -a "$sum"
	sleep "$WAIT"
	adb exec-out screencap -p > "$OUT/$tag.png"
	adb logcat -d > "$OUT/$tag.log"
	adb logcat -b crash -d > "$OUT/$tag-arresto.log"
	{
		echo "processo: $(adb shell pidof "$PKG" || echo 'non c\x27è più') · motore: $(adb shell pidof "$MOTORE_PKG" || echo 'nessuno')"
		echo "attività in primo piano: $(adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity' | sed 's/^ *//')"
		# Del motore: avvertimenti ed errori di coolwsd e del kit, poi l'eventuale arresto con la pila completa.
		grep -E "coolwsd.*(WRN|ERR|FTL|CRT)|LibreOfficeKit|LOActivity: (Success copying [0-9]|SCHEME|Initializing|postMobileMessage: load)|couldn't create temporary|file not found|AndroidRuntime" "$OUT/$tag.log" | head -40
		# Tutte le righe del processo di Office (messaggi di libc++abi, asserzioni, ultime righe del kit).
		for p in "$PKG" "$MOTORE_PKG"; do
			pid=$(grep -m1 -oE "Start proc [0-9]+:$p[/ ]" "$OUT/$tag.log" | grep -oE "[0-9]+" | head -1)
			[ -n "$pid" ] && awk -v p="$pid" '$3 == p' "$OUT/$tag.log" | grep -v -E "OpenGLRenderer|Success copying unpack|CoreBackPreview|HWUI|EGL|EuriseDiag: gestore" | tail -60
		done
		grep -E " F (libc|DEBUG) .*(Abort message|signal|Cause)" "$OUT/$tag.log" "$OUT/$tag-arresto.log" | cut -d: -f2- | sort -u | head -10
	} >> "$sum"
	echo "--- debuggerd ---" >> "$sum"
	grep -hE "F DEBUG +: +(#[0-9]+|backtrace|Abort|Cause|signal)" "$OUT/$tag.log" "$OUT/$tag-arresto.log" | cut -c33- | awk '!seen[$0]++' | head -50 >> "$sum"
	simbolizza "$OUT/$tag.log" "$OUT/$tag-arresto.log" >> "$sum"
	echo '```' >> "$sum"
	adb shell am force-stop "$PKG"
	adb shell am force-stop "$MOTORE_PKG"
	sleep 3
}

for f in "$HERE"/campioni/${SOLO:-*}; do
	name=$(basename "$f")
	type=$(mime "$name")
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='$name'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	if [ -n "$id" ]; then
		open_one content "$name" "content://media/external/file/$id" "$type"
	else
		echo "## $name (content): non trovato in MediaStore" >> "$sum"
	fi
	# file:// solo se chiesto: in Collabora quel ramo non apre la pagina (serve un file temporaneo).
	[ -n "${CON_FILE:-}" ] && open_one file "$name" "file:///data/data/$PKG/files/prova/$name" "$type"
done

# Correzione nella vista rapida: tocca, scrive, «Fatto», e guarda se il file nel telefono è cambiato davvero.
centro() { # testo (anche parziale) -> «x y» del primo elemento sullo schermo che lo contiene
	adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
	adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -F "text=\"$1" | head -1 |
		sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' |
		awk '{ printf "%d %d", ($1 + $3) / 2, ($2 + $4) / 2 }'
}
tocca() { local xy; xy=$(centro "$1"); [ -n "$xy" ] && adb shell input tap $xy && return 0; echo "non trovato sullo schermo: $1" >> "$sum"; return 1; }
correggi() { # nome testo-da-toccare tasti-da-cancellare testo-nuovo voce-nel-file cosa-cercare
	local name=$1 target=$2 dels=$3 typed=$4 entry=$5 expect=$6
	local id type
	type=$(mime "$name")
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='$name'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	[ -n "$id" ] || return 0
	echo "## Correzione in $name" >> "$sum"
	adb shell am start -W -a android.intent.action.VIEW -t "$type" -d "'content://media/external/file/$id'" \
		--grant-read-uri-permission --grant-write-uri-permission -n "$PKG/$LO" > /dev/null 2>&1
	sleep 8
	tocca "$target" || { adb shell am force-stop "$PKG"; return 0; }
	sleep 2
	adb shell input keyevent KEYCODE_MOVE_END
	for _ in $(seq 1 "$dels"); do adb shell input keyevent KEYCODE_DEL; done
	adb shell input text "$typed"
	sleep 1
	adb exec-out screencap -p > "$OUT/$name-correzione.png"
	tocca "Fatto"
	sleep 4
	adb exec-out screencap -p > "$OUT/$name-corretto.png"
	adb shell cat "/sdcard/Download/$name" > "$OUT/$name"
	if unzip -p "$OUT/$name" "$entry" 2>/dev/null | grep -q "$expect"; then echo "file cambiato: trovato «$expect» in $entry" >> "$sum"
	else echo "**il file non contiene «$expect»**" >> "$sum"; fi
	adb shell am force-stop "$PKG"
	sleep 2
}
# Nel motore, come farebbe una persona: matita (modifica), doppio tocco sul titolo, tocco lungo. Una schermata per passo
# e gli errori della pagina web (console di Chromium) del processo del motore.
usa_motore() { # nome scheda
	local name=$1 id type W H
	type=$(mime "$name")
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='$name'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	[ -n "$id" ] || return 0
	read -r W H < <(adb shell wm size | grep -oE "[0-9]+x[0-9]+" | tail -1 | tr x ' ')
	echo "## Uso nel motore: $name (${W}x$H)" >> "$sum"
	adb logcat -c
	adb shell am start -W -a android.intent.action.VIEW -t "$type" -d "'content://media/external/file/$id'" \
		--grant-read-uri-permission --grant-write-uri-permission -n "$PKG/$LO" > /dev/null 2>&1
	sleep 12
	adb exec-out screencap -p > "$OUT/$name-uso-0-aperto.png"
	# La prima scheda della dock Eurise (Testo, Celle o Diapositiva): il suo pannello deve comparire. La pagina web non
	# si legge con uiautomator: si tocca dove la dock sta (14 dp dal fondo, alta 60 dp, cinque schede tra 18 dp di bordi).
	local dpi d
	dpi=$(adb shell wm density | grep -oE "[0-9]+" | tail -1)
	d=$((dpi * 100 / 160))
	adb shell input tap $(( (18 * d / 100) + (W - 36 * d / 100) / 10 )) $(( H - 44 * d / 100 ))
	sleep 4
	adb exec-out screencap -p > "$OUT/$name-uso-1-scheda.png"
	if [ "${SCHERMO:-}" != tablet ]; then
		# Tavola OffTelefonoGruppi: la prima card (Carattere, o Diapositive) ha le tendine in alto; poi le card scorrono di
		# lato. Pannello 84 dp sopra il fondo, card del Carattere alta circa 144 dp.
		adb shell input tap $(( 120 * d / 100 )) $(( H - 198 * d / 100 ))
		sleep 3
		adb exec-out screencap -p > "$OUT/$name-uso-1-tendina.png"
		adb shell input tap $((W / 2)) $(( 80 * d / 100 ))
		sleep 2
		adb shell input swipe $((W * 8 / 10)) $(( H - 160 * d / 100 )) $((W * 2 / 10)) $(( H - 160 * d / 100 )) 300
		sleep 2
		adb exec-out screencap -p > "$OUT/$name-uso-1-gruppi.png"
		adb shell input tap $(( (18 * d / 100) + (W - 36 * d / 100) / 10 )) $(( H - 44 * d / 100 ))
		sleep 2
	fi
	local x=$((W / 2)) y=$((H * 385 / 1000))
	adb shell input tap $x $y; adb shell input tap $x $y
	sleep 3
	adb exec-out screencap -p > "$OUT/$name-uso-2-doppio.png"
	# Si scrive e si aspetta: sul telefono del proprietario il motore si chiudeva dopo qualche secondo di modifica.
	adb shell input text "Eurise"
	sleep 12
	adb exec-out screencap -p > "$OUT/$name-uso-2-scritto.png"
	echo "dopo aver scritto e 12 s: motore $(adb shell pidof "$MOTORE_PKG" || echo 'CHIUSO')" >> "$sum"
	adb shell input swipe $x $y $x $y 1200
	sleep 3
	adb exec-out screencap -p > "$OUT/$name-uso-3-lungo.png"
	adb logcat -d > "$OUT/$name-uso.log"
	{
		echo '```'
		grep -E "Uncaught|TypeError|ReferenceError|AndroidRuntime|F DEBUG|Abort message|Fatal signal|BYE|Force finishing|finishWithProgress|LOActivity.*(onDestroy|finish|onBackPressed)|ActivityTaskManager.*motore" "$OUT/$name-uso.log" | grep -v "EuriseDiag" | cut -c1-260 | tail -40
		echo '```'
	} >> "$sum"
	adb shell am force-stop "$PKG"
	adb shell am force-stop "$MOTORE_PKG"
	sleep 2
}
# Lavoro lungo (il proprietario: «il documento in modifica si chiude dopo un po' da solo»): dieci giri di scrittura in un
# OpenDocument, ognuno seguito dall'attesa del salvataggio automatico (8 s dopo l'ultima modifica); a ogni giro si guarda
# se il motore è vivo, e alla fine si raccoglie il registro di quando e perché si è chiuso.
lavoro_lungo() { # nome
	local name=$1 id type W H giro pid
	type=$(mime "$name")
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='$name'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	[ -n "$id" ] || return 0
	read -r W H < <(adb shell wm size | grep -oE "[0-9]+x[0-9]+" | tail -1 | tr x ' ')
	echo "## Lavoro lungo nel motore: $name" >> "$sum"
	adb logcat -c
	adb shell am start -W -a android.intent.action.VIEW -t "$type" -d "'content://media/external/file/$id'" \
		--grant-read-uri-permission --grant-write-uri-permission -n "$PKG/$LO" > /dev/null 2>&1
	# Il dialogo di caricamento del motore (nei colori della suite): si fotografa mentre il documento si apre.
	sleep 1; adb exec-out screencap -p > "$OUT/$name-caricamento-1.png"
	sleep 2; adb exec-out screencap -p > "$OUT/$name-caricamento-2.png"
	sleep 11
	local x=$((W / 2)) y=$((H * 385 / 1000))
	adb shell input tap $x $y; adb shell input tap $x $y
	sleep 3
	for giro in 1 2 3 4 5 6 7 8 9 10; do
		adb shell input text "Giro%s${giro}%sdi%sprova%sdel%slavoro%slungo."
		adb shell input keyevent 66
		sleep 11
		pid=$(adb shell pidof "$MOTORE_PKG" || true)
		echo "giro $giro ($(date -u +%H:%M:%S)): motore ${pid:-CHIUSO}" >> "$sum"
		if [ -z "$pid" ]; then
			adb exec-out screencap -p > "$OUT/$name-lungo-chiuso.png"
			break
		fi
	done
	adb exec-out screencap -p > "$OUT/$name-lungo-fine.png"
	adb logcat -d > "$OUT/$name-lungo.log"
	{
		echo '```'
		grep -E "AndroidRuntime|F DEBUG|Abort message|Fatal signal|has died|lowmemorykiller|Low on memory|Kill|ANR in|BYE|Force finishing|LOActivity.*(onDestroy|finish|onBackPressed|save|Save)|EuriseDiag|signal [0-9]|tombstone|OutOfMemory|SIGSEGV|SIGABRT" "$OUT/$name-lungo.log" | cut -c1-260 | tail -60
		echo '```'
	} >> "$sum"
	adb shell am force-stop "$PKG"
	adb shell am force-stop "$MOTORE_PKG"
	sleep 2
}
if [ -n "${COMPLETA:-}" ]; then
	lavoro_lungo testo.odt
	usa_motore slide.pptx Diapositiva
	usa_motore lettera.docx Testo
	usa_motore conti.xlsx Celle
fi

# Macro nei documenti (8 dicembre 2026, docs/SICUREZZA.md): un ODT con una macro Basic all'apertura che scrive un file
# nella cache del motore e cambia il testo in «MACRO PARTITA». Il motore si apre direttamente (adb root supera il permesso
# della suite), con o senza l'extra che Office mette quando l'interruttore è acceso. Se il motore mostra l'avviso delle
# macro si tocca «Abilita» (come farebbe chi non sa): conta solo se la macro parte.
macro_odt() { # pacchetto del motore -> crea macro.odt nella cartella corrente
	python3 - "$1" <<'PY'
import sys, zipfile
pkg = sys.argv[1]
dest = "/data/data/%s/cache/macro-partita.txt" % pkg
basic = ('Sub Avvio\n  Dim n As Integer\n  n = FreeFile()\n  Open &quot;%s&quot; For Output As #n\n  Print #n, &quot;partita&quot;\n'
         '  Close #n\n  ThisComponent.getText().setString(&quot;MACRO PARTITA&quot;)\nEnd Sub\n') % dest
files = {
    "content.xml": '<?xml version="1.0" encoding="UTF-8"?>\n<office:document-content xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" '
        'xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0" xmlns:script="urn:oasis:names:tc:opendocument:xmlns:script:1.0" '
        'xmlns:xlink="http://www.w3.org/1999/xlink" xmlns:ooo="http://openoffice.org/2004/office" office:version="1.3">'
        '<office:scripts><office:event-listeners><script:event-listener script:language="ooo:script" script:event-name="dom:load" '
        'xlink:href="vnd.sun.star.script:Standard.Modulo.Avvio?language=Basic&amp;location=document" xlink:type="simple"/>'
        '</office:event-listeners></office:scripts><office:body><office:text><text:p>Documento con una macro all\'apertura.</text:p>'
        '</office:text></office:body></office:document-content>\n',
    "Basic/script-lc.xml": '<?xml version="1.0" encoding="UTF-8"?>\n<library:libraries xmlns:library="http://openoffice.org/2000/library" '
        'xmlns:xlink="http://www.w3.org/1999/xlink"><library:library library:name="Standard" library:link="false"/></library:libraries>\n',
    "Basic/Standard/script-lb.xml": '<?xml version="1.0" encoding="UTF-8"?>\n<library:library xmlns:library="http://openoffice.org/2000/library" '
        'library:name="Standard" library:readonly="false" library:passwordprotected="false"><library:element library:name="Modulo"/></library:library>\n',
    "Basic/Standard/Modulo.xml": '<?xml version="1.0" encoding="UTF-8"?>\n<script:module xmlns:script="http://openoffice.org/2000/script" '
        'script:name="Modulo" script:language="StarBasic" script:moduleType="normal">' + basic + '</script:module>\n',
}
man = ['<?xml version="1.0" encoding="UTF-8"?>\n<manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.3">',
       '<manifest:file-entry manifest:full-path="/" manifest:media-type="application/vnd.oasis.opendocument.text"/>']
man += ['<manifest:file-entry manifest:full-path="%s" manifest:media-type="text/xml"/>' % f for f in files]
man.append('</manifest:manifest>\n')
with zipfile.ZipFile("macro.odt", "w") as z:
    z.writestr(zipfile.ZipInfo("mimetype"), "application/vnd.oasis.opendocument.text")
    z.writestr("META-INF/manifest.xml", "\n".join(man), zipfile.ZIP_DEFLATED)
    for f, t in files.items():
        z.writestr(f, t, zipfile.ZIP_DEFLATED)
PY
}
prova_macro() { # fase (prima | spente | accese | da-office) [extra per am start]
	local fase=$1 extra=${2:-} id v ok xcu
	echo "## Macro nei documenti: $fase" >> "$sum"
	adb shell "rm -f /data/data/$MOTORE_PKG/cache/macro-partita.txt"
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='macro.odt'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	[ -n "$id" ] || { echo "macro.odt non trovato in MediaStore" >> "$sum"; return; }
	adb logcat -c
	if [ "$fase" = da-office ]; then
		adb shell am start -W -a android.intent.action.VIEW -t application/vnd.oasis.opendocument.text -d "'content://media/external/file/$id'" \
			--grant-read-uri-permission -n "$PKG/$LO" > /dev/null 2>&1
	else
		adb shell am start -W -a android.intent.action.VIEW -t application/vnd.oasis.opendocument.text -d "'content://media/external/file/$id'" \
			--grant-read-uri-permission $extra -n "$MOTORE_PKG/org.libreoffice.androidlib.LOActivity" > /dev/null 2>&1
	fi
	sleep "$WAIT"
	adb exec-out screencap -p > "$OUT/macro-$fase-1.png"
	adb shell uiautomator dump /sdcard/mac.xml > /dev/null 2>&1
	v=$(adb shell cat /sdcard/mac.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | tr '\n' ' ')
	echo "schermo: $(echo "$v" | cut -c1-500)" >> "$sum"
	# L'avviso delle macro (livello medio di LibreOffice): si accetta, come farebbe chi non sa.
	for t in "Abilita le macro" "Abilita macro" "Enable Macros" "Enable macros" "Abilita"; do
		if echo "$v" | grep -q "$t"; then
			echo "avviso delle macro sullo schermo: tocco «$t»" >> "$sum"
			tocca "$t"; sleep 10
			adb exec-out screencap -p > "$OUT/macro-$fase-2-abilitate.png"
			break
		fi
	done
	sleep 5
	if adb shell "ls /data/data/$MOTORE_PKG/cache/macro-partita.txt" > /dev/null 2>&1; then ok=PARTITA; else ok="non partita"; fi
	xcu=$(adb shell "grep -o 'DisableMacrosExecution[^/]*<value>[a-z]*' /data/data/$MOTORE_PKG/user/registrymodifications.xcu" 2>/dev/null | tr -d '\r' | head -2 | tr '\n' ' ')
	adb logcat -d > "$OUT/macro-$fase.log"
	{
		echo "**macro: $ok** · profilo del motore: ${xcu:-nessuna riga DisableMacrosExecution}"
		echo '```'
		grep -E "EuriseSuite: macro|BasicIDE|StarBasic|macro" "$OUT/macro-$fase.log" | grep -v EuriseDiag | cut -c1-220 | tail -8
		echo '```'
	} >> "$sum"
	echo "MACRO $fase: $ok"
	adb shell am force-stop "$PKG"
	adb shell am force-stop "$MOTORE_PKG"
	sleep 3
}
if [ -n "${MACRO:-}" ]; then
	macro_odt "$MOTORE_PKG"
	adb push macro.odt /sdcard/Download/macro.odt > /dev/null
	adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Download/macro.odt" > /dev/null
	sleep 5
	if [ -n "${MOTORE_PRIMA:-}" ] && [ -f "$MOTORE_PRIMA" ]; then
		# Prima: il motore pubblicato (firmato con la chiave nuova), al posto di quello del giro.
		adb uninstall "$MOTORE_PKG" > /dev/null 2>&1
		adb install -r -g "$MOTORE_PRIMA" 2>&1 | tail -1 >> "$sum"
		prova_macro prima
		adb uninstall "$MOTORE_PKG" > /dev/null 2>&1
		adb install -r -g "$MOTORE_APK" 2>&1 | tail -1 >> "$sum"
	fi
	prova_macro spente
	prova_macro accese "--ez eu.eurise.extra.MACROS true"
	# Riaccese e rispente nello stesso processo del motore: si deve riavviare e tenerle spente.
	adb shell am start -W -a android.intent.action.VIEW -t application/vnd.oasis.opendocument.text \
		-d "'content://media/external/file/$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='testo.odt'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)'" \
		--grant-read-uri-permission --ez eu.eurise.extra.MACROS true -n "$MOTORE_PKG/org.libreoffice.androidlib.LOActivity" > /dev/null 2>&1
	sleep 25
	adb shell input keyevent KEYCODE_HOME; sleep 2
	echo "motore ancora vivo prima di «spente» nello stesso processo: $(adb shell pidof "$MOTORE_PKG" || echo no)" >> "$sum"
	adb shell "rm -f /data/data/$MOTORE_PKG/cache/macro-partita.txt"
	adb logcat -c
	id=$(adb shell content query --uri content://media/external/file --projection _id --where "\"_display_name='macro.odt'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	adb shell am start -W -a android.intent.action.VIEW -t application/vnd.oasis.opendocument.text -d "'content://media/external/file/$id'" \
		--grant-read-uri-permission -n "$MOTORE_PKG/org.libreoffice.androidlib.LOActivity" > /dev/null 2>&1
	sleep "$WAIT"
	adb exec-out screencap -p > "$OUT/macro-stesso-processo.png"
	adb shell uiautomator dump /sdcard/mac.xml > /dev/null 2>&1
	v=$(adb shell cat /sdcard/mac.xml 2>/dev/null | grep -o '\(text\|content-desc\)="[^"]*"' | grep -v '=""' | tr '\n' ' ')
	for t in "Abilita le macro" "Abilita macro" "Enable Macros" "Enable macros" "Abilita"; do echo "$v" | grep -q "$t" && { tocca "$t"; sleep 10; break; }; done
	sleep 5
	if adb shell "ls /data/data/$MOTORE_PKG/cache/macro-partita.txt" > /dev/null 2>&1; then ok=PARTITA; else ok="non partita"; fi
	{ echo "## Macro: accese e poi spente nello stesso processo del motore"; echo "**macro: $ok**"; echo '```'
	  adb logcat -d | grep -E "EuriseSuite: macro|Start proc .*motore" | cut -c1-200 | tail -6; echo '```'; } >> "$sum"
	echo "MACRO stesso-processo: $ok"
	adb shell am force-stop "$MOTORE_PKG"
	# Da Office con l'interruttore acceso: l'extra arriva al motore (registro «macro: accese»).
	adb shell "$RUN_AS $PKG mkdir -p shared_prefs"
	echo '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="sempre_completa" value="true" /><boolean name="macro" value="true" /></map>' |
		adb shell "$RUN_AS $PKG sh -c 'cat > shared_prefs/office.xml'"
	prova_macro da-office
	grep -q "macro: accese" "$OUT/macro-da-office.log" && echo "Office con l'interruttore acceso passa la scelta al motore: sì" >> "$sum" \
		|| echo "Office con l'interruttore acceso passa la scelta al motore: NO" >> "$sum"
fi

if [ -z "${SOLO:-}" ] && [ -z "${COMPLETA:-}" ] && [ "$PKG" = eu.eurise.office.debug ]; then
	correggi lettera.docx "Gentile cliente" 1 "%sCORRETTO." word/document.xml "IBAN IT60X0542811101000000123456 CORRETTO."
	correggi conti.xlsx "750" 3 "800" xl/worksheets/sheet1.xml "<v>1260</v>"
	correggi testo.odt "Testo ODF" 1 "%sCORRETTO." content.xml "CORRETTO."
fi
cat "$sum"
