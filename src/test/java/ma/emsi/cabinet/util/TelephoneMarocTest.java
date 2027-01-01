package ma.emsi.cabinet.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TelephoneMarocTest {

    @ParameterizedTest
    @ValueSource(strings = {"0612345678", "06 12 34 56 78", "06.12.34.56.78", "06-12-34-56-78", "+212612345678",
        "+212 6 12 34 56 78", "00212612345678", "212612345678", "+212 0612345678"})
    void lesEcrituresCourantesDUnPortableSontReconnues(String saisi) {
        assertEquals("+212612345678", TelephoneMaroc.portable(saisi).orElseThrow());
    }

    @Test
    void lesPortablesEn07SontAcceptes() {
        assertEquals("+212712345678", TelephoneMaroc.portable("07 12 34 56 78").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0537000000", "05 22 12 34 56", "061234567", "06123456789", "0812345678", "+33612345678",
        "abc", "", "   "})
    void lesFixesEtLesNumerosInvalidesSontRefuses(String saisi) {
        assertTrue(TelephoneMaroc.portable(saisi).isEmpty(), saisi);
    }

    @Test
    void unNumeroAbsentEstRefuse() {
        assertTrue(TelephoneMaroc.portable(null).isEmpty());
    }

    @Test
    void lesFormatsDeSortie() {
        assertEquals("212612345678", TelephoneMaroc.pourWhatsApp("+212612345678"));
        assertEquals("06 12 34 56 78", TelephoneMaroc.affichage("+212612345678"));
    }
}
