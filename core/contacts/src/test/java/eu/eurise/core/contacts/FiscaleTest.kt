package eu.eurise.core.contacts

import eu.eurise.core.contacts.Fiscale.Esito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiscaleTest {
    @Test
    fun codiceFiscale() {
        assertEquals(Esito.Valido, Fiscale.codiceFiscale("RSSMRA85T10A562S"))
        assertEquals(Esito.Valido, Fiscale.codiceFiscale(" rssmra85t10a562s "))
        assertEquals(Esito.NonValido, Fiscale.codiceFiscale("RSSMRA85T10A562X"))
        assertEquals(Esito.NonValido, Fiscale.codiceFiscale("RSSMRA85T10"))
        assertEquals(Esito.Vuoto, Fiscale.codiceFiscale("  "))
        // Una società: il codice fiscale è la partita IVA.
        assertEquals(Esito.Valido, Fiscale.codiceFiscale("00743110157"))
    }

    @Test
    fun partitaIva() {
        assertEquals(Esito.Valido, Fiscale.partitaIva("12345678903"))
        assertEquals(Esito.Valido, Fiscale.partitaIva("IT 00743110157"))
        assertEquals(Esito.NonValido, Fiscale.partitaIva("09876543210"))
        assertEquals(Esito.NonValido, Fiscale.partitaIva("1234567890"))
        assertEquals(Esito.Vuoto, Fiscale.partitaIva(""))
    }

    @Test
    fun pec() {
        assertTrue(Fiscale.sembraPec("anna.rossi@pec.ordineavvocati.it"))
        assertTrue(Fiscale.sembraPec("studio@legalmail.it"))
        assertTrue(Fiscale.sembraPec("mario@pec.it"))
        assertTrue(Fiscale.sembraPec("ditta@postacert.it"))
        assertFalse(Fiscale.sembraPec("anna.rossi@posteo.de"))
        assertFalse(Fiscale.sembraPec("specchio@gmail.com"))
    }
}
