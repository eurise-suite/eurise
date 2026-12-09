package eu.eurise.postazione

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.eurise.postazione.data.Casella
import eu.eurise.postazione.data.Disposizione
import eu.eurise.postazione.data.Griglia
import eu.eurise.postazione.data.Webapp
import eu.eurise.postazione.data.TemaIcone
import eu.eurise.postazione.data.App
import eu.eurise.postazione.data.Auto
import eu.eurise.postazione.data.Intervallo
import eu.eurise.postazione.data.Liberi
import eu.eurise.postazione.data.Notizia
import eu.eurise.postazione.data.Posto
import eu.eurise.postazione.data.Ascolto
import eu.eurise.postazione.data.AscoltoService
import eu.eurise.core.suite.PeopleContract
import eu.eurise.postazione.data.Avviso
import eu.eurise.postazione.data.DallaSuite
import eu.eurise.postazione.data.RigaSuite
import eu.eurise.postazione.data.BollaSuite
import eu.eurise.postazione.data.Brano
import eu.eurise.postazione.data.Giornata
import eu.eurise.postazione.data.Ai
import eu.eurise.postazione.data.Categoria
import eu.eurise.postazione.data.Azioni
import eu.eurise.postazione.data.Bolla
import eu.eurise.postazione.data.Gesto
import eu.eurise.postazione.data.Linguetta
import eu.eurise.postazione.data.Misura
import eu.eurise.postazione.data.Pagina
import eu.eurise.postazione.data.Pagine
import eu.eurise.postazione.data.Sole
import eu.eurise.postazione.data.Tipo
import eu.eurise.postazione.data.TipoBolla
import eu.eurise.postazione.data.Cosa
import eu.eurise.postazione.data.Gruppi
import eu.eurise.postazione.data.Gruppo
import eu.eurise.postazione.data.AppMusica
import eu.eurise.postazione.data.Impegno
import eu.eurise.postazione.data.Oroscopo
import eu.eurise.postazione.data.Persona
import eu.eurise.postazione.data.Rubrica
import eu.eurise.postazione.data.Trovata
import eu.eurise.postazione.data.Uso
import eu.eurise.core.suite.PostazioneContract
import eu.eurise.postazione.data.LettoreGiornata
import eu.eurise.postazione.data.Musica
import eu.eurise.postazione.data.Preferiti
import eu.eurise.postazione.data.Preferito
import eu.eurise.postazione.data.Scheda
import eu.eurise.postazione.data.Schede
import eu.eurise.postazione.data.Siti
import eu.eurise.postazione.data.Telefono
import eu.eurise.postazione.data.Usi
import eu.eurise.postazione.ui.Accento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Lo stato della Postazione. Tutto resta sul telefono: le scelte (nome, mano, gruppi, siti, scheda scelta a mano, quante
 * volte apri un'app) in SharedPreferences privati; impegni, cose da fare e meteo si chiedono all'app Eurise a ogni
 * ritorno sulla schermata; messaggi in attesa e musica vivono solo in memoria.
 */
class PostazioneModel(application: Application) : AndroidViewModel(application) {
    val telefono = Telefono(application)
    private val prefs = application.getSharedPreferences("postazione", Context.MODE_PRIVATE)
    private val contesto: Context get() = getApplication<Application>()

    var app by mutableStateOf<List<App>>(emptyList()); private set
    private var ruoli: Map<String, String> = emptyMap()
    /** Le sei categorie della dock, le stesse in ogni scheda, e le app di ognuna (per id della categoria). */
    var dock by mutableStateOf(Gruppi.leggiDock(prefs.getString(K_DOCK, null))); private set
    var gruppi by mutableStateOf<Map<String, List<String>>>(emptyMap()); private set
    /** Le linguette della Home (nome, quando si aprono da sole) e le bolle di ognuna. */
    var linguette by mutableStateOf(Pagine.leggiLinguette(prefs.getString(K_LINGUETTE, null))); private set
    var bolle by mutableStateOf(orologioInBolla(linguette.associate { l -> l.id to Pagine.leggiBolle(prefs.getString(K_BOLLE + l.id, null), l.tipo) })); private set

    /**
     * Una volta sola: l'ora è uscita dalla testata (29 novembre 2026) ed entra la bolla «Sveglia e timer», in cima a
     * ogni linguetta che non l'ha già. Dopo si toglie, si sposta o si rimpicciolisce come ogni bolla.
     */
    private fun orologioInBolla(b: Map<String, List<Bolla>>): Map<String, List<Bolla>> {
        if (prefs.getBoolean(K_OROLOGIO_IN_BOLLA, false)) return b
        val nuove = b.mapValues { (_, l) -> if (Pagine.contiene(l, TipoBolla.Orologio)) l else listOf(Bolla(TipoBolla.Orologio, Misura.Larga)) + l }
        prefs.edit().apply { nuove.forEach { (id, l) -> putString(K_BOLLE + id, Pagine.scriviBolle(l)) } }.putBoolean(K_OROLOGIO_IN_BOLLA, true).apply()
        return nuove
    }
    /** Le pagine a sinistra della Home, con le loro app. */
    var pagine by mutableStateOf(pagineIniziali()); private set
    /** Le caselle (app e cartelle) di ogni pagina, per id della pagina. */
    var appPagine by mutableStateOf<Map<String, List<Casella>>>(emptyMap()); private set
    /** Colonne, righe, icone e nomi della griglia di ogni pagina. */
    var disposizioni by mutableStateOf<Map<String, Disposizione>>(emptyMap()); private set

    /**
     * Una volta sola (richiesta del proprietario, 30 novembre 2026): se non ci sono pagine a sinistra della Home ne nasce
     * una, «App», che si riempie con le app più usate appena il telefono le ha elencate. Se poi la togli, non torna.
     */
    private fun pagineIniziali(): List<Pagina> {
        val salvate = Pagine.leggiPagine(prefs.getString(K_PAGINE, null))
        if (salvate.isNotEmpty() || prefs.getBoolean(K_PAGINA_APP_PRONTA, false)) return salvate
        val p = Pagina("pApp", contesto.getString(R.string.pg_app), Ai.da(prefs.getString(K_AI, null)))
        prefs.edit().putString(K_PAGINE, Pagine.scriviPagine(listOf(p))).putBoolean(K_PAGINA_APP_PRONTA, true)
            .putString(K_PAGINA_RIEMPI, p.id).apply()
        return listOf(p)
    }
    /** I gesti a due e tre dita. */
    var gesti by mutableStateOf(Gesto.entries.associateWith { g -> prefs.getString(K_GESTO + g.name, null)?.takeIf { Azioni.valida(it) } ?: Azioni.iniziale(g) }); private set
    var torcia by mutableStateOf(false); private set
    /** L'intelligenza artificiale del tocco sulla riga «Chiedi a…» (tenere premuto le mostra tutte). */
    var ai by mutableStateOf(Ai.da(prefs.getString(K_AI, null))); private set
    var oroscopo by mutableStateOf<Oroscopo?>(null); private set
    private var oroscopoAlle = 0L
    /** Cresce quando il centro privacy chiede di aprire le impostazioni. */
    var impostazioniRichieste by mutableStateOf(0); private set
    /** Le cose appena toccate (fatte, rimandate, tolte): spariscono subito, prima che l'app Eurise risponda. */
    var toccate by mutableStateOf<Set<Long>>(emptySet()); private set
    var giornata by mutableStateOf(Giornata()); private set
    var adesso by mutableStateOf(LocalDateTime.now()); private set
    var nome by mutableStateOf(prefs.getString(K_NOME, "").orEmpty()); private set
    var mancino by mutableStateOf(prefs.getBoolean(K_MANCINO, false)); private set
    /** Il tema delle icone ([TemaIcone]): bolle di base, oppure bolle chiare o scure, originali, un pacchetto di icone. */
    var temaIcone by mutableStateOf(TemaIcone.valido(prefs.getString(K_TEMA_ICONE, null))); private set
    private var manuale by mutableStateOf(prefs.getString(K_MANUALE_ID, null))
    private var autoAllaScelta by mutableStateOf(prefs.getString(K_AUTO, null)?.let { runCatching { Scheda.valueOf(it) }.getOrNull() })

    /**
     * Quanto è alto il foglio delle bolle di ogni linguetta, da 0 a 1 dello spazio sotto le linguette (richiesta del
     * proprietario, 8 dicembre 2026); sotto, lo spazio libero tiene la griglia della Home. Di partenza tutto il foglio.
     */
    var altezzeFoglio by mutableStateOf(prefs.all.filterKeys { it.startsWith(K_FOGLIO) }.mapNotNull { (k, v) -> (v as? Float)?.let { k.removePrefix(K_FOGLIO) to it } }.toMap()); private set
    fun altezzaFoglio(l: Linguetta): Float = (altezzeFoglio[l.id] ?: 1f).coerceIn(Griglia.FOGLIO_MIN, 1f)
    fun impostaAltezzaFoglio(l: Linguetta, quota: Float) {
        val q = quota.coerceIn(Griglia.FOGLIO_MIN, 1f).let { if (it > 0.96f) 1f else it }
        altezzeFoglio = altezzeFoglio + (l.id to q)
        prefs.edit().putFloat(K_FOGLIO + l.id, q).apply()
    }

    /** Quante notifiche ha ogni app (pacchetto → numero), per i pallini sulle icone; vuoto con l'ascolto spento. */
    var notificheApp by mutableStateOf<Map<String, Int>>(emptyMap()); private set

    /**
     * Il numero sul pallino di un'icona: le notifiche del suo pacchetto. Niente per siti e webapp (le loro notifiche sono
     * del browser) e per i pacchetti con più icone (le sezioni dell'app Eurise: non si sa di quale sia la notifica).
     */
    fun numeroDi(chiave: String): Int {
        if (Siti.eSito(chiave) || Webapp.eWebapp(chiave)) return 0
        val pkg = chiave.substringBefore('/')
        val n = notificheApp[pkg] ?: return 0
        return if (app.count { it.pacchetto == pkg } > 1) 0 else n
    }

    /** Accesso alle notifiche acceso (da Android): «Da rispondere» e musica. */
    var ascolto by mutableStateOf(false); private set
    var avvisi by mutableStateOf<List<Avviso>>(emptyList()); private set
    private var notifiche: List<Avviso> = emptyList()
    private var suite = DallaSuite.Letto(emptyList(), false, false)
    var brano by mutableStateOf<Brano?>(null); private set
    var contatti by mutableStateOf(false); private set
    var preferiti by mutableStateOf<List<Preferito>>(emptyList()); private set
    private var usi by mutableStateOf(Usi.leggi(prefs.getString(K_USI, null)))
    var recenti by mutableStateOf(prefs.getString(K_RECENTI, null).orEmpty().lines().filter { it.isNotBlank() }); private set
    private var chiusa by mutableStateOf(prefs.getString(K_CHIUSA, null))
    var accento by mutableStateOf(runCatching { Accento.valueOf(prefs.getString(K_ACCENTO, null).orEmpty()) }.getOrDefault(Accento.Ceruleo)); private set
    /** L'accento della suite (lo stesso della Scrivania e delle altre app); null senza l'app Eurise: vale [accento]. */
    var accentoSuite by mutableStateOf<eu.eurise.postazione.data.TintaSuite?>(null); private set
    var tavolozza by mutableStateOf<List<eu.eurise.postazione.data.TintaSuite>>(emptyList()); private set

    /** Le notizie dall'app Eurise: null finché non le ha chieste (o se l'app Eurise manca). */
    var notizie by mutableStateOf<List<Notizia>?>(null); private set
    private var notizieAlle = 0L

    /** «Lavoro in pausa» fino a quest'ora (0 = niente pausa) e quanti avvisi aspettano. */
    var pausaFino by mutableStateOf(0L); private set
    var inAttesa by mutableStateOf(0); private set

    /** Dove hai lasciato l'auto, e lo stato di «Segna qui». */
    var auto by mutableStateOf(leggiAuto()); private set
    var posizione by mutableStateOf(false); private set
    var cercoAuto by mutableStateOf(false); private set
    var autoNonTrovata by mutableStateOf(false); private set

    /** La linguetta che si aprirebbe da sola adesso: la prima del tipo giusto (Lavoro nei feriali in orario, se no Personale). */
    private fun linguettaAuto(): Linguetta {
        val tipo = if (Schede.automatica(adesso) == Scheda.Lavoro) Tipo.Lavoro else Tipo.Personale
        return linguette.firstOrNull { it.tipo == tipo } ?: linguette.first()
    }

    /** La linguetta davanti: una scelta a mano vale finché la scelta automatica resta quella di quando l'hai fatta. */
    val attiva: Linguetta get() {
        val auto = linguettaAuto()
        val m = manuale ?: return auto
        return if (autoAllaScelta == Schede.automatica(adesso)) linguette.firstOrNull { it.id == m } ?: auto else auto
    }

    /** Il comportamento della linguetta davanti (le Libere si comportano come il Personale). */
    val scheda: Scheda get() = when (attiva.tipo) { Tipo.Lavoro -> Scheda.Lavoro; Tipo.Viaggio -> Scheda.Viaggio; else -> Scheda.Personale }
    val automatica: Boolean get() = attiva.id == linguettaAuto().id

    /** Il cielo di adesso: ora del giorno (alba e tramonto del posto) e tempo che fa. */
    val cielo get() = Sole.adesso(adesso, ZoneId.systemDefault(), auto?.lat, auto?.lon, giornata.meteo?.cielo)

    /** «Chiudi la giornata» da proporre: fine del lavoro, non ancora chiusa oggi. */
    val fineGiornata: Boolean get() = Schede.fineGiornata(adesso) && chiusa != adesso.toLocalDate().toString()

    init {
        viewModelScope.launch { AscoltoService.avvisi.collect { notifiche = it; unisci() } }
        viewModelScope.launch { AscoltoService.fermate.collect { inAttesa = it.size } }
        viewModelScope.launch { AscoltoService.contate.collect { notificheApp = it } }
    }

    fun aggiorna() {
        adesso = LocalDateTime.now()
        ascolto = Ascolto.acceso(contesto)
        contatti = Preferiti.permesso(contesto)
        posizione = Posto.permesso(contesto)
        pausaFino = Ascolto.pausaFino(contesto).takeIf { it > System.currentTimeMillis() } ?: 0L
        viewModelScope.launch {
            val (lista, r) = withContext(Dispatchers.Default) { telefono.app() to telefono.ruoli() }
            app = lista; ruoli = r
            // Un pacchetto di icone tolto dal telefono: si torna alle bolle (si risceglie dalle impostazioni).
            TemaIcone.pacchettoDi(temaIcone)?.let { pk ->
                if (!withContext(Dispatchers.IO) { telefono.pacchettoPresente(pk) }) impostaTemaIcone(TemaIcone.BOLLE)
            }
            ricalcolaGruppi()
            // Le webapp accettate da un browser vanno anche sulla Home; se le icone sono nascoste (schede a tutta
            // altezza) le schede si accorciano, così la webapp si vede.
            eu.eurise.postazione.data.Webapp.prendiDaMettere(prefs).forEach { k ->
                aggiungiAPagina(Griglia.HOME, k)
                if (altezzaFoglio(attiva) >= 1f) impostaAltezzaFoglio(attiva, 0.62f)
            }
            giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
            preferiti = withContext(Dispatchers.IO) { Preferiti.leggi(contesto) }
            leggiSuite()
            leggiAccento()
            leggiBolleSuite()
            leggiMusica()
            leggiNotizie()
            leggiOroscopo()
        }
    }

    fun tic() {
        adesso = LocalDateTime.now()
        viewModelScope.launch { leggiMusica(); if (System.currentTimeMillis() - suiteAlle > 60_000L) leggiSuite() }
    }

    private var suiteAlle = 0L

    /** Eurise Telefono risponde: «Ti hanno cercato» non dipende dalle notifiche. */
    val chiamateDallaSuite: Boolean get() = suite.telefono

    /** La prima app di un gruppo (per l'icona «In ascolto» quando non suona niente). */
    fun apriGruppo(id: String) { gruppi[id].orEmpty().firstOrNull()?.let { apri(it) } }

    private suspend fun leggiSuite() {
        suiteAlle = System.currentTimeMillis()
        suite = withContext(Dispatchers.IO) { DallaSuite.leggi(contesto) }
        unisci()
    }

    /**
     * Notifiche e app della suite insieme: dove Telefono o Email rispondono, le loro notifiche non contano (la lista della
     * suite resta anche dopo averle aperte, e ha il numero o l'email per rispondere da qui).
     */
    private fun unisci() {
        val tel = PeopleContract.packageOf(contesto, PeopleContract.App.Phone)
        val mail = PeopleContract.packageOf(contesto, PeopleContract.App.Mail)
        val restano = notifiche.filter { n -> !(suite.telefono && n.pacchetto == tel) && !(suite.posta && n.pacchetto == mail) }
        avvisi = (suite.avvisi + restano).sortedByDescending { it.quando }
    }

    /** Solo con la scheda Personale davanti, e al più ogni venti minuti: le legge l'app Eurise, con le sue regole. */
    private suspend fun leggiNotizie() {
        val ora = System.currentTimeMillis()
        if (!haBolla(TipoBolla.Notizie) || !giornata.collegata || ora - notizieAlle < 20 * 60_000L) return
        notizieAlle = ora
        notizie = withContext(Dispatchers.IO) { LettoreGiornata.notizie(contesto, BuildConfig.HUB_PACKAGE) }
    }

    /** Come le notizie: solo con la scheda Personale davanti, al più ogni mezz'ora (o subito se cambi segno). */
    private suspend fun leggiOroscopo(segno: Int? = null) {
        val ora = System.currentTimeMillis()
        if (segno == null && (!haBolla(TipoBolla.Oroscopo) || !giornata.collegata || ora - oroscopoAlle < 30 * 60_000L)) return
        oroscopoAlle = ora
        oroscopo = withContext(Dispatchers.IO) { LettoreGiornata.oroscopo(contesto, BuildConfig.HUB_PACKAGE, segno) }
    }

    fun cambiaSegno(segno: Int) { viewModelScope.launch { leggiOroscopo(segno) } }

    private suspend fun leggiMusica() {
        brano = if (ascolto) withContext(Dispatchers.Default) { runCatching { Musica.brano(contesto) }.getOrNull() } else null
        val b = brano
        if (b != null && b.chiave != testoDi && haBolla(TipoBolla.Ascolto)) leggiTesto(b)
    }

    /** Il testo della canzone che suona (dall'app Eurise, servizio «Testi delle canzoni»); null se non c'è. */
    var testo by mutableStateOf<eu.eurise.postazione.data.Tempi.Testo?>(null); private set
    /** Il servizio «Testi delle canzoni» è spento nel centro privacy dell'app Eurise (la bolla lo dice, una riga). */
    var testoSpento by mutableStateOf(false); private set
    /** L'app Eurise ha cercato ma il testo di questa canzone non c'è. */
    var testoAssente by mutableStateOf(false); private set
    private var testoDi: String? = null

    private suspend fun leggiTesto(b: Brano) {
        testoDi = b.chiave
        testo = null
        testoAssente = false
        val r = withContext(Dispatchers.IO) { LettoreGiornata.testo(contesto, BuildConfig.HUB_PACKAGE, b) }
        if (testoDi != b.chiave) return
        if (r == null) { testoSpento = false; testoDi = null; return }
        testoSpento = r.first == eu.eurise.core.suite.PostazioneContract.B_OFF
        testo = eu.eurise.postazione.data.Tempi.leggiLrc(r.second).takeIf { !it.vuoto }
        testoAssente = !testoSpento && testo == null
    }

    /** Mentre la bolla della musica si vede: rilegge ogni pochi secondi (canzone nuova, pausa presa da fuori). */
    fun ticMusica() { viewModelScope.launch { leggiMusica() } }

    fun musica(comando: Musica.Comando) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { runCatching { Musica.comando(contesto, comando) } }
            delay(400)
            leggiMusica()
        }
    }

    fun vaiA(ms: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { runCatching { Musica.vaiA(contesto, ms) } }
            delay(300)
            leggiMusica()
        }
    }

    fun suonaInCoda(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { runCatching { Musica.suona(contesto, id) } }
            delay(500)
            leggiMusica()
        }
    }

    private fun ricalcolaGruppi() {
        val chiavi = app.map { it.chiave }
        val insieme = chiavi.toSet()
        gruppi = dock.associate { c -> c.id to appDi(c, chiavi, insieme) }
        ricalcolaMusica(chiavi)
        disposizioni = pagine.associate { p -> p.id to Disposizione.leggi(prefs.getString(K_PAGINA_GRIGLIA + p.id, null)) } +
            linguette.associate { l -> Griglia.bolla(l.id).let { it to leggiDisposizione(it) } } +
            (Griglia.HOME to leggiDisposizione(Griglia.HOME))
        val riempi = prefs.getString(K_PAGINA_RIEMPI, null)
        appPagine = pagine.associate { p ->
            val lette = Griglia.leggi(prefs.getString(K_PAGINA_APP + p.id, null), insieme) ?: emptyList()
            // La pagina «App» di partenza: le più usate, quante ne stanno in uno schermo, appena l'elenco delle app c'è.
            if (p.id == riempi && chiavi.isNotEmpty()) {
                val d = disposizioni[p.id] ?: Disposizione()
                val piene = Griglia.riempi(lette, piuUsate(d.colonne * d.righe))
                prefs.edit().putString(K_PAGINA_APP + p.id, Griglia.scrivi(piene)).remove(K_PAGINA_RIEMPI).apply()
                p.id to piene
            } else p.id to lette
        } + linguette.associate { l ->
            // La bolla «Le mie app» di ogni linguetta: solo le app scelte, nessun riempimento da solo.
            Griglia.bolla(l.id).let { it to (Griglia.leggi(prefs.getString(K_PAGINA_APP + it, null), insieme) ?: emptyList()) }
        } + (Griglia.HOME to (Griglia.leggi(prefs.getString(K_PAGINA_APP + Griglia.HOME, null), insieme) ?: emptyList()))
    }

    private fun leggiDisposizione(id: String): Disposizione = prefs.getString(K_PAGINA_GRIGLIA + id, null).let {
        when {
            Griglia.eBolla(id) -> Disposizione.leggi(it, Disposizione.BOLLA, Disposizione.RIGHE_BOLLA)
            Griglia.eHome(id) -> Disposizione.leggi(it, Disposizione.HOME, Disposizione.RIGHE_BOLLA)
            else -> Disposizione.leggi(it)
        }
    }

    /** Le misure della griglia [id] (pagina o bolla «Le mie app»), quelle di partenza se non sono mai state cambiate. */
    fun disposizioneDi(id: String): Disposizione =
        disposizioni[id] ?: when { Griglia.eBolla(id) -> Disposizione.BOLLA; Griglia.eHome(id) -> Disposizione.HOME; else -> Disposizione() }

    /**
     * Una bolla chiede di scegliere un'app nel cassetto (`pagina:bolla.<linguetta>`): la Postazione apre il cassetto e
     * la richiesta si svuota ([sceltaAperta]).
     */
    var sceltaChiesta by mutableStateOf<String?>(null); private set
    fun scegliAppPer(g: String) { sceltaChiesta = g }
    fun sceltaAperta() { sceltaChiesta = null }

    /** Le app musicali per la fila della bolla Ascolto ([AppMusica]). */
    var appMusica by mutableStateOf<List<String>>(emptyList()); private set

    private fun ricalcolaMusica(chiavi: List<String>) {
        val gruppo = gruppi[Gruppo.Musica.name] ?: Gruppi.risolvi(Gruppo.Musica.predefinite, chiavi, ruoli)
        viewModelScope.launch {
            val lettori = withContext(Dispatchers.Default) {
                runCatching {
                    val pm = contesto.packageManager
                    AppMusica.SERVIZI.flatMap { azione -> pm.queryIntentServices(Intent(azione), 0).map { it.serviceInfo.packageName } }.toSet()
                }.getOrDefault(emptySet())
            }
            appMusica = AppMusica.scegli(chiavi, gruppo, lettori)
        }
    }

    private fun appDi(c: Categoria, chiavi: List<String>, insieme: Set<String>): List<String> =
        Gruppi.leggi(prefs.getString(K_GRUPPO + c.id, null), insieme) ?: Gruppi.risolvi(c.pronta?.predefinite.orEmpty(), chiavi, ruoli)

    private fun salva(id: String, lista: List<String>) {
        prefs.edit().putString(K_GRUPPO + id, Gruppi.scrivi(lista)).apply()
        gruppi = gruppi + (id to lista)
    }

    fun categoria(id: String): Categoria? = dock.firstOrNull { it.id == id }
    fun preferita(id: String, chiave: String) = salva(id, Gruppi.preferita(gruppi[id].orEmpty(), chiave))
    fun aggiungi(id: String, chiave: String) = salva(id, Gruppi.aggiungi(gruppi[id].orEmpty(), chiave))
    fun togli(id: String, chiave: String) = salva(id, Gruppi.togli(gruppi[id].orEmpty(), chiave))

    /** Cambia nome e icona della categoria [id], o la sostituisce con un'altra già pronta (che porta le sue app). */
    fun modificaCategoria(id: String, nuova: Categoria) {
        dock = Gruppi.sostituisci(dock, id, nuova)
        prefs.edit().putString(K_DOCK, Gruppi.scriviDock(dock)).apply()
        ricalcolaGruppi()
    }

    fun spostaCategoria(id: String, verso: Int) {
        dock = Gruppi.sposta(dock, id, verso)
        prefs.edit().putString(K_DOCK, Gruppi.scriviDock(dock)).apply()
    }

    // Categorie (fino a dieci: le prime otto nella dock, tutte nel cassetto a destra)

    /** Una categoria nuova in fondo; il suo id, o null se sono già dieci. */
    fun nuovaCategoria(nome: String, icona: String): String? {
        val (d, c) = Gruppi.aggiungiCategoria(dock, nome, icona, "c" + System.currentTimeMillis()) ?: return null
        dock = d
        prefs.edit().putString(K_DOCK, Gruppi.scriviDock(dock)).putString(K_GRUPPO + c.id, "").apply()
        ricalcolaGruppi()
        return c.id
    }

    fun togliCategoria(id: String) {
        dock = Gruppi.togliCategoria(dock, id)
        prefs.edit().putString(K_DOCK, Gruppi.scriviDock(dock)).apply()
        ricalcolaGruppi()
    }

    /** Sposta (o copia) più app insieme da una categoria a un'altra; [da] null = dall'elenco A–Z (si aggiungono). */
    fun spostaApp(chiavi: List<String>, da: String?, a: String, copia: Boolean) {
        val nuovi = Gruppi.spostaApp(gruppi, chiavi, da, a, copia)
        prefs.edit().apply { nuovi.forEach { (id, l) -> if (l != gruppi[id]) putString(K_GRUPPO + id, Gruppi.scrivi(l)) } }.apply()
        gruppi = nuovi
    }

    fun togliApp(chiavi: List<String>, da: String) = salva(da, gruppi[da].orEmpty().filter { it !in chiavi })

    /** Toglie le webapp dalla Postazione (restano nel browser che le ha create) e rilegge l'elenco delle app. */
    fun togliWebapp(chiavi: List<String>) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { chiavi.filter { Webapp.eWebapp(it) }.forEach { telefono.togliWebapp(it) } }
            app = withContext(Dispatchers.Default) { telefono.app() }
            ricalcolaGruppi()
        }
    }

    // Linguette e bolle

    /**
     * «Da rispondere»: messaggi e mail e anche le chiamate perse (richiesta del proprietario, 29 novembre 2026), dalla
     * più recente; le chiamate no se la linguetta ha già «Ti hanno cercato», per non vederle due volte.
     */
    fun daRispondere(l: Linguetta): List<Avviso> {
        val conChiamate = !Pagine.contiene(bolleDi(l), TipoBolla.Cercato)
        return avvisi.filter { !it.chiamata || conChiamate }.sortedByDescending { it.quando }
    }

    fun bolleDi(l: Linguetta): List<Bolla> = bolle[l.id] ?: Pagine.bolleIniziali(l.tipo)
    private fun haBolla(t: TipoBolla) = Pagine.contiene(bolleDi(attiva), t)

    private fun salvaBolle(l: Linguetta, b: List<Bolla>) {
        bolle = bolle + (l.id to b)
        prefs.edit().putString(K_BOLLE + l.id, Pagine.scriviBolle(b)).apply()
        if (Pagine.contiene(b, TipoBolla.Notizie) || Pagine.contiene(b, TipoBolla.Oroscopo)) viewModelScope.launch { leggiNotizie(); leggiOroscopo() }
    }

    fun aggiungiBolla(l: Linguetta, t: TipoBolla) {
        if (!Pagine.contiene(bolleDi(l), t)) salvaBolle(l, bolleDi(l) + Bolla(t, if (t == TipoBolla.Meteo || t == TipoBolla.Ascolto || t == TipoBolla.Salute) Misura.Piccola else Misura.Larga))
        if (t.suite != null) viewModelScope.launch { lette.remove(t); leggiBolleSuite() }
    }
    /** Toglie la bolla [t] (se è unita, tutte le sue parti). */
    fun togliBolla(l: Linguetta, t: TipoBolla) {
        val via = bolleDi(l).firstOrNull { it.tipo == t } ?: return
        if (TipoBolla.Widget in via.parti) eu.eurise.postazione.ui.Widget.togli(contesto, l.id)
        salvaBolle(l, bolleDi(l).filter { it.tipo != t })
    }

    /** Unisce la bolla [t] alla seguente: una bolla sola (si divide di nuovo con [dividiBolla]). */
    fun unisciBolla(l: Linguetta, t: TipoBolla) = salvaBolle(l, Pagine.unisci(bolleDi(l), t))
    fun dividiBolla(l: Linguetta, t: TipoBolla) = salvaBolle(l, Pagine.dividi(bolleDi(l), t))
    fun misuraBolla(l: Linguetta, t: TipoBolla) = salvaBolle(l, bolleDi(l).map { if (it.tipo == t) it.copy(misura = Pagine.prossimaMisura(it.misura)) else it })
    fun spostaBolla(l: Linguetta, t: TipoBolla, verso: Int) = salvaBolle(l, Pagine.sposta(bolleDi(l), t, verso))

    private fun salvaLinguette(nuove: List<Linguetta>) {
        linguette = nuove
        prefs.edit().putString(K_LINGUETTE, Pagine.scriviLinguette(nuove)).apply()
    }

    fun aggiungiLinguetta(nome: String): Linguetta? {
        if (linguette.size >= Pagine.MAX_LINGUETTE) return null
        val l = Linguetta("l" + System.currentTimeMillis(), nome.trim().take(20), Tipo.Libera)
        salvaLinguette(linguette + l)
        scegli(l)
        return l
    }

    fun rinominaLinguetta(l: Linguetta, nome: String) = salvaLinguette(linguette.map { if (it.id == l.id) it.copy(nome = nome.trim().take(20)) else it })
    fun tipoLinguetta(l: Linguetta, t: Tipo) = salvaLinguette(linguette.map { if (it.id == l.id) it.copy(tipo = t) else it })
    fun spostaLinguetta(l: Linguetta, verso: Int) = salvaLinguette(Pagine.sposta(linguette, linguette.indexOfFirst { it.id == l.id }, verso))

    fun togliLinguetta(l: Linguetta) {
        if (linguette.size <= 1) return
        salvaLinguette(linguette.filter { it.id != l.id })
        bolle = bolle - l.id
        val griglia = Griglia.bolla(l.id)
        appPagine = appPagine - griglia
        disposizioni = disposizioni - griglia
        prefs.edit().remove(K_BOLLE + l.id).remove(K_PAGINA_APP + griglia).remove(K_PAGINA_GRIGLIA + griglia).apply()
        if (manuale == l.id) { manuale = null; autoAllaScelta = null; prefs.edit().remove(K_MANUALE_ID).remove(K_AUTO).apply() }
    }

    // Pagine a sinistra della Home

    fun nuovaPagina(nome: String): Pagina? {
        if (pagine.size >= Pagine.MAX_PAGINE) return null
        val p = Pagina("p" + System.currentTimeMillis(), nome.trim().take(24), ai)
        salvaPagine(pagine + p)
        return p
    }

    private fun salvaPagine(nuove: List<Pagina>) {
        pagine = nuove
        prefs.edit().putString(K_PAGINE, Pagine.scriviPagine(nuove)).apply()
        ricalcolaGruppi()
    }

    fun rinominaPagina(p: Pagina, nome: String) = salvaPagine(pagine.map { if (it.id == p.id) it.copy(nome = nome.trim().take(24)) else it })
    fun aiPagina(p: Pagina, a: Ai) = salvaPagine(pagine.map { if (it.id == p.id) it.copy(ai = a) else it })
    fun spostaPagina(p: Pagina, verso: Int) = salvaPagine(Pagine.sposta(pagine, pagine.indexOfFirst { it.id == p.id }, verso))

    fun togliPagina(p: Pagina) {
        prefs.edit().remove(K_PAGINA_APP + p.id).remove(K_PAGINA_GRIGLIA + p.id).apply()
        salvaPagine(pagine.filter { it.id != p.id })
    }

    /** Cambia le caselle della pagina [id] e le salva. */
    private fun griglia(id: String, cambia: (List<Casella>) -> List<Casella>) {
        val l = cambia(appPagine[id].orEmpty())
        appPagine = appPagine + (id to l)
        prefs.edit().putString(K_PAGINA_APP + id, Griglia.scrivi(l)).apply()
    }

    fun aggiungiAPagina(id: String, chiave: String) = griglia(id) { Griglia.aggiungi(it, chiave) }
    fun togliDaPagina(id: String, chiave: String) = griglia(id) { Griglia.togli(it, chiave) }
    /** Trascinamento su «Togli»: l'app o la cartella intera ([Griglia.togliCasella]). */
    fun togliCasellaDaPagina(id: String, casella: String) = griglia(id) { Griglia.togliCasella(it, casella) }
    fun spostaInPagina(id: String, casella: String, verso: Int) = griglia(id) { Griglia.sposta(it, casella, verso) }
    fun nuovaCartella(id: String, chiave: String, nome: String) = griglia(id) { Griglia.nuovaCartella(it, chiave, nome, Griglia.CARTELLA + System.currentTimeMillis()) }
    fun inCartella(id: String, chiave: String, cartella: String) = griglia(id) { Griglia.inCartella(it, chiave, cartella) }
    fun fuoriDaCartella(id: String, cartella: String, chiave: String) = griglia(id) { Griglia.fuori(it, cartella, chiave) }
    fun spostaInCartella(id: String, cartella: String, chiave: String, verso: Int) = griglia(id) { Griglia.spostaDentro(it, cartella, chiave, verso) }
    fun sciogliCartella(id: String, cartella: String) = griglia(id) { Griglia.sciogli(it, cartella) }
    /** Trascinamento: la casella al posto [indice] della griglia [id]. */
    fun mettiInPagina(id: String, casella: String, indice: Int) = griglia(id) { Griglia.metti(it, casella, indice) }
    /** Trascinamento: l'app sopra un'altra (cartella nuova) o sopra una cartella (ci entra). */
    fun unisciInPagina(id: String, app: String, su: String) = griglia(id) { Griglia.unisci(it, app, su, Griglia.CARTELLA + System.currentTimeMillis()) }
    fun rinominaCartella(id: String, cartella: String, nome: String) = griglia(id) { Griglia.rinomina(it, cartella, nome) }

    /** Aggiunge in fondo alla pagina le più usate che mancano, quante ne stanno in uno schermo. */
    fun riempiConPiuUsate(id: String) {
        val d = disposizioneDi(id)
        griglia(id) { Griglia.riempi(it, piuUsate(d.colonne * d.righe)) }
    }

    /** Le app già sulla pagina di `pagina:<id>` o `cartella:<pagina>|<cartella>`: non si ripropongono. */
    fun giaSullaPagina(g: String): Set<String> =
        Griglia.tutte(appPagine[g.removePrefix("pagina:").removePrefix("cartella:").substringBefore('|')].orEmpty()).toSet()

    /** Il nome della cartella di `<pagina>|<cartella>`. */
    fun nomeCartella(g: String): String {
        val pagina = g.substringBefore('|')
        val cartella = g.substringAfter('|', "")
        return (appPagine[pagina].orEmpty().firstOrNull { it.id == cartella } as? Casella.Cartella)?.nome.orEmpty()
    }

    fun disponi(id: String, d: Disposizione) {
        disposizioni = disposizioni + (id to d)
        prefs.edit().putString(K_PAGINA_GRIGLIA + id, Disposizione.scrivi(d)).apply()
    }

    /**
     * Dove finisce un'app scelta nel cassetto per una pagina: `pagina:<id>` sulla pagina, `cartella:<pagina>|<cartella>`
     * dentro una cartella.
     */
    /** C'è il Browser Eurise: un sito si può aggiungere come webapp. */
    val webappPossibili: Boolean get() = telefono.browserEurise() != null

    fun aggiungiPer(g: String, chiave: String) {
        when {
            g.startsWith("pagina:") -> aggiungiAPagina(g.removePrefix("pagina:"), chiave)
            g.startsWith("cartella:") -> {
                val (pagina, cartella) = g.removePrefix("cartella:").split('|', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
                griglia(pagina) { l -> Griglia.inCartella(Griglia.aggiungi(l, chiave), chiave, cartella) }
            }
            else -> aggiungi(g, chiave)
        }
    }

    /** L'AI dello swipe dal basso: quella della pagina, o la preferita sulla Home. */
    fun aiDi(paginaId: String?): Ai = pagine.firstOrNull { it.id == paginaId }?.ai ?: ai

    // Gesti

    fun impostaGesto(g: Gesto, azione: String) {
        if (!Azioni.valida(azione)) return
        gesti = gesti + (g to azione)
        prefs.edit().putString(K_GESTO + g.name, azione).apply()
    }

    /** Le funzioni dei gesti che non riguardano la schermata (quelle le fa la schermata: cerca, AI, tutte le app). */
    fun funzione(azione: String): Boolean = when {
        Azioni.eApp(azione) -> apri(Azioni.chiave(azione))
        azione == Azioni.TELEFONO -> telefono.avvia(Intent(Intent.ACTION_DIAL))
        azione == Azioni.FOTOCAMERA -> telefono.avvia(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        azione == Azioni.NOTA -> apriSezione("notes")
        azione == Azioni.SCANNER -> apriSezione("scanner")
        azione == Azioni.FARMACI -> apriSezione("medicines")
        azione == Azioni.VOCE -> listOf("eu.eurise.voice", "eu.eurise.voice.debug").firstNotNullOfOrNull { telefono.avviaPacchetto(it) }?.let { telefono.avvia(it) } ?: false
        azione == Azioni.TORCIA -> cambiaTorcia()
        else -> false
    }

    /** La torcia: accesa o spenta con il flash della fotocamera posteriore (nessun permesso: solo il flash). */
    private fun cambiaTorcia(): Boolean = runCatching {
        val cm = contesto.getSystemService(android.hardware.camera2.CameraManager::class.java)
        val id = cm.cameraIdList.firstOrNull { c ->
            val k = cm.getCameraCharacteristics(c)
            k.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                k.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
        } ?: return false
        cm.setTorchMode(id, !torcia)
        torcia = !torcia
        true
    }.getOrDefault(false)

    // «Ti hanno cercato» e «Da rispondere»: lo swipe

    fun richiama(a: Avviso) {
        if (a.numero.isNotEmpty()) DallaSuite.richiama(contesto, a.numero) else Ascolto.richiama(contesto, a)
    }

    /** Come toccare la notifica (o aprire l'email in Eurise Email); se non si può, si apre l'app. */
    fun apriAvviso(a: Avviso) {
        val fatto = when {
            a.rifMail.isNotEmpty() -> DallaSuite.apriMail(contesto, a)
            a.numero.isNotEmpty() -> { funzione(Azioni.TELEFONO); true }
            else -> Ascolto.apri(contesto, a)
        }
        if (!fatto) app.firstOrNull { it.pacchetto == a.pacchetto }?.let { apri(it.chiave) }
    }

    /** Si può rispondere da qui: con l'azione «Rispondi» della notifica, con un SMS (chiamate perse) o scrivendo l'email. */
    fun puoRispondere(a: Avviso): Boolean = a.rispondi != null || a.numero.isNotEmpty() || a.rifMail.isNotEmpty()

    /** La risposta scritta da te; vero se è partita (l'email si apre in scrittura, l'invio lo fai tu). */
    fun rispondi(a: Avviso, testo: String, fatto: (Boolean) -> Unit) {
        if (testo.isBlank()) return
        when {
            a.rispondi != null -> fatto(Ascolto.rispondi(contesto, a, testo))
            a.rifMail.isNotEmpty() -> { DallaSuite.rispondiMail(contesto, a, testo); fatto(true) }
            a.numero.isNotEmpty() -> viewModelScope.launch {
                val ok = withContext(Dispatchers.IO) { DallaSuite.sms(contesto, a.numero, testo) }
                if (!ok) telefono.avvia(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", a.numero, null)).putExtra("sms_body", testo))
                fatto(ok)
            }
        }
    }

    /** I messaggi: l'app Messaggi della suite o quella degli SMS del telefono (prima della categoria Comunica). */
    fun apriComunica() {
        val lista = gruppi[Gruppo.Comunica.name].orEmpty()
        val sms = ruoli["sms"]
        (lista.firstOrNull { it.startsWith("eu.eurise.messages") || it.substringBefore('/') == sms } ?: lista.firstOrNull())?.let { apri(it) }
    }

    /**
     * «Vista» (o la × sulla riga): esce dalla lista. Una chiamata esce anche da «Da richiamare» del Telefono, un'email si
     * segna come letta in Eurise Email; una notifica si toglie (o si segna come letta, se l'app lo offre).
     */
    fun vista(a: Avviso) {
        when {
            a.numero.isNotEmpty() -> {
                DallaSuite.nascondi(contesto, a, perUnOra = false)
                viewModelScope.launch(Dispatchers.IO) { runCatching { PeopleContract.dismissCallBack(contesto, a.numero, a.quando) } }
            }
            a.rifMail.isNotEmpty() -> {
                DallaSuite.nascondi(contesto, a, perUnOra = false)
                viewModelScope.launch(Dispatchers.IO) { runCatching { PeopleContract.markMailSeen(contesto, a.rifMail) } }
            }
            a.letto != null -> { runCatching { a.letto.actionIntent.send() }; Ascolto.vista(a) }
            else -> Ascolto.vista(a)
        }
        togliDallaLista(a)
    }

    /** «Archivia» della notifica (di solito della posta). */
    fun archivia(a: Avviso) {
        runCatching { a.archivia?.actionIntent?.send() }
        Ascolto.vista(a)
        togliDallaLista(a)
    }

    /** Si può eliminare: un'email di Eurise Email (va nel Cestino) o una notifica che offre «Elimina». */
    fun eliminabile(a: Avviso): Boolean = a.rifMail.isNotEmpty() || a.elimina != null

    /**
     * «Elimina» nella bolla, dopo il secondo tocco: l'email di Eurise Email va nel Cestino della casella (porta `trash`,
     * solo suite); per le altre si usa l'«Elimina» della notifica (per esempio un SMS di Eurise Messaggi o un'email di Gmail).
     */
    fun elimina(a: Avviso) {
        when {
            a.rifMail.isNotEmpty() -> {
                DallaSuite.nascondi(contesto, a, perUnOra = false)
                viewModelScope.launch(Dispatchers.IO) { runCatching { PeopleContract.trashMail(contesto, a.rifMail) } }
            }
            a.elimina != null -> { runCatching { a.elimina.actionIntent.send() }; Ascolto.vista(a) }
            else -> return
        }
        togliDallaLista(a)
    }

    /** Tutte le righe di una bolla via, con un tocco. */
    fun vistaTutte(chiamate: Boolean) { avvisi.filter { it.chiamata == chiamate }.forEach { vista(it) } }

    fun piuTardi(a: Avviso) {
        if (a.dallaSuite) DallaSuite.nascondi(contesto, a, perUnOra = true) else Ascolto.piuTardi(a)
        togliDallaLista(a)
    }

    private fun togliDallaLista(a: Avviso) {
        suite = DallaSuite.Letto(suite.avvisi.filter { it.chiave != a.chiave }, suite.telefono, suite.posta)
        notifiche = notifiche.filter { it.chiave != a.chiave }
        unisci()
    }

    /** «Da fare»: una cosa da fare per oggi nell'app Eurise («Richiamare Giulia»), e l'avviso si toglie. */
    fun daFare(a: Avviso, frase: String? = null) {
        val chi = a.titolo.ifBlank { nomeDelPacchetto(a.pacchetto) }
        val titolo = frase?.let { "$chi: " + it.lineSequence().first().take(90) }
            ?: contesto.getString(if (a.chiamata) R.string.cosa_richiamare else R.string.cosa_rispondere, chi)
        vista(a)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LettoreGiornata.aggiungiCosa(contesto, BuildConfig.HUB_PACKAGE, titolo) }
            giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
        }
    }

    /** Un sito in un gruppo; falso se l'indirizzo non è un indirizzo web. */
    fun aggiungiSito(g: String, indirizzo: String, nomeSito: String, webapp: Boolean = false): Boolean {
        val pulito = Siti.normalizza(indirizzo) ?: return false
        val chiave = Siti.chiave(pulito)
        prefs.edit().putString(K_SITO + chiave, nomeSito.trim().ifEmpty { Siti.nomeDa(pulito) }).putBoolean(K_SITO_APP + chiave, webapp).apply()
        aggiungiPer(g, chiave)
        return true
    }

    /** Apre un'app o un sito e se lo ricorda per «Più usate» e «Recenti». */
    fun apri(chiave: String): Boolean {
        val ok = when {
            Siti.eSito(chiave) && prefs.getBoolean(K_SITO_APP + chiave, false) -> telefono.apriWebapp(Siti.indirizzo(chiave), nomeDi(chiave))
            Siti.eSito(chiave) -> telefono.apriSito(Siti.indirizzo(chiave))
            else -> telefono.apri(chiave)
        }
        if (ok && !Siti.eSito(chiave)) {
            usi = usi + (chiave to (usi[chiave] ?: 0) + 1)
            recenti = (listOf(chiave) + recenti.filter { it != chiave }).take(8)
            prefs.edit().putString(K_USI, Usi.scrivi(usi)).putString(K_RECENTI, recenti.joinToString("\n")).apply()
        }
        return ok
    }

    fun piuUsate(n: Int): List<String> = Usi.piuUsate(usi, app.map { it.chiave }, n)

    /** Le app che servono adesso: le ultime aperte. */
    fun perAdesso(n: Int): List<String> = recenti.filter { !Siti.eSito(it) }.take(n)

    fun scegli(l: Linguetta) {
        adesso = LocalDateTime.now()
        if (l.id == linguettaAuto().id) { manuale = null; autoAllaScelta = null } else { manuale = l.id; autoAllaScelta = Schede.automatica(adesso) }
        prefs.edit().putString(K_MANUALE_ID, manuale).putString(K_AUTO, autoAllaScelta?.name).apply()
        viewModelScope.launch { leggiNotizie(); leggiOroscopo() }
    }

    fun tornaAutomatica() = scegli(linguettaAuto())

    /**
     * «Chiudi la giornata»: con [rimanda] le cose aperte passano a domani; con [silenzio] le notifiche della posta e
     * delle app del gruppo Lavoro si rimandano da sole fino alle 8:30; poi la scheda Personale.
     */
    fun chiudiGiornata(rimanda: Boolean, silenzio: Boolean) {
        chiusa = LocalDate.now().toString()
        prefs.edit().putString(K_CHIUSA, chiusa).apply()
        if (silenzio && ascolto) {
            val ora = LocalDateTime.now()
            val mattina = (if (ora.hour < 8 || (ora.hour == 8 && ora.minute < 30)) ora.toLocalDate() else ora.toLocalDate().plusDays(1)).atTime(8, 30)
            pausaFino = mattina.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            Ascolto.pausa(contesto, appDiLavoro(), pausaFino)
        }
        viewModelScope.launch {
            if (rimanda) {
                withContext(Dispatchers.IO) { LettoreGiornata.rimanda(contesto, BuildConfig.HUB_PACKAGE) }
                giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
            }
            if (rimanda || silenzio) linguette.firstOrNull { it.tipo == Tipo.Personale }?.let { scegli(it) }
        }
    }

    /** Le app che vanno in pausa la sera: quelle del gruppo Lavoro e la posta del telefono. */
    private fun appDiLavoro(): Set<String> =
        (gruppi[Gruppo.Lavoro.name].orEmpty().filter { !Siti.eSito(it) }.map { it.substringBefore('/') } + listOfNotNull(ruoli["email"]))
            // Mai l'app Eurise: da lì arrivano i promemoria dei farmaci e gli avvisi delle riunioni.
            .filter { it != contesto.packageName && it != BuildConfig.HUB_PACKAGE }.toSet()

    fun finePausa() {
        pausaFino = 0L
        Ascolto.pausa(contesto, emptySet(), 0L)
    }

    /** «Mettile lì»: le prime cose da fare prendono un orario dentro lo spazio libero. */
    fun mettiNelloSpazio(spazio: Intervallo) {
        // Le dosi dei farmaci hanno già il loro orario: non si spostano.
        val ids = giornata.cose.filter { !it.farmaco }.let { c -> c.take(Liberi.quante(spazio, c.size)) }.map { it.id }.toLongArray()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LettoreGiornata.metti(contesto, BuildConfig.HUB_PACKAGE, ids, spazio.inizio) }
            giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
        }
    }

    /** Fatta (o dose presa), a domani, eliminata: sparisce subito, poi si rilegge la giornata. */
    fun azioneCosa(c: Cosa, azione: String) {
        toccate = toccate + c.id
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LettoreGiornata.cosa(contesto, BuildConfig.HUB_PACKAGE, c.id, azione) }
            giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
            toccate = toccate - c.id
        }
    }

    fun eliminaImpegno(e: Impegno) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LettoreGiornata.eliminaImpegno(contesto, BuildConfig.HUB_PACKAGE, e.id) }
            giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
        }
    }

    /** Apre nell'app Eurise l'impegno, la cosa da fare (o i farmaci), la nota o il documento. */
    fun apriNellApp(tipo: String, id: Long, inizio: Long = 0L): Boolean {
        val intent = Intent(PostazioneContract.ACTION_OPEN)
            .setClassName(BuildConfig.HUB_PACKAGE, PostazioneContract.OPEN_ACTIVITY)
            .putExtra(PostazioneContract.EXTRA_KIND, tipo).putExtra(PostazioneContract.EXTRA_ID, id).putExtra(PostazioneContract.EXTRA_BEGIN, inizio)
        return telefono.avvia(intent)
    }

    fun apriImpegno(e: Impegno) {
        if (e.id <= 0L || !apriNellApp(PostazioneContract.KIND_EVENT, e.id, e.inizio)) apriSezione("calendar")
    }

    fun apriCosa(c: Cosa) {
        val ok = if (c.farmaco) apriNellApp(PostazioneContract.KIND_MEDICINES, 0L) else apriNellApp(PostazioneContract.KIND_TASK, c.id)
        if (!ok) apriSezione("tasks")
    }

    /** Una sezione dell'app Eurise (meteo, centro privacy, calendario…), con la sua schermata iniziale se è vecchia. */
    fun apriSezione(sezione: String): Boolean {
        val intent = Intent().setClassName(BuildConfig.HUB_PACKAGE, "eu.eurise.hub.MainActivity")
            .putExtra("eu.eurise.extra.SECTION", sezione)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return telefono.avvia(intent)
    }

    // La lente

    var trovate by mutableStateOf<List<Trovata>>(emptyList()); private set
    var persone by mutableStateOf<List<Persona>>(emptyList()); private set

    /** Cerca nell'app Eurise e nella rubrica (solo se i contatti sono accesi). Le app le filtra il cassetto. */
    suspend fun cerca(testo: String) {
        if (testo.trim().length < 2) { trovate = emptyList(); persone = emptyList(); return }
        val (t, p) = withContext(Dispatchers.IO) {
            LettoreGiornata.cerca(contesto, BuildConfig.HUB_PACKAGE, testo) to Rubrica.cerca(contesto, testo)
        }
        trovate = t; persone = p
    }

    fun apriPersona(p: Persona) {
        val suite = apriSezione("person:" + p.chiave)
        if (!suite) telefono.avvia(Intent(Intent.ACTION_VIEW, android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI, p.id)))
    }

    fun cercaSulWeb(testo: String) {
        val q = testo.trim()
        if (q.isEmpty()) return
        val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, q)
        val eurise = listOf("eu.eurise.browser", "eu.eurise.browser.debug").firstOrNull { telefono.avviaPacchetto(it) != null }
        if (eurise != null && telefono.avvia(Intent(intent).setPackage(eurise))) return
        if (!telefono.avvia(intent)) telefono.apriSito("https://duckduckgo.com/?q=" + android.net.Uri.encode(q))
    }

    /** Passa la domanda all'AI [scelta] (di base la preferita): Alfred sul telefono, le altre nel browser. */
    fun chiedi(testo: String, scelta: Ai = ai) {
        val q = testo.trim()
        if (scelta.sulTelefono) {
            val alfred = Intent().setClassName(BuildConfig.HUB_PACKAGE, "eu.eurise.hub.alfred.AlfredActivity").putExtra(Intent.EXTRA_TEXT, q)
            if (!telefono.avvia(alfred)) alfred()
        } else scelta.pagina(q)?.let { telefono.apriSito(it) }
    }

    fun preferisciAi(a: Ai) { ai = a; prefs.edit().putString(K_AI, a.name).apply() }

    fun chiediImpostazioni() { impostazioniRichieste++ }

    private fun leggiAuto(): Auto? {
        val quando = prefs.getLong(K_AUTO_QUANDO, 0L)
        if (quando == 0L) return null
        return Auto(Double.fromBits(prefs.getLong(K_AUTO_LAT, 0L)), Double.fromBits(prefs.getLong(K_AUTO_LON, 0L)), quando)
    }

    /** Segna il punto in cui sei come posto dell'auto. */
    fun segnaAuto() {
        if (cercoAuto) return
        cercoAuto = true; autoNonTrovata = false
        Posto.adesso(contesto) { dove ->
            cercoAuto = false
            if (dove == null) { autoNonTrovata = true } else {
                val a = Auto(dove.latitude, dove.longitude, System.currentTimeMillis())
                prefs.edit().putLong(K_AUTO_LAT, a.lat.toRawBits()).putLong(K_AUTO_LON, a.lon.toRawBits()).putLong(K_AUTO_QUANDO, a.quando).apply()
                auto = a
            }
        }
    }

    fun dimenticaAuto() {
        prefs.edit().remove(K_AUTO_LAT).remove(K_AUTO_LON).remove(K_AUTO_QUANDO).apply()
        auto = null
    }

    /** Le bolle della Scrivania lette dall'app Eurise, e quando (si rileggono al più ogni 10 minuti). */
    var dallaScrivania by mutableStateOf<Map<TipoBolla, BollaSuite>>(emptyMap()); private set
    private val lette = mutableMapOf<TipoBolla, Long>()

    private suspend fun leggiBolleSuite(forza: Boolean = false) {
        val ora = System.currentTimeMillis()
        val tipi = linguette.flatMap { bolleDi(it) }.flatMap { it.parti }.distinct().filter { it.suite != null }
            .filter { forza || ora - (lette[it] ?: 0L) > 10 * 60_000L }
        tipi.forEach { t ->
            lette[t] = ora
            val b = withContext(Dispatchers.IO) { LettoreGiornata.bolla(contesto, BuildConfig.HUB_PACKAGE, t.suite!!) } ?: return@forEach
            dallaScrivania = dallaScrivania + (t to b)
        }
    }

    /** Una riga di una bolla della Scrivania: un indirizzo web nel browser, il resto nell'app Eurise. */
    /**
     * Gli appuntamenti di un giorno toccato nel mese della bolla Calendario (dall'app Eurise, solo suite); null se l'app
     * Eurise non risponde. Un'app Eurise più vecchia risponde vuoto: allora le righe della bolla di quel giorno.
     */
    suspend fun appuntamentiDel(giorno: java.time.LocalDate, ripiego: List<RigaSuite>): List<RigaSuite> {
        val b = withContext(Dispatchers.IO) {
            LettoreGiornata.bolla(contesto, BuildConfig.HUB_PACKAGE, PostazioneContract.BUBBLE_CALENDAR_DAY + giorno.toEpochDay())
        }
        val zona = java.time.ZoneId.systemDefault()
        val suoi = ripiego.filter { r -> r.inizio > 0 && java.time.Instant.ofEpochMilli(r.inizio).atZone(zona).toLocalDate() == giorno }
        return b?.righe?.takeIf { it.isNotEmpty() } ?: suoi
    }

    /** Il Calendario dell'app Eurise (o quello del telefono) aperto su un giorno. */
    fun apriCalendarioIl(giorno: java.time.LocalDate) {
        val ms = giorno.atTime(9, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        telefono.apriSuiteO(
            BuildConfig.HUB_PACKAGE, "eu.eurise.hub.CalendarApp",
            Intent(Intent.ACTION_VIEW, android.provider.CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(ms.toString()).build()),
        )
    }

    fun apriRigaSuite(r: RigaSuite) {
        when (r.tipo) {
            PostazioneContract.B_LINK -> eu.eurise.postazione.data.Siti.normalizza(r.link)?.let { telefono.apriSito(it) }
            PostazioneContract.B_NONE -> Unit
            else -> apriNellApp(r.tipo, r.id, r.inizio)
        }
    }

    // Sveglia e timer (29 novembre 2026): il cronometro gira qui; il conto alla rovescia suona nell'app dell'orologio,
    // qui si ricorda solo quando finisce per mostrarne il tempo che resta. Tutto nelle preferenze private.

    var cronometro by mutableStateOf(eu.eurise.postazione.data.Cronometro.leggi(prefs.getString(K_CRONO, null))); private set
    fun cronometro(cambia: (eu.eurise.postazione.data.Cronometro) -> eu.eurise.postazione.data.Cronometro) {
        cronometro = cambia(cronometro)
        prefs.edit().putString(K_CRONO, cronometro.scrivi()).apply()
    }

    /** Quando finisce il conto alla rovescia partito dalla bolla (ms), 0 se non ce n'è. */
    var timerFine by mutableStateOf(prefs.getLong(K_TIMER, 0L).takeIf { it > System.currentTimeMillis() } ?: 0L); private set

    /** Fa partire nell'app dell'orologio un conto alla rovescia di [secondi]; vero se un'app l'ha preso. */
    fun contoAllaRovescia(secondi: Int, etichetta: String): Boolean {
        val ok = telefono.avvia(
            Intent(android.provider.AlarmClock.ACTION_SET_TIMER).putExtra(android.provider.AlarmClock.EXTRA_LENGTH, secondi)
                .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, etichetta),
        )
        if (ok) { timerFine = System.currentTimeMillis() + secondi * 1000L; prefs.edit().putLong(K_TIMER, timerFine).apply() }
        return ok
    }
    fun timerFinito() { timerFine = 0L; prefs.edit().remove(K_TIMER).apply() }

    /** «Promemoria»: una cosa da fare per oggi o una nota nell'app Eurise. */
    fun promemoria(testo: String, nota: Boolean, fatto: (Boolean) -> Unit) {
        val t = testo.trim()
        if (t.isEmpty()) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                if (nota) LettoreGiornata.aggiungiNota(contesto, BuildConfig.HUB_PACKAGE, t)
                else LettoreGiornata.aggiungiCosa(contesto, BuildConfig.HUB_PACKAGE, t)
            }
            if (ok && !nota) giornata = withContext(Dispatchers.IO) { LettoreGiornata.leggi(contesto, BuildConfig.HUB_PACKAGE) }
            fatto(ok)
        }
    }

    private suspend fun leggiAccento() {
        val (a, t) = withContext(Dispatchers.IO) {
            eu.eurise.postazione.data.AccentoSuite.leggi(contesto, BuildConfig.HUB_PACKAGE) to
                eu.eurise.postazione.data.AccentoSuite.tavolozza(contesto, BuildConfig.HUB_PACKAGE)
        }
        accentoSuite = a; tavolozza = t
    }

    /** Sceglie l'accento per tutta la suite: lo vedono subito anche la Scrivania e le altre app. */
    fun scegliAccentoSuite(nome: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { eu.eurise.postazione.data.AccentoSuite.scegli(contesto, BuildConfig.HUB_PACKAGE, nome) }?.let { accentoSuite = it }
        }
    }

    fun impostaAccento(a: Accento) { accento = a; prefs.edit().putString(K_ACCENTO, a.name).apply() }

    fun impostaNome(n: String) { nome = n.trim(); prefs.edit().putString(K_NOME, nome).apply() }
    fun impostaMancino(m: Boolean) { mancino = m; prefs.edit().putBoolean(K_MANCINO, m).apply() }

    fun impostaTemaIcone(t: String) {
        temaIcone = TemaIcone.valido(t)
        // Scelto di nuovo, un pacchetto si rilegge (può essere stato aggiornato).
        TemaIcone.pacchettoDi(temaIcone)?.let { eu.eurise.core.designsystem.icon.IconPacks.forget(it) }
        prefs.edit().putString(K_TEMA_ICONE, temaIcone).apply()
    }

    /** Alfred: l'app AI della suite se c'è, altrimenti l'assistente che il telefono usa. */
    fun alfred() {
        val ai = app.firstOrNull { it.pacchetto == "eu.eurise.ai" || it.pacchetto == "eu.eurise.ai.debug" }
        if (ai == null || !apri(ai.chiave)) telefono.avvia(Intent(Intent.ACTION_ASSIST))
    }

    fun nomeDi(chiave: String): String =
        if (Siti.eSito(chiave)) prefs.getString(K_SITO + chiave, null) ?: Siti.nomeDa(Siti.indirizzo(chiave))
        else app.firstOrNull { it.chiave == chiave }?.nome ?: chiave.substringAfterLast('.')

    fun nomeDelPacchetto(pacchetto: String): String = app.firstOrNull { it.pacchetto == pacchetto }?.nome ?: pacchetto

    private companion object {
        const val K_NOME = "nome"
        const val K_MANCINO = "mancino"
        const val K_TEMA_ICONE = "tema.icone"
        const val K_MANUALE_ID = "linguetta.manuale"
        const val K_LINGUETTE = "linguette"
        const val K_BOLLE = "bolle."
        const val K_PAGINE = "pagine"
        const val K_PAGINA_APP = "pagina.app."
        const val K_PAGINA_GRIGLIA = "pagina.griglia."
        const val K_PAGINA_APP_PRONTA = "pagina.app.pronta"
        const val K_PAGINA_RIEMPI = "pagina.riempi"
        const val K_GESTO = "gesto."
        const val K_AUTO = "scheda.auto"
        const val K_GRUPPO = "gruppo."
        const val K_DOCK = "dock"
        const val K_AI = "ai"
        const val K_SITO = "sito."
        const val K_SITO_APP = "sito.webapp."
        const val K_USI = "usi"
        const val K_RECENTI = "recenti"
        const val K_CHIUSA = "giornata.chiusa"
        const val K_ACCENTO = "accento"
        const val K_AUTO_LAT = "auto.lat"
        const val K_AUTO_LON = "auto.lon"
        const val K_AUTO_QUANDO = "auto.quando"
        const val K_CRONO = "orologio.cronometro"
        const val K_TIMER = "orologio.timer"
        const val K_OROLOGIO_IN_BOLLA = "orologio.in.bolla"
        const val K_FOGLIO = "foglio.alto."
    }
}
