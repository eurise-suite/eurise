package eu.eurise.core.contacts

import org.junit.Assert.assertEquals
import org.junit.Test

class VCardTest {
    @Test
    fun readsSeveralVersions() {
        val vcf = """
            BEGIN:VCARD
            VERSION:3.0
            N:Rossi;Anna;;;
            FN:Anna Rossi
            ORG:Studio Rossi;Amministrazione
            TEL;TYPE=CELL:+39 333 1234567
            TEL;TYPE=WORK:02 1234567
            EMAIL:anna@example.it
            ADR;TYPE=WORK:;;Via Roma 1;Milano;;20100;Italia
            NOTE:Commercialista\, chiamare al mattino
            END:VCARD
            BEGIN:VCARD
            VERSION:2.1
            N;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:Nicol=C3=B2;Luca;;;
            TEL;CELL:3471112223
            END:VCARD
            BEGIN:VCARD
            VERSION:4.0
            item1.EMAIL:solo@example.org
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            END:VCARD
        """.trimIndent()
        val c = VCard.parse(vcf)
        assertEquals(3, c.size)
        assertEquals("Anna Rossi", c[0].name)
        assertEquals(listOf("+39 333 1234567", "02 1234567"), c[0].phones)
        assertEquals("Studio Rossi", c[0].company)
        assertEquals("Via Roma 1, Milano, 20100, Italia", c[0].address)
        assertEquals("Commercialista, chiamare al mattino", c[0].note)
        assertEquals("Luca Nicolò", c[1].name)
        assertEquals("solo@example.org", c[2].name)
        assertEquals(listOf("solo@example.org"), c[2].emails)
    }

    @Test
    fun readsTheFullContact() {
        val vcf = """
            BEGIN:VCARD
            VERSION:4.0
            N:Ferri;Giulia;Maria;Avv.;
            FN:Avv. Giulia Maria Ferri
            NICKNAME:Giuli
            TEL;TYPE=cell:+39 333 1204455
            TEL;TYPE="work,fax":051 6412301
            EMAIL;TYPE=work:g.ferri@studioferri.it
            EMAIL:giulia.ferri@pec.ordineavvocati.it
            ADR;TYPE=work:;;Via dell'Indipendenza 44;Bologna;BO;40121;Italia
            ORG:Studio Ferri;Contenzioso civile
            TITLE:Socia
            BDAY:19800121
            ANNIVERSARY:--0614
            URL:https://studioferri.it
            RELATED;TYPE=spouse;VALUE=text:Paolo Ferri
            CATEGORIES:Lavoro,Clienti
            END:VCARD
        """.trimIndent()
        val f = VCard.parse(vcf).single().full!!
        assertEquals("Avv.", f.prefix)
        assertEquals("Giulia", f.given)
        assertEquals("Maria", f.middle)
        assertEquals("Ferri", f.family)
        assertEquals("Giuli", f.nickname)
        assertEquals(listOf(Labeled("+39 333 1204455", 2), Labeled("051 6412301", 4)), f.phones)
        assertEquals(listOf(Labeled("g.ferri@studioferri.it", 2), Labeled("giulia.ferri@pec.ordineavvocati.it", 0, ContactForm.PEC)), f.emails)
        val a = f.addresses.single()
        assertEquals(listOf("Via dell'Indipendenza 44", "40121", "Bologna", "BO", "Italia"), listOf(a.street, a.postcode, a.city, a.region, a.country))
        assertEquals("Via dell'Indipendenza 44, 40121 Bologna (BO), Italia", a.oneLine())
        assertEquals("Studio Ferri", f.company)
        assertEquals("Contenzioso civile", f.department)
        assertEquals("Socia", f.jobTitle)
        assertEquals(listOf(Labeled("1980-01-21", 3), Labeled("--06-14", 1)), f.dates)
        assertEquals(listOf(Labeled("Paolo Ferri", 14)), f.relations)
        assertEquals(listOf("Lavoro", "Clienti"), f.labels)
        assertEquals("Avv. Giulia Maria Ferri", f.fullName)
    }

    @Test
    fun splitsANameWrittenAllTogether() {
        assertEquals(Triple("Avv.", "Giulia", "Ferri"), ContactForm.split("Avv. Giulia Ferri"))
        assertEquals(Triple("", "Anna", "De Luca"), ContactForm.split("Anna De Luca"))
        assertEquals(Triple("", "Idraulico", ""), ContactForm.split("Idraulico"))
    }
}
