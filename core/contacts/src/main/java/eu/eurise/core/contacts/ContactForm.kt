package eu.eurise.core.contacts

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Identity
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Un valore con il suo tipo di Android ([type], per esempio `Phone.TYPE_MOBILE`) e, per i tipi personalizzati, la sua
 * etichetta ([label]: «PEC», «Studio», «LinkedIn»…).
 */
data class Labeled(val value: String, val type: Int, val label: String = "")

/** Un indirizzo diviso nei suoi campi, come lo vuole la tavola RubNuovo: via, CAP, città, provincia, paese. */
data class Postal(
    val type: Int = StructuredPostal.TYPE_HOME,
    val label: String = "",
    val street: String = "",
    val postcode: String = "",
    val city: String = "",
    val region: String = "",
    val country: String = "",
    /** L'indirizzo scritto tutto insieme, quando arriva così (vecchi contatti, vCard): si mostra finché non si divide. */
    val formatted: String = "",
) {
    val blank: Boolean get() = listOf(street, postcode, city, region, country, formatted).all { it.isBlank() }

    /** «Via dell'Indipendenza 44, 40121 Bologna (BO), Italia». */
    fun oneLine(): String {
        if (listOf(street, postcode, city, region, country).all { it.isBlank() }) return formatted.trim()
        val citta = listOf(postcode.trim(), city.trim()).filter { it.isNotEmpty() }.joinToString(" ") +
            region.trim().takeIf { it.isNotEmpty() }?.let { if (it.length <= 3) " ($it)" else " · $it" }.orEmpty()
        return listOf(street.trim(), citta.trim(), country.trim()).filter { it.isNotEmpty() }.joinToString(", ")
    }
}

/** Dove sta un contatto: l'account della rubrica ([type] e [name]), o il telefono soltanto (tutti e due null). */
data class ContactAccount(val type: String?, val name: String?) {
    val local: Boolean get() = type.isNullOrEmpty()
    val key: String get() = "${type.orEmpty()}|${name.orEmpty()}"
}

/**
 * Il contatto completo come lo scrive l'editor della Rubrica (tavola RubNuovo, approvata il 17 novembre 2026): titolo,
 * nome diviso, soprannome, numeri ed email con l'etichetta (la PEC è un'email con l'etichetta «PEC»), indirizzi in campi,
 * azienda, reparto e ruolo, codice fiscale e partita IVA, date, siti e profili, persone legate, etichette, nota, suoneria
 * e foto. Tutto nei tipi di dato standard di Android, così viaggia con il contatto verso l'account scelto (Murena,
 * Nextcloud con DAVx⁵: vCard 4); codice fiscale e partita IVA nel tipo `Identity` con lo spazio [NS_CF] e [NS_VAT].
 */
data class ContactForm(
    val id: Long? = null,
    /** Il contatto «grezzo» che si modifica (uno solo, quello dell'account che lo tiene): gli altri restano intatti. */
    val rawId: Long? = null,
    val account: ContactAccount? = null,
    val prefix: String = "",
    val given: String = "",
    val middle: String = "",
    val family: String = "",
    val suffix: String = "",
    /** Il nome scritto tutto insieme (dai vecchi contatti o da chi chiama «Aggiungi in rubrica»): si divide all'apertura. */
    val display: String = "",
    val nickname: String = "",
    val phones: List<Labeled> = listOf(Labeled("", Phone.TYPE_MOBILE)),
    val emails: List<Labeled> = emptyList(),
    val addresses: List<Postal> = emptyList(),
    val company: String = "",
    val department: String = "",
    val jobTitle: String = "",
    val taxCode: String = "",
    val vat: String = "",
    /** Date: valore «aaaa-mm-gg» o «--mm-gg» (senza l'anno), tipo `Event.TYPE_*`. */
    val dates: List<Labeled> = emptyList(),
    val websites: List<Labeled> = emptyList(),
    /** Persone legate: il nome, tipo `Relation.TYPE_*`. */
    val relations: List<Labeled> = emptyList(),
    val labels: List<String> = emptyList(),
    val note: String = "",
    /** La suoneria della persona (indirizzo di Android), null = quella del telefono. */
    val ringtone: String? = null,
    /** Foto nuova già ridotta (JPEG), da scrivere al salvataggio; [photoRemoved] per toglierla. */
    val newPhoto: ByteArray? = null,
    val photoRemoved: Boolean = false,
    /** La foto che c'è già (solo da mostrare nell'editor). */
    val photoUri: android.net.Uri? = null,
) {
    /** «Avv. Giulia Ferri»: come lo mostra la rubrica. */
    val fullName: String get() = listOf(prefix, given, middle, family, suffix).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        .ifEmpty { display.trim() }

    val empty: Boolean get() = fullName.isBlank() && phones.all { it.value.isBlank() } && emails.all { it.value.isBlank() } && company.isBlank()

    companion object {
        const val NS_CF = "IT:CF"
        const val NS_VAT = "IT:PIVA"
        const val PEC = "PEC"

        /** I titoli proposti a pillole davanti al nome (tavola RubNuovo); se ne può scrivere un altro. */
        val TITLES = listOf("Dott.", "Dott.ssa", "Avv.", "Ing.", "Prof.", "Prof.ssa", "Arch.", "Geom.", "Rag.", "Sig.", "Sig.ra")

        /**
         * Divide un nome scritto tutto insieme: un titolo noto davanti, poi il primo nome e il resto come cognome.
         * «Avv. Giulia Ferri» → Avv. · Giulia · Ferri. Le società restano intere nel nome.
         */
        fun split(name: String): Triple<String, String, String> {
            var rest = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val title = rest.firstOrNull()?.takeIf { w -> TITLES.any { it.equals(w, true) } || w.equals("Dr.", true) }
            if (title != null) rest = rest.drop(1)
            return when (rest.size) {
                0 -> Triple(title.orEmpty(), "", "")
                1 -> Triple(title.orEmpty(), rest[0], "")
                else -> Triple(title.orEmpty(), rest[0], rest.drop(1).joinToString(" "))
            }
        }
    }
}

/** Lettura e scrittura del contatto completo nella rubrica di Android. Tutto su [Dispatchers.IO]. */
object ContactForms {
    private val MANAGED = listOf(
        StructuredName.CONTENT_ITEM_TYPE, Nickname.CONTENT_ITEM_TYPE, Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE,
        StructuredPostal.CONTENT_ITEM_TYPE, Organization.CONTENT_ITEM_TYPE, Note.CONTENT_ITEM_TYPE, Event.CONTENT_ITEM_TYPE,
        Website.CONTENT_ITEM_TYPE, Relation.CONTENT_ITEM_TYPE,
    )

    /** Da una bozza semplice (Aggiungi in rubrica, vCard, Alfred): il nome si divide, numeri ed email con il loro tipo. */
    fun from(d: ContactDraft): ContactForm {
        d.full?.let { return it.copy(id = d.id ?: it.id) }
        val (t, g, f) = ContactForm.split(d.name)
        return ContactForm(
            id = d.id, prefix = t, given = g, family = f, display = if (g.isEmpty()) d.name else "",
            phones = d.phones.filter { it.isNotBlank() }.map { Labeled(it.trim(), Phone.TYPE_MOBILE) }.ifEmpty { listOf(Labeled("", Phone.TYPE_MOBILE)) },
            emails = d.emails.filter { it.isNotBlank() }.map { e ->
                if (Fiscale.sembraPec(e)) Labeled(e.trim(), Email.TYPE_CUSTOM, ContactForm.PEC) else Labeled(e.trim(), Email.TYPE_HOME)
            },
            company = d.company, note = d.note,
            addresses = d.address.takeIf { it.isNotBlank() }?.let { listOf(Postal(formatted = it.trim())) }.orEmpty(),
        )
    }

    /**
     * Il contatto [contactId] da modificare. Si sceglie un solo contatto «grezzo» (il primo scrivibile: quello di Murena,
     * del telefono…), e si leggono solo i suoi dati: così le righe di WhatsApp o di un altro account non si duplicano.
     */
    suspend fun load(context: Context, contactId: Long): ContactForm? = withContext(Dispatchers.IO) {
        if (!Contacts.canRead(context)) return@withContext null
        val cr = context.contentResolver
        data class Raw(val id: Long, val type: String?, val name: String?, val readOnly: Boolean)
        val writable = writableTypes()
        // Alcune rubriche (Fairphone 6 con Android 16, 30 novembre 2026) non accettano la colonna «sola lettura» sulla
        // tavola dei contatti grezzi: si chiede con, e se la rubrica la rifiuta, senza; allora decide l'account (sola
        // lettura quello di un'app che non carica modifiche: WhatsApp, Signal, Telegram…).
        val sincroSoloLettura = readOnlyTypes()
        fun leggi(conColonna: Boolean): List<Raw> = cr.query(
            ContactsContract.RawContacts.CONTENT_URI,
            if (conColonna) arrayOf(ContactsContract.RawContacts._ID, ContactsContract.RawContacts.ACCOUNT_TYPE, ContactsContract.RawContacts.ACCOUNT_NAME,
                ContactsContract.RawContacts.RAW_CONTACT_IS_READ_ONLY)
            else arrayOf(ContactsContract.RawContacts._ID, ContactsContract.RawContacts.ACCOUNT_TYPE, ContactsContract.RawContacts.ACCOUNT_NAME),
            "${ContactsContract.RawContacts.CONTACT_ID} = ? AND ${ContactsContract.RawContacts.DELETED} = 0", arrayOf(contactId.toString()), null,
        )?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val tipo = c.getString(1)
                    add(Raw(c.getLong(0), tipo, c.getString(2), if (conColonna) c.getInt(3) == 1 else tipo != null && tipo in sincroSoloLettura))
                }
            }
        }.orEmpty()
        val raws = try { leggi(true) } catch (_: IllegalArgumentException) { runCatching { leggi(false) }.getOrDefault(emptyList()) }
        val raw = raws.firstOrNull { !it.readOnly && (it.type.isNullOrEmpty() || it.type in writable) } ?: raws.firstOrNull { !it.readOnly } ?: return@withContext null
        var f = ContactForm(id = contactId, rawId = raw.id, account = ContactAccount(raw.type, raw.name), phones = emptyList())
        val groups = groupTitles(cr, ContactAccount(raw.type, raw.name))
        val labels = ArrayList<String>()
        cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.MIMETYPE, "data1", "data2", "data3", "data4", "data5", "data6", "data7", "data8", "data9", "data10"),
            "${ContactsContract.Data.RAW_CONTACT_ID} = ?", arrayOf(raw.id.toString()), null,
        )?.use { c ->
            fun s(i: Int) = c.getString(i)?.trim().orEmpty()
            while (c.moveToNext()) {
                val type = c.getInt(2)
                when (c.getString(0)) {
                    StructuredName.CONTENT_ITEM_TYPE -> f = f.copy(
                        // data1 nome intero, data2 nome, data3 cognome, data4 titolo, data5 secondo nome, data6 suffisso.
                        display = s(1), given = s(2), family = s(3), prefix = s(4), middle = s(5), suffix = s(6),
                    )
                    Nickname.CONTENT_ITEM_TYPE -> f = f.copy(nickname = s(1))
                    Phone.CONTENT_ITEM_TYPE -> if (s(1).isNotEmpty()) f = f.copy(phones = f.phones + Labeled(s(1), type, s(3)))
                    Email.CONTENT_ITEM_TYPE -> if (s(1).isNotEmpty()) f = f.copy(emails = f.emails + Labeled(s(1), type, s(3)))
                    StructuredPostal.CONTENT_ITEM_TYPE -> {
                        // data1 formattato, data4 via, data7 città, data8 provincia, data9 CAP, data10 paese.
                        val p = Postal(type, s(3), s(4), s(9), s(7), s(8), s(10), formatted = s(1))
                        if (!p.blank) f = f.copy(addresses = f.addresses + p)
                    }
                    Organization.CONTENT_ITEM_TYPE -> f = f.copy(company = s(1), jobTitle = s(4), department = s(5))
                    Note.CONTENT_ITEM_TYPE -> f = f.copy(note = s(1))
                    Event.CONTENT_ITEM_TYPE -> if (s(1).isNotEmpty()) f = f.copy(dates = f.dates + Labeled(s(1), type, s(3)))
                    Website.CONTENT_ITEM_TYPE -> if (s(1).isNotEmpty()) f = f.copy(websites = f.websites + Labeled(s(1), type, s(3)))
                    Relation.CONTENT_ITEM_TYPE -> if (s(1).isNotEmpty()) f = f.copy(relations = f.relations + Labeled(s(1), type, s(3)))
                    Identity.CONTENT_ITEM_TYPE -> when (s(2)) {
                        ContactForm.NS_CF -> f = f.copy(taxCode = s(1))
                        ContactForm.NS_VAT -> f = f.copy(vat = s(1))
                    }
                    GroupMembership.CONTENT_ITEM_TYPE -> groups[c.getLong(1)]?.let(labels::add)
                }
            }
        }
        // Il nome scritto tutto insieme senza le parti: si divide qui, così l'editor mostra i campi già pieni.
        if (f.given.isEmpty() && f.family.isEmpty() && f.display.isNotEmpty()) {
            val (t, g, l) = ContactForm.split(f.display)
            f = f.copy(prefix = f.prefix.ifEmpty { t }, given = g, family = l)
        }
        val (ringtone, photo) = cr.query(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
            arrayOf(ContactsContract.Contacts.CUSTOM_RINGTONE, ContactsContract.Contacts.PHOTO_URI), null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0) to c.getString(1) else null to null } ?: (null to null)
        f.copy(
            labels = labels.distinct(), ringtone = ringtone, photoUri = photo?.let(android.net.Uri::parse),
            phones = f.phones.ifEmpty { listOf(Labeled("", Phone.TYPE_MOBILE)) },
        )
    }

    /**
     * Salva: un contatto nuovo nell'account [ContactForm.account] (null = il telefono), oppure sostituisce i dati che
     * l'editor conosce nel contatto «grezzo» [ContactForm.rawId], lasciando com'erano tutti gli altri (WhatsApp, Signal,
     * campi di altre app). Ritorna l'id del contatto.
     */
    suspend fun save(context: Context, f: ContactForm): Long? = withContext(Dispatchers.IO) {
        if (!Contacts.canWrite(context)) return@withContext null
        val cr = context.contentResolver
        val ops = ArrayList<ContentProviderOperation>()
        val nuovo = f.rawId == null
        val account = f.account ?: ContactAccount(null, null)
        val rows: (String) -> ContentProviderOperation.Builder
        if (nuovo) {
            ops += ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, account.type)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, account.name).build()
            rows = { mime ->
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).withValue(ContactsContract.Data.MIMETYPE, mime)
            }
        } else {
            val raw = f.rawId!!
            ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} IN (${MANAGED.joinToString { "?" }})",
                    arrayOf(raw.toString()) + MANAGED).build()
            // Dei dati d'identità si tolgono solo i nostri (codice fiscale e partita IVA): altri spazi restano.
            ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${Identity.NAMESPACE} IN (?, ?)",
                    arrayOf(raw.toString(), Identity.CONTENT_ITEM_TYPE, ContactForm.NS_CF, ContactForm.NS_VAT)).build()
            if (f.newPhoto != null || f.photoRemoved) ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?", arrayOf(raw.toString(), Photo.CONTENT_ITEM_TYPE)).build()
            rows = { mime ->
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, raw).withValue(ContactsContract.Data.MIMETYPE, mime)
            }
        }
        fun t(s: String) = s.trim()
        ops += rows(StructuredName.CONTENT_ITEM_TYPE)
            .withValue(StructuredName.PREFIX, t(f.prefix).ifEmpty { null }).withValue(StructuredName.GIVEN_NAME, t(f.given).ifEmpty { null })
            .withValue(StructuredName.MIDDLE_NAME, t(f.middle).ifEmpty { null }).withValue(StructuredName.FAMILY_NAME, t(f.family).ifEmpty { null })
            .withValue(StructuredName.SUFFIX, t(f.suffix).ifEmpty { null })
            .apply { if (f.given.isBlank() && f.family.isBlank()) withValue(StructuredName.DISPLAY_NAME, f.fullName) }.build()
        if (f.nickname.isNotBlank()) ops += rows(Nickname.CONTENT_ITEM_TYPE).withValue(Nickname.NAME, t(f.nickname)).build()
        f.phones.filter { it.value.isNotBlank() }.forEach {
            ops += rows(Phone.CONTENT_ITEM_TYPE).withValue(Phone.NUMBER, t(it.value)).withValue(Phone.TYPE, it.type).withValue(Phone.LABEL, it.label.ifBlank { null }).build()
        }
        f.emails.filter { it.value.isNotBlank() }.forEach {
            ops += rows(Email.CONTENT_ITEM_TYPE).withValue(Email.ADDRESS, t(it.value)).withValue(Email.TYPE, it.type).withValue(Email.LABEL, it.label.ifBlank { null }).build()
        }
        f.addresses.filter { !it.blank }.forEach { p ->
            ops += rows(StructuredPostal.CONTENT_ITEM_TYPE).withValue(StructuredPostal.TYPE, p.type).withValue(StructuredPostal.LABEL, p.label.ifBlank { null })
                .withValue(StructuredPostal.STREET, t(p.street).ifEmpty { null }).withValue(StructuredPostal.POSTCODE, t(p.postcode).ifEmpty { null })
                .withValue(StructuredPostal.CITY, t(p.city).ifEmpty { null }).withValue(StructuredPostal.REGION, t(p.region).ifEmpty { null })
                .withValue(StructuredPostal.COUNTRY, t(p.country).ifEmpty { null }).withValue(StructuredPostal.FORMATTED_ADDRESS, p.oneLine()).build()
        }
        if (listOf(f.company, f.department, f.jobTitle).any { it.isNotBlank() }) {
            ops += rows(Organization.CONTENT_ITEM_TYPE).withValue(Organization.TYPE, Organization.TYPE_WORK)
                .withValue(Organization.COMPANY, t(f.company).ifEmpty { null }).withValue(Organization.DEPARTMENT, t(f.department).ifEmpty { null })
                .withValue(Organization.TITLE, t(f.jobTitle).ifEmpty { null }).build()
        }
        if (f.taxCode.isNotBlank()) ops += rows(Identity.CONTENT_ITEM_TYPE).withValue(Identity.IDENTITY, Fiscale.pulisciCf(f.taxCode)).withValue(Identity.NAMESPACE, ContactForm.NS_CF).build()
        if (f.vat.isNotBlank()) ops += rows(Identity.CONTENT_ITEM_TYPE).withValue(Identity.IDENTITY, f.vat.trim()).withValue(Identity.NAMESPACE, ContactForm.NS_VAT).build()
        f.dates.filter { it.value.isNotBlank() }.forEach {
            ops += rows(Event.CONTENT_ITEM_TYPE).withValue(Event.START_DATE, t(it.value)).withValue(Event.TYPE, it.type).withValue(Event.LABEL, it.label.ifBlank { null }).build()
        }
        f.websites.filter { it.value.isNotBlank() }.forEach {
            ops += rows(Website.CONTENT_ITEM_TYPE).withValue(Website.URL, t(it.value)).withValue(Website.TYPE, it.type).withValue(Website.LABEL, it.label.ifBlank { null }).build()
        }
        f.relations.filter { it.value.isNotBlank() }.forEach {
            ops += rows(Relation.CONTENT_ITEM_TYPE).withValue(Relation.NAME, t(it.value)).withValue(Relation.TYPE, it.type).withValue(Relation.LABEL, it.label.ifBlank { null }).build()
        }
        if (f.note.isNotBlank()) ops += rows(Note.CONTENT_ITEM_TYPE).withValue(Note.NOTE, f.note.trim()).build()
        f.newPhoto?.let { ops += rows(Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, it).build() }
        val result = cr.applyBatch(ContactsContract.AUTHORITY, ops)
        val rawId = if (nuovo) result.firstOrNull()?.uri?.let(ContentUris::parseId) ?: return@withContext null else f.rawId!!
        runCatching { saveLabels(cr, rawId, account, f.labels) }
        val id = contactIdOf(cr, rawId) ?: return@withContext null
        runCatching {
            cr.update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id),
                ContentValues().apply { put(ContactsContract.Contacts.CUSTOM_RINGTONE, f.ringtone) }, null, null)
        }
        id
    }

    /** Le etichette: gruppi dell'account (creati se mancano); si tolgono solo le appartenenze a gruppi non di sistema. */
    private fun saveLabels(cr: ContentResolver, rawId: Long, account: ContactAccount, labels: List<String>) {
        val groups = groupTitles(cr, account)
        val wanted = labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val ids = wanted.map { title ->
            groups.entries.firstOrNull { it.value.equals(title, true) }?.key ?: ContentUris.parseId(
                cr.insert(ContactsContract.Groups.CONTENT_URI, ContentValues().apply {
                    put(ContactsContract.Groups.TITLE, title)
                    put(ContactsContract.Groups.ACCOUNT_TYPE, account.type)
                    put(ContactsContract.Groups.ACCOUNT_NAME, account.name)
                    put(ContactsContract.Groups.GROUP_VISIBLE, 1)
                })!!,
            )
        }
        if (groups.isNotEmpty()) cr.delete(
            ContactsContract.Data.CONTENT_URI,
            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${GroupMembership.GROUP_ROW_ID} IN (${groups.keys.joinToString()})",
            arrayOf(rawId.toString(), GroupMembership.CONTENT_ITEM_TYPE),
        )
        ids.forEach { g ->
            cr.insert(ContactsContract.Data.CONTENT_URI, ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                put(ContactsContract.Data.MIMETYPE, GroupMembership.CONTENT_ITEM_TYPE)
                put(GroupMembership.GROUP_ROW_ID, g)
            })
        }
    }

    /** I gruppi scritti dalle persone (non quelli di sistema come «I miei contatti») di un account: id → titolo. */
    private fun groupTitles(cr: ContentResolver, account: ContactAccount): Map<Long, String> {
        val sel = if (account.local) "${ContactsContract.Groups.ACCOUNT_TYPE} IS NULL" else "${ContactsContract.Groups.ACCOUNT_TYPE} = ? AND ${ContactsContract.Groups.ACCOUNT_NAME} = ?"
        val args = if (account.local) null else arrayOf(account.type, account.name.orEmpty())
        return runCatching {
            cr.query(
                ContactsContract.Groups.CONTENT_URI, arrayOf(ContactsContract.Groups._ID, ContactsContract.Groups.TITLE, ContactsContract.Groups.SYSTEM_ID),
                "$sel AND ${ContactsContract.Groups.DELETED} = 0", args, null,
            )?.use { c -> buildMap { while (c.moveToNext()) if (c.isNull(2) && !c.getString(1).isNullOrBlank()) put(c.getLong(0), c.getString(1)) } }
        }.getOrNull().orEmpty()
    }

    /** Le etichette già usate in un account, per proporle con un tocco. */
    suspend fun labelsOf(context: Context, account: ContactAccount?): List<String> = withContext(Dispatchers.IO) {
        if (!Contacts.canRead(context)) return@withContext emptyList()
        groupTitles(context.contentResolver, account ?: ContactAccount(null, null)).values.distinct().sorted()
    }

    private fun contactIdOf(cr: ContentResolver, rawId: Long): Long? = cr.query(
        ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawId), arrayOf(ContactsContract.RawContacts.CONTACT_ID), null, null, null,
    )?.use { if (it.moveToFirst()) it.getLong(0) else null }

    /** I tipi di account che sincronizzano la rubrica e accettano contatti nuovi (Murena, DAVx⁵, Google…). */
    /** Gli account con un adattatore della rubrica che non carica modifiche (in sola lettura per noi). */
    private fun readOnlyTypes(): Set<String> = runCatching {
        ContentResolver.getSyncAdapterTypes().filter { it.authority == ContactsContract.AUTHORITY && !it.supportsUploading() }.map { it.accountType }.toSet() -
            writableTypes()
    }.getOrDefault(emptySet())

    private fun writableTypes(): Set<String> = runCatching {
        ContentResolver.getSyncAdapterTypes().filter { it.authority == ContactsContract.AUTHORITY && it.supportsUploading() }.map { it.accountType }.toSet()
    }.getOrDefault(emptySet())

    /**
     * «Dove lo salvo?»: il telefono e gli account della rubrica che accettano contatti nuovi, presi da ciò che c'è già nella
     * rubrica (nessun permesso in più per leggere gli account). WhatsApp, Signal, Telegram e simili non ci sono: lì non si scrive.
     */
    suspend fun accounts(context: Context): List<ContactAccount> = withContext(Dispatchers.IO) {
        if (!Contacts.canRead(context)) return@withContext listOf(ContactAccount(null, null))
        val writable = writableTypes()
        val found = LinkedHashSet<ContactAccount>()
        found += ContactAccount(null, null)
        val cr = context.contentResolver
        listOf(ContactsContract.Settings.CONTENT_URI, ContactsContract.Groups.CONTENT_URI, ContactsContract.RawContacts.CONTENT_URI).forEach { uri ->
            runCatching {
                cr.query(uri, arrayOf("account_type", "account_name"), null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val type = c.getString(0)
                        if (!type.isNullOrEmpty() && type in writable && !c.getString(1).isNullOrEmpty()) found += ContactAccount(type, c.getString(1))
                    }
                }
            }
        }
        found.sortedByDescending { privacy(it) }
    }

    /**
     * Il grado di privacy di un account, in tacchette su 10 (tavola RubNuovo): il telefono 10, il proprio server (DAVx⁵,
     * Nextcloud) 9, Murena 8, un servizio europeo 7, gli altri 5; Google, Microsoft, Apple e Samsung 2 (in fondo, con
     * l'avviso prima di salvare).
     */
    fun privacy(a: ContactAccount): Int {
        if (a.local) return 10
        val t = a.type.orEmpty().lowercase() + " " + a.name.orEmpty().lowercase()
        return when {
            closed(a) -> 2
            "bitfire" in t || "davx" in t || "nextcloud" in t || "owncloud" in t -> 9
            murena(a) -> 8
            "posteo" in t || "mailbox.org" in t || "infomaniak" in t || "proton" in t || "tuta" in t -> 7
            else -> 5
        }
    }

    /** L'account di Murena (/e/OS e il suo gestore degli account, o un indirizzo murena.io ed e.email). */
    fun murena(a: ContactAccount): Boolean {
        if (a.local) return false
        val t = a.type.orEmpty().lowercase() + " " + a.name.orEmpty().lowercase()
        return "murena" in t || "e.foundation" in t || "foundation.e" in t || "eelo" in t || "ecloud" in t || "@e.email" in t
    }

    /**
     * Dove va un contatto nuovo se non si sceglie altro: quello con la stellina in «Dove lo salvo?» ([starred], chiave
     * [ContactAccount.key]); altrimenti Murena (decisione del proprietario, 16 dicembre 2026); altrimenti il primo
     * dell'elenco, cioè il telefono.
     */
    fun suggested(accounts: List<ContactAccount>, starred: String?): ContactAccount? =
        accounts.firstOrNull { it.key == starred } ?: accounts.firstOrNull { murena(it) } ?: accounts.firstOrNull()

    /** Un servizio chiuso (Google, Microsoft, Apple, Samsung): si offre, in fondo e con l'avviso. */
    fun closed(a: ContactAccount): Boolean {
        val t = a.type.orEmpty().lowercase()
        return "google" in t || "microsoft" in t || "outlook" in t || "exchange" in t || "apple" in t || "icloud" in t || "samsung" in t || "osp" in t
    }
}
