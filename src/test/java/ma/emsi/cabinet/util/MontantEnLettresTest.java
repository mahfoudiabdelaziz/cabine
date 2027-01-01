package ma.emsi.cabinet.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Montant de la facture en toutes lettres. */
class MontantEnLettresTest {

    @ParameterizedTest
    @CsvSource({
            "0, zéro dirham", "1, un dirham", "21, vingt et un dirhams", "71, soixante et onze dirhams",
            "80, quatre-vingts dirhams", "81, quatre-vingt-un dirhams", "91, quatre-vingt-onze dirhams",
            "100, cent dirhams", "350, trois cent cinquante dirhams", "200, deux cents dirhams",
            "1000, mille dirhams", "1250.50, mille deux cent cinquante dirhams et cinquante centimes",
            "80000, quatre-vingt mille dirhams", "200000, deux cent mille dirhams",
            "1000000, un million de dirhams", "2300001.01, deux millions trois cent mille un dirhams et un centime"})
    void montantEnFrancais(String montant, String attendu) {
        assertEquals(attendu, MontantEnLettres.dirhams(new BigDecimal(montant)));
    }

    @Test
    void montantNegatifRefuse() {
        assertThrows(IllegalArgumentException.class, () -> MontantEnLettres.dirhams(new BigDecimal("-1")));
    }
}
