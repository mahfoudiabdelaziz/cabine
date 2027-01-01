package ma.emsi.cabinet.service.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Certificat;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Consultation;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Facture;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Ordonnance;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.patient.SuiviPatientRepository;
import ma.emsi.cabinet.service.impl.patient.SuiviPatientServiceImpl;
import ma.emsi.cabinet.support.Sessions;

/** Dossier médical : qui voit quoi. */
class SuiviPatientServiceImplTest {

    private final SuiviPatientRepository base = new SuiviPatientRepository() {
        @Override
        public List<Consultation> consultations(long idPatient) {
            return List.of(new Consultation(LocalDateTime.now(), "Dr Youssef Alami", "Détartrage", BigDecimal.TEN, true));
        }

        @Override
        public List<Ordonnance> ordonnances(long idPatient) {
            return List.of(new Ordonnance(LocalDate.now(), "ORD-1", "Dr Youssef Alami", "Paracétamol 1 g"));
        }

        @Override
        public List<Certificat> certificats(long idPatient) {
            return List.of(new Certificat(LocalDate.now(), "CERT-1", "Certificat de présence", "Dr Youssef Alami", false));
        }

        @Override
        public List<Facture> factures(long idPatient) {
            return List.of(new Facture(LocalDate.now(), "FAC-1", new BigDecimal("850.00"), new BigDecimal("300.00"), "Partielle"),
                    new Facture(LocalDate.now(), "FAC-2", new BigDecimal("400.00"), new BigDecimal("400.00"), "Payée"));
        }
    };

    private SuiviPatientServiceImpl service(Role role) {
        return new SuiviPatientServiceImpl(base, Sessions.avec(2, role));
    }

    @Test
    void leMedecinVoitToutLeDossier() {
        var s = service(Role.MEDECIN).suivi(1);
        assertTrue(s.soinsVisibles());
        assertEquals(1, s.consultations().size());
        assertEquals(1, s.ordonnances().size());
        assertEquals(1, s.certificats().size());
        assertEquals(new BigDecimal("550.00"), s.resteDu());
    }

    @Test
    void laSecretaireNeVoitQueLaSituationFinanciere() {
        var s = service(Role.SECRETAIRE).suivi(1);
        assertFalse(s.soinsVisibles());
        assertTrue(s.consultations().isEmpty() && s.ordonnances().isEmpty() && s.certificats().isEmpty());
        assertEquals(2, s.factures().size());
    }

    @Test
    void administrateurEtPatientInvalideRefuses() {
        assertThrows(AccessDeniedException.class, () -> service(Role.ADMIN).suivi(1));
        assertThrows(ValidationException.class, () -> service(Role.MEDECIN).suivi(0));
    }
}
