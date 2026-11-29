package eu.eurise.core.contacts

/**
 * Lettore dei file .vcf (vCard 2.1, 3.0 e 4.0) per «Apri con › Contatti» (15 novembre): uno o più contatti con nome,
 * numeri, email, azienda, indirizzo e nota, pronti per [Contacts.save]. Le foto e i campi rari si lasciano fuori.
 * Il quoted-printable della 2.1 (nomi con lettere accentate) si decodifica in UTF-8.
 */
object VCard {
    fun parse(text: String): List<ContactDraft> {
        val out = ArrayList<ContactDraft>()
        var props: MutableList<Pair<String, String>>? = null
        for (line in unfold(text)) {
            val upper = line.uppercase()
            when {
                upper == "BEGIN:VCARD" -> props = ArrayList()
                upper == "END:VCARD" -> { props?.let { draft(it)?.let(out::add) }; props = null }
                props != null -> {
                    val colon = line.indexOf(':').takeIf { it > 0 } ?: continue
                    val key = line.substring(0, colon)
                    var value = line.substring(colon + 1)
                    if (key.contains("QUOTED-PRINTABLE", true)) value = quotedPrintable(value)
                    props.add(key.substringAfter('.') to value)
                }
            }
        }
        return out
    }

    private fun draft(p: List<Pair<String, String>>): ContactDraft? {
        fun all(name: String) = p.filter { it.first.substringBefore(';').equals(name, true) }.map { unescape(it.second).trim() }.filter { it.isNotEmpty() }
        val structured = all("N").firstOrNull()?.split(';')?.map { it.trim() }
        val name = all("FN").firstOrNull()
            ?: structured?.let { n -> listOfNotNull(n.getOrNull(3), n.getOrNull(1), n.getOrNull(2), n.getOrNull(0), n.getOrNull(4)).filter { it.isNotBlank() }.joinToString(" ") }
            ?: ""
        val phones = all("TEL").map { it.removePrefix("tel:") }
        val emails = all("EMAIL").map { it.removePrefix("mailto:") }
        if (name.isBlank() && phones.isEmpty() && emails.isEmpty()) return null
        val address = all("ADR").firstOrNull()?.split(';')?.map { it.trim() }?.filter { it.isNotEmpty() }?.joinToString(", ").orEmpty()
        return ContactDraft(
            name = name.ifBlank { phones.firstOrNull() ?: emails.first() },
            phones = phones.ifEmpty { listOf("") },
            emails = emails,
            company = all("ORG").firstOrNull()?.split(';')?.firstOrNull().orEmpty(),
            address = address,
            note = all("NOTE").firstOrNull().orEmpty(),
            full = full(p, name.ifBlank { phones.firstOrNull() ?: emails.first() }),
        )
    }

    /** I tipi scritti nella chiave: «TEL;TYPE=CELL,VOICE» e «TEL;CELL» → {CELL, VOICE}. */
    private fun types(key: String): Set<String> = key.split(';').drop(1).flatMap { param ->
        val v = if (param.contains('=')) (if (param.substringBefore('=').equals("TYPE", true)) param.substringAfter('=') else "") else param
        v.trim('"').split(',')
    }.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()

    /** «19800121», «1980-01-21», «--0121», «--01-21» → «1980-01-21» o «--01-21»; null se non è una data. */
    internal fun date(v: String): String? {
        val d = v.trim().substringBefore('T')
        Regex("""^(\d{4})-?(\d{2})-?(\d{2})$""").find(d)?.let { m -> val (y, mo, g) = m.destructured; return "$y-$mo-$g" }
        Regex("""^--(\d{2})-?(\d{2})$""").find(d)?.let { m -> val (mo, g) = m.destructured; return "--$mo-$g" }
        return null
    }

    /**
     * Il contatto completo dalla vCard (2.1, 3.0, 4.0): titolo e nome diviso (N), soprannome, numeri ed email con il tipo
     * (la PEC con TYPE=PEC, X-PEC o l'indirizzo che la dice), indirizzi in campi, azienda e reparto (ORG), ruolo (TITLE),
     * compleanno e anniversario, siti, persone legate (RELATED), etichette (CATEGORIES) e nota.
     */
    private fun full(p: List<Pair<String, String>>, name: String): ContactForm {
        fun props(n: String) = p.filter { it.first.substringBefore(';').equals(n, true) }.map { it.first to unescape(it.second).trim() }.filter { it.second.isNotEmpty() }
        val n = props("N").firstOrNull()?.second?.split(';')?.map { it.trim() }
        val split = ContactForm.split(name)
        val phones = props("TEL").map { (k, v) ->
            val t = types(k)
            val type = when {
                "FAX" in t -> if ("HOME" in t) 5 else 4 // Phone.TYPE_FAX_HOME, TYPE_FAX_WORK
                "CELL" in t -> 2 // TYPE_MOBILE
                "WORK" in t -> 3 // TYPE_WORK
                "HOME" in t -> 1 // TYPE_HOME
                else -> 2
            }
            Labeled(v.removePrefix("tel:"), type)
        }
        val emails = (props("EMAIL").map { (k, v) -> Triple(types(k), v.removePrefix("mailto:"), false) } + props("X-PEC").map { Triple(emptySet<String>(), it.second, true) })
            .map { (t, v, pec) ->
                when {
                    pec || "PEC" in t || Fiscale.sembraPec(v) -> Labeled(v, 0, ContactForm.PEC) // Email.TYPE_CUSTOM
                    "WORK" in t -> Labeled(v, 2) // TYPE_WORK
                    else -> Labeled(v, 1) // TYPE_HOME
                }
            }
        val addresses = props("ADR").map { (k, v) ->
            val a = v.split(';').map { it.trim() }
            val t = types(k)
            Postal(
                type = if ("WORK" in t) 2 else if ("HOME" in t) 1 else 3, // StructuredPostal.TYPE_WORK, TYPE_HOME, TYPE_OTHER
                street = listOfNotNull(a.getOrNull(2), a.getOrNull(1)).filter { it.isNotEmpty() }.joinToString(" "),
                city = a.getOrNull(3).orEmpty(), region = a.getOrNull(4).orEmpty(), postcode = a.getOrNull(5).orEmpty(), country = a.getOrNull(6).orEmpty(),
            )
        }.filter { !it.blank }
        val org = props("ORG").firstOrNull()?.second?.split(';')?.map { it.trim() }
        val dates = props("BDAY").mapNotNull { date(it.second)?.let { d -> Labeled(d, 3) } } + // Event.TYPE_BIRTHDAY
            props("ANNIVERSARY").mapNotNull { date(it.second)?.let { d -> Labeled(d, 1) } } // TYPE_ANNIVERSARY
        val related = props("RELATED").map { (k, v) ->
            val t = types(k)
            val type = when {
                "SPOUSE" in t -> 14; "CHILD" in t -> 3; "PARENT" in t -> 9; "FRIEND" in t -> 6
                "ASSISTANT" in t || "AGENT" in t -> 1; "CO-WORKER" in t || "COLLEAGUE" in t -> 0; else -> 0
            }
            if (type == 0) Labeled(v.removePrefix("text:"), 0, if ("CO-WORKER" in t || "COLLEAGUE" in t) "Collega" else if ("SIBLING" in t) "Fratello o sorella" else "") else Labeled(v.removePrefix("text:"), type)
        }
        return ContactForm(
            prefix = n?.getOrNull(3).orEmpty().ifEmpty { split.first },
            given = n?.getOrNull(1).orEmpty().ifEmpty { if (n == null) split.second else "" },
            middle = n?.getOrNull(2).orEmpty(),
            family = n?.getOrNull(0).orEmpty().ifEmpty { if (n == null) split.third else "" },
            suffix = n?.getOrNull(4).orEmpty(),
            display = name,
            nickname = props("NICKNAME").firstOrNull()?.second?.substringBefore(',').orEmpty(),
            phones = phones.ifEmpty { listOf(Labeled("", 2)) },
            emails = emails,
            addresses = addresses,
            company = org?.getOrNull(0).orEmpty(), department = org?.getOrNull(1).orEmpty(),
            jobTitle = (props("TITLE") + props("ROLE")).firstOrNull()?.second.orEmpty(),
            dates = dates,
            websites = props("URL").map { Labeled(it.second, 1) }, // Website.TYPE_HOMEPAGE
            relations = related,
            labels = props("CATEGORIES").flatMap { it.second.split(',') }.map { it.trim() }.filter { it.isNotEmpty() },
            note = props("NOTE").firstOrNull()?.second.orEmpty(),
        )
    }

    private fun unfold(text: String): List<String> {
        val out = ArrayList<String>()
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { l ->
            when {
                (l.startsWith(" ") || l.startsWith("\t")) && out.isNotEmpty() -> out[out.size - 1] = out.last() + l.substring(1)
                // Quoted-printable 2.1: la riga che finisce con «=» continua nella successiva.
                out.isNotEmpty() && out.last().contains("QUOTED-PRINTABLE", true) && out.last().endsWith("=") -> out[out.size - 1] = out.last().dropLast(1) + l
                l.isNotEmpty() -> out += l
            }
        }
        return out
    }

    private fun quotedPrintable(s: String): String {
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '=' && i + 2 < s.length) {
                val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) { bytes.write(hex); i += 3; continue }
            }
            bytes.write(c.code and 0xFF)
            i++
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")
}
