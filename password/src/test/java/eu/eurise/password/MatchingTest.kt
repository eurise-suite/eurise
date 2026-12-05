package eu.eurise.password

import eu.eurise.password.autofill.Matching
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le decisioni antifrode della compilazione automatica. */
class MatchingTest {
    @Test fun dominioGiustoOSottodominio() {
        assertTrue(Matching.domainMatches("https://www.banca.it/accesso", "banca.it"))
        assertTrue(Matching.domainMatches("https://banca.it", "online.banca.it"))
        assertFalse(Matching.domainMatches("https://banca.it", "banca.it.truffa.com"))
        assertFalse(Matching.domainMatches("https://banca.it", "falsobanca.it"))
        assertFalse(Matching.domainMatches("https://online.banca.it", "banca.it"))
        assertFalse(Matching.domainMatches("https://banca.it", "banca.it@truffa.com"))
    }

    /** 5 dicembre 2026: il dominio di una WebView in un'app qualunque non vale come quello di un browser. */
    @Test fun dominioSoloDaiBrowser() {
        assertTrue(Matching.trustsWebDomain("org.mozilla.firefox"))
        assertTrue(Matching.trustsWebDomain("eu.eurise.browser"))
        assertTrue(Matching.trustsWebDomain("com.vivaldi.browser"))
        assertFalse(Matching.trustsWebDomain("org.esempio.curiosa"))
        assertFalse(Matching.trustsWebDomain("com.whatsapp"))
        assertFalse(Matching.trustsWebDomain(""))
    }

    @Test fun maiPerUnDominioDiPrimoLivello() {
        assertFalse(Matching.fetchMatches("https://banca.it", "it"))
        assertFalse(Matching.fetchMatches("https://banca.it", ".it"))
        assertTrue(Matching.fetchMatches("https://accounts.banca.it", "banca.it"))
    }
}
