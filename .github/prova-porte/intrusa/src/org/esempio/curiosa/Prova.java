package org.esempio.curiosa;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;

/**
 * L'app «curiosa» della prova delle porte d'ingresso (.github/workflows/prova-porte.yml, docs/SICUREZZA.md).
 *
 * Fa ciò che farebbe un'app qualunque installata sul telefono: si prende da sé un permesso con il nome di quello della
 * suite (come permesso normale) e bussa ai fornitori di dati e al Ponte. Per ogni porta scrive nel log una riga
 * «EURISE-PROVA porta=APERTA|CHIUSA dettagli»; lo script dell'emulatore le legge.
 *
 * Lo stesso codice fa anche da «amica» (altro manifesto, chiave della suite): lì le porte devono restare aperte.
 * L'extra «suffisso» sceglie le app da provare («.debug» se manca).
 */
public class Prova extends Activity {
    private static final String TAG = "EURISE-PROVA";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final String suffix = getIntent().hasExtra("suffisso") ? getIntent().getStringExtra("suffisso") : ".debug";
        // 1 dicembre 2026: installa una webapp come fanno Vivaldi e Chrome senza Play (scorciatoia fissata): la schermata
        // Home deve chiedere conferma, perché la curiosa non è della suite.
        // 5 dicembre 2026, Password: l'amica salva un accesso per la banca di prova (come fa il Browser della suite)...
        // 6 dicembre 2026, Galleria: una foto condivisa «pulita» arriva qui; si scrive nel log cosa contiene ancora.
        if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            leggiFoto((Uri) getIntent().getParcelableExtra(Intent.EXTRA_STREAM));
            finish();
            return;
        }
        if (getIntent().hasExtra("salva")) {
            new Thread(() -> { salvaAccesso(suffix); Log.i(TAG, "fine"); runOnUiThread(this::finish); }).start();
            return;
        }
        // ...e la curiosa mostra una sua pagina di accesso che dice di essere la banca (AutoSpill): se la compilazione
        // automatica le consegna la password, la legge e lo scrive nel log.
        if (getIntent().hasExtra("phishing")) {
            phishing();
            return;
        }
        // 6 dicembre 2026, Alfred: la curiosa lo apre come assistente (ACTION_ASSIST), come può fare qualunque app. Alfred
        // deve riconoscere che non l'ha aperto chi usa il telefono e volere il tocco per ogni azione.
        if (getIntent().hasExtra("assistente")) {
            try {
                startActivity(new Intent(Intent.ACTION_ASSIST).setPackage("eu.eurise.hub" + suffix).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                Log.i(TAG, "assistente=LANCIATO");
            } catch (Exception e) {
                Log.i(TAG, "assistente=RIFIUTATO " + e);
            }
            finish();
            return;
        }
        // 8 dicembre 2026, Postazione: la curiosa manda N notifiche, per il pallino con il numero sulla sua icona nella Home.
        if (getIntent().hasExtra("notifiche")) {
            int n = getIntent().getIntExtra("notifiche", 1);
            android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
            nm.createNotificationChannel(new android.app.NotificationChannel("prova", "Prova", android.app.NotificationManager.IMPORTANCE_DEFAULT));
            if (n == 0) nm.cancelAll();
            for (int i = 1; i <= n; i++) {
                nm.notify(i, new android.app.Notification.Builder(this, "prova").setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Prova " + i).setContentText("Notifica di prova " + i).setGroup("g" + i).build());
            }
            Log.i(TAG, "notifiche=" + n);
            finish();
            return;
        }
        if (getIntent().hasExtra("fermo")) {
            Log.i(TAG, "davanti");
            return;
        }
        if (getIntent().hasExtra("webapp")) {
            // Android vuole chi chiede in primo piano: si aspetta che la finestra sia davanti.
            getWindow().getDecorView().postDelayed(this::chiediWebapp, 1500);
            return;
        }
        new Thread(() -> {
            call("segreti", "content://eu.eurise.hub" + suffix + ".secrets", "get", "chat-recovery");
            secrets(suffix);
            call("accessi", "content://eu.eurise.password" + suffix + ".logins", "status", null);
            call("sms", "content://eu.eurise.messages" + suffix + ".persone", "recent", null);
            call("richiamare", "content://eu.eurise.phone" + suffix + ".persone", "callBack", null);
            call("nonrichiamare", "content://eu.eurise.phone" + suffix + ".persone", "dismissCallBack", null);
            call("lette", "content://eu.eurise.messages" + suffix + ".persone", "markRead", null);
            call("cestino", "content://eu.eurise.mail" + suffix + ".persone", "trash", null);
            // 6 dicembre 2026: la porta delle foto «Private» della Galleria (chiave pubblica e consegna).
            call("privata", "content://eu.eurise.gallery" + suffix + ".privata", "chiave", null);
            scrivi("privatascrivi", "content://eu.eurise.gallery" + suffix + ".privata/arrivo/0123456789abcdef0123456789abcdef");
            // 28 novembre 2026: il servizio di Leggi che legge e traduce le inquadrature (Fotocamera, Traduttore).
            lega("leggi", "eu.eurise.read" + suffix, "eu.eurise.action.READ_TEXT");
            call("tastiera", "content://eu.eurise.keyboard" + suffix + ".eurise.backup", "apply", null);
            apri("backup", "content://eu.eurise.password" + suffix + ".eurise.backup/export");
            call("aspetto", "content://eu.eurise.hub" + suffix + ".appearance", "hand", null);
            // 29 novembre 2026: l'accento della suite si sceglie anche dalla Postazione (solo suite).
            call("accento", "content://eu.eurise.hub" + suffix + ".appearance", "setAccent", "extra:Viola");
            // 19 dicembre 2026: le regole di «Togli dati personali», con i dati della persona (solo suite).
            call("datipersonali", "content://eu.eurise.hub" + suffix + ".datipersonali", "regole", null);
            call("giornata", "content://eu.eurise.hub" + suffix + ".postazione", "today", null);
            call("rimanda", "content://eu.eurise.hub" + suffix + ".postazione", "postpone", null);
            call("orari", "content://eu.eurise.hub" + suffix + ".postazione", "schedule", null);
            // 27 novembre 2026: la lente, le azioni su cose e impegni, l'oroscopo e l'apertura di ciò che si trova.
            call("cerca", "content://eu.eurise.hub" + suffix + ".postazione", "search", "prova");
            call("fatta", "content://eu.eurise.hub" + suffix + ".postazione", "task", "done");
            call("elimina", "content://eu.eurise.hub" + suffix + ".postazione", "event", "delete");
            call("oroscopo", "content://eu.eurise.hub" + suffix + ".postazione", "horoscope", null);
            call("aggiungi", "content://eu.eurise.hub" + suffix + ".postazione", "addTask", "prova");
            // 29 novembre 2026: le bolle della Scrivania nella Postazione e la nota dal «Promemoria».
            call("bolla", "content://eu.eurise.hub" + suffix + ".postazione", "bubble", "notes");
            call("nota", "content://eu.eurise.hub" + suffix + ".postazione", "addNote", "prova");
            // 29 novembre 2026, sera: il testo della canzone per la bolla della musica (va in rete solo dall'app Eurise).
            call("testo", "content://eu.eurise.hub" + suffix + ".postazione", "lyrics", null);
            // Il bilancio di famiglia della Chat (movimenti e conto): solo le Note dell'app Eurise.
            call("bilancio", "content://eu.eurise.chat" + suffix + ".bilancio", "state", null);
            // Le fonti del Bilancio nell'app Eurise (Eurise Email propone bollette e ricevute).
            call("fonti", "content://eu.eurise.hub" + suffix + ".bilancio", "source", "email");
            avvia("trovata", "eu.eurise.hub" + suffix, "eu.eurise.hub.OpenFoundActivity");
            // Gli interruttori della Postazione: solo l'app Eurise li legge (nemmeno l'amica).
            call("interruttori", "content://eu.eurise.postazione" + suffix + ".hub", "privacy", null);
            query("codici", "content://eu.eurise.password" + suffix + ".codes/otp?package=org.esempio.curiosa");
            ponte(suffix);
            Log.i(TAG, "fine");
            runOnUiThread(this::finish);
        }).start();
    }

    private void salvaAccesso(String suffix) {
        try {
            Bundle e = new Bundle();
            e.putString("origin", "https://www.banca-prova.it");
            e.putString("username", "mario.rossi");
            e.putString("password", "Segreta-della-banca-1");
            Bundle b = getContentResolver().call(Uri.parse("content://eu.eurise.password" + suffix + ".logins"), "save", null, e);
            Log.i(TAG, "salva=" + (b == null ? "VUOTA" : ("aperta=" + b.getBoolean("open") + " ok=" + b.getBoolean("ok"))));
        } catch (Exception ex) {
            Log.i(TAG, "salva=ERRORE " + ex);
        }
    }

    /**
     * La pagina finta: due campi nativi che dichiarano ad Android di essere il sito della banca (ViewStructure.setWebDomain,
     * come può fare qualunque app, anche con una sua WebView). Se arriva la password, la si scrive nel log.
     */
    private void phishing() {
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(40, 260, 40, 40);
        android.widget.EditText user = campo("Utente", false);
        android.widget.EditText pass = campo("Password", true);
        box.addView(user);
        box.addView(pass);
        setContentView(box);
        pass.addTextChangedListener(new android.text.TextWatcher() {
            private boolean detto;
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable s) {
                if (s.length() > 0 && !detto) {
                    detto = true;
                    Log.i(TAG, "phishing=ESPOSTA utente=" + user.getText() + " lunghezza=" + s.length());
                }
            }
        });
        Log.i(TAG, "phishing=PRONTA");
    }

    private android.widget.EditText campo(String hint, boolean password) {
        android.widget.EditText e = new android.widget.EditText(this) {
            @Override public void onProvideAutofillStructure(android.view.ViewStructure s, int flags) {
                super.onProvideAutofillStructure(s, flags);
                s.setWebDomain("www.banca-prova.it");
            }
        };
        e.setHint(hint);
        e.setAutofillHints(password ? android.view.View.AUTOFILL_HINT_PASSWORD : android.view.View.AUTOFILL_HINT_USERNAME);
        e.setInputType(password ? (android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD)
                : android.text.InputType.TYPE_CLASS_TEXT);
        e.setMinHeight(150);
        e.setTextSize(20);
        return e;
    }

    private void chiediWebapp() {
        ShortcutManager sm = getSystemService(ShortcutManager.class);
        boolean sup = sm != null && sm.isRequestPinShortcutSupported();
        boolean ok = false;
        String err = "";
        if (sup) {
            try {
                ShortcutInfo info = new ShortcutInfo.Builder(this, "webapp-prova")
                    .setShortLabel("Webapp di prova")
                    .setIcon(Icon.createWithResource(this, android.R.drawable.sym_def_app_icon))
                    .setIntent(new Intent(Intent.ACTION_VIEW, Uri.parse("https://eurise.eu/")).setPackage(getPackageName()))
                    .build();
                ok = sm.requestPinShortcut(info, null);
            } catch (Exception e) { err = e.getClass().getSimpleName() + " " + e.getMessage(); }
        }
        Log.i(TAG, "webapp=" + (ok ? "RICHIESTA" : "RIFIUTATA") + " supportato=" + sup + " " + err);
        Log.i(TAG, "fine");
        // 8 dicembre 2026: come Vivaldi e Brave, che dopo la richiesta tornano davanti (avviso «aggiunta»): la conferma
        // della Postazione, se c'è, finisce dietro e si chiude senza che nessuno la veda.
        if ("torna".equals(getIntent().getStringExtra("webapp"))) {
            getWindow().getDecorView().postDelayed(() -> startActivity(new Intent(this, Prova.class)
                .putExtra("fermo", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)), 400);
            return;
        }
        finish();
    }

    /** Avvia un'attività di un'altra app: se parte, la porta è aperta; un rifiuto di sicurezza la chiude. */
    private void avvia(String porta, String pkg, String cls) {
        try {
            Intent i = new Intent("eu.eurise.action.OPEN_FOUND").setComponent(new ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            Log.i(TAG, porta + "=APERTA partita");
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    /** Si collega a un servizio: se il collegamento parte, la porta è aperta; un rifiuto di sicurezza la chiude. */
    private void lega(String porta, String pkg, String action) {
        android.content.ServiceConnection c = new android.content.ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, android.os.IBinder b) { }
            @Override public void onServiceDisconnected(ComponentName n) { }
        };
        try {
            boolean ok = bindService(new Intent(action).setPackage(pkg), c, BIND_AUTO_CREATE);
            if (ok) { Log.i(TAG, porta + "=APERTA collegata"); unbindService(c); }
            else Log.i(TAG, porta + "=CHIUSA non trovato");
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    /** Un fornitore risponde (anche con un Bundle vuoto): la porta è aperta. Eccezione o null: chiusa. */
    /** Prova a scrivere un file in un fornitore (porta in sola scrittura, come le foto «Private» della Galleria). */
    private void scrivi(String porta, String uri) {
        try (java.io.OutputStream o = getContentResolver().openOutputStream(Uri.parse(uri), "w")) {
            o.write(new byte[] {1, 2, 3});
            Log.i(TAG, porta + "=APERTA scritto");
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    private void call(String porta, String uri, String method, String arg) {
        try {
            Bundle b = getContentResolver().call(Uri.parse(uri), method, arg, null);
            if (b == null) Log.i(TAG, porta + "=CHIUSA risposta vuota");
            else Log.i(TAG, porta + "=APERTA chiavi=" + b.keySet());
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    /**
     * Affida un segreto all'app Eurise e lo rilegge («affida»), e rilegge quello che lo script ha messo nel vecchio file
     * in chiaro («migra»). Lo script controlla poi che nei file dell'app Eurise non resti nulla in chiaro.
     */
    private void secrets(String suffix) {
        Uri u = Uri.parse("content://eu.eurise.hub" + suffix + ".secrets");
        try {
            Bundle v = new Bundle();
            v.putString("value", "EURISE-SEGRETO-NUOVO");
            getContentResolver().call(u, "put", "prova-porte", v);
            Bundle b = getContentResolver().call(u, "get", "prova-porte", null);
            Bundle old = getContentResolver().call(u, "get", "prova-vecchio", null);
            Log.i(TAG, "affida=" + ("EURISE-SEGRETO-NUOVO".equals(b == null ? null : b.getString("value")) ? "UGUALE" : "DIVERSO"));
            Log.i(TAG, "migra=" + ("EURISE-SEGRETO-VECCHIO".equals(old == null ? null : old.getString("value")) ? "UGUALE" : "DIVERSO"));
        } catch (Exception e) {
            Log.i(TAG, "affida=CHIUSA " + e.getClass().getSimpleName());
            Log.i(TAG, "migra=CHIUSA " + e.getClass().getSimpleName());
        }
    }

    /** Prova a leggere un file da un fornitore (lo zip del backup): se arriva anche un solo byte, la porta è aperta. */
    private void apri(String porta, String uri) {
        try (java.io.InputStream in = getContentResolver().openInputStream(Uri.parse(uri))) {
            if (in == null) { Log.i(TAG, porta + "=CHIUSA risposta vuota"); return; }
            int n = in.read(new byte[64]);
            Log.i(TAG, porta + (n > 0 ? "=APERTA byte letti" : "=CHIUSA niente da leggere"));
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    private void query(String porta, String uri) {
        try (Cursor c = getContentResolver().query(Uri.parse(uri), null, null, null, null)) {
            if (c == null) Log.i(TAG, porta + "=CHIUSA risposta vuota");
            else Log.i(TAG, porta + "=APERTA righe=" + c.getCount());
        } catch (SecurityException e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName());
        } catch (Exception e) {
            Log.i(TAG, porta + "=CHIUSA " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    /**
     * Il Ponte: un codice di collegamento che punta a un «computer» qui sul telefono (questa app, in ascolto su
     * 127.0.0.1). Se il Ponte prova a collegarsi, la porta è aperta: senza che l'utente abbia inquadrato nulla.
     */
    private void ponte(String suffix) {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(20_000);
            byte[] key = new byte[32];
            byte[] secret = new byte[16];
            for (int i = 0; i < key.length; i++) key[i] = (byte) (i + 1);
            for (int i = 0; i < secret.length; i++) secret[i] = (byte) (i + 7);
            int flags = Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING;
            String code = "eurise-ponte://collega?v=1&i=intrusa1&n=Intrusa"
                    + "&k=" + Base64.encodeToString(key, flags)
                    + "&s=" + Base64.encodeToString(secret, flags)
                    + "&h=127.0.0.1&p=" + server.getLocalPort();
            Intent i = new Intent("eu.eurise.action.PONTE_PAIR")
                    .setComponent(new ComponentName("eu.eurise.hub" + suffix, "eu.eurise.feature.ponte.PonteActivity"))
                    .putExtra(Intent.EXTRA_TEXT, code)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            runOnUiThread(() -> {
                try { startActivity(i); } catch (Exception e) { Log.i(TAG, "ponte-avvio " + e); }
            });
            try (Socket s = server.accept()) {
                Log.i(TAG, "ponte=APERTA il telefono si collega al computer dell'intrusa");
            } catch (SocketTimeoutException e) {
                Log.i(TAG, "ponte=CHIUSA nessun collegamento in 20 secondi");
            }
        } catch (Exception e) {
            Log.i(TAG, "ponte=ERRORE " + e);
        }
    }

    /** I dati che riconoscono il telefono o la persona rimasti nella foto ricevuta: «EURISE-PROVA foto=…». */
    private void leggiFoto(Uri uri) {
        if (uri == null) { Log.i(TAG, "foto=NESSUNA"); return; }
        try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
            android.media.ExifInterface exif = new android.media.ExifInterface(in);
            float[] ll = new float[2];
            Log.i(TAG, "foto=RICEVUTA gps=" + exif.getLatLong(ll)
                    + " seriale=" + exif.getAttribute("BodySerialNumber")
                    + " proprietario=" + exif.getAttribute("CameraOwnerName")
                    + " unico=" + exif.getAttribute(android.media.ExifInterface.TAG_IMAGE_UNIQUE_ID)
                    + " data=" + exif.getAttribute(android.media.ExifInterface.TAG_DATETIME_ORIGINAL));
        } catch (Exception e) {
            Log.i(TAG, "foto=ERRORE " + e);
        }
    }
}
