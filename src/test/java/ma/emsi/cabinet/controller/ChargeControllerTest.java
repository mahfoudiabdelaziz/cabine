package ma.emsi.cabinet.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.exception.ValidationException;

/** Le contrôleur convertit la saisie texte de l'écran en valeur typée. */
class ChargeControllerTest {

    @Test
    void virguleOuPointAcceptes() {
        assertEquals(new BigDecimal("12.50"), ChargeController.lireMontant(" 12,50 "));
        assertEquals(new BigDecimal("12.50"), ChargeController.lireMontant("12.50"));
    }

    @Test
    void saisieInvalideRefusee() {
        assertThrows(ValidationException.class, () -> ChargeController.lireMontant("douze"));
        assertThrows(ValidationException.class, () -> ChargeController.lireMontant(""));
    }
}
