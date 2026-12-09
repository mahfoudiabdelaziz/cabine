package ma.emsi.cabinet.service.consultation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.service.impl.consultation.ConsultationValidatorImpl;

class ConsultationValidatorImplTest {

    private final ConsultationValidatorImpl validator = new ConsultationValidatorImpl();
    private final Acte global = new Acte(1L, "Détartrage", null, new BigDecimal("400"), false, true);
    private final Acte localise = new Acte(4L, "Obturation", null, new BigDecimal("450"), true, true);

    @ParameterizedTest
    @ValueSource(strings = {"11", "18", "36", "48", "51", "55", "85"})
    void dentsFdiValides(String dent) {
        assertTrue(validator.isDentValide(dent));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10", "19", "49", "56", "86", "90", "1", "111", "ab", " 36"})
    void dentsFdiInvalides(String dent) {
        assertFalse(validator.isDentValide(dent));
    }

    @Test
    void dentObligatoirePourUnActeLocaliseFacultativePourUnActeGlobal() {
        assertTrue(validator.validerIntervention(new InterventionRequest(4L, " ", 1, null), localise).containsKey("dent"));
        assertTrue(validator.validerIntervention(new InterventionRequest(1L, null, 1, null), global).isEmpty());
        assertTrue(validator.validerIntervention(new InterventionRequest(4L, "36", 1, null), localise).isEmpty());
    }

    @Test
    void quantiteEtPrixControles() {
        assertTrue(validator.validerIntervention(new InterventionRequest(1L, null, 0, null), global).containsKey("quantite"));
        assertTrue(validator.validerIntervention(new InterventionRequest(1L, null, 33, null), global).containsKey("quantite"));
        assertTrue(validator.validerIntervention(new InterventionRequest(1L, null, 1, new BigDecimal("-1")), global).containsKey("prix"));
        assertTrue(validator.validerIntervention(new InterventionRequest(1L, null, 1, BigDecimal.ZERO), global).isEmpty());  // geste offert
    }

    @Test
    void acteDuCatalogueValide() {
        assertEquals(2, validator.validerActe(new ActeRequest(null, " ", null, BigDecimal.ZERO, false, true)).size());
        assertTrue(validator.validerActe(new ActeRequest(null, "x".repeat(151), null, BigDecimal.TEN, false, true)).containsKey("libelle"));
        assertTrue(validator.validerActe(new ActeRequest(null, "Scellement", "Prévention", new BigDecimal("150"), true, true)).isEmpty());
    }
}
