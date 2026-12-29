package ma.emsi.cabinet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.ChargeCreateRequest;
import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.ChargeDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.ChargeServiceImpl;
import ma.emsi.cabinet.support.FakeChargeRepository;
import ma.emsi.cabinet.support.Sessions;

/** Charges du cabinet (module d'Aya) : réservées au médecin, montants validés. */
class ChargeServiceImplTest {

    private final FakeChargeRepository repository = new FakeChargeRepository();
    private final ChargeServiceImpl parMedecin = new ChargeServiceImpl(repository, Sessions.avec(2, Role.MEDECIN));

    @Test
    void medecinAjouteEtListe() {
        ChargeDto c = parMedecin.ajouter(new ChargeCreateRequest(" Loyer ", null, new BigDecimal("3000"), LocalDate.now()));
        assertEquals("Loyer", c.titre());
        assertEquals(new BigDecimal("3000.00"), c.montant());
        assertEquals(2L, repository.donnees.get(0).getAuteurId());
        assertEquals(1, parMedecin.lister(new PeriodeRequest(LocalDate.now(), LocalDate.now())).size());
    }

    @Test
    void secretaireRefusee() {
        ChargeServiceImpl parSecretaire = new ChargeServiceImpl(repository, Sessions.avec(3, Role.SECRETAIRE));
        assertThrows(AccessDeniedException.class,
                () -> parSecretaire.ajouter(new ChargeCreateRequest("X", null, BigDecimal.TEN, LocalDate.now())));
    }

    @Test
    void montantsInvalidesRefuses() {
        for (String m : new String[] {"0", "-5", "10.123"}) {
            assertThrows(ValidationException.class,
                    () -> parMedecin.ajouter(new ChargeCreateRequest("X", null, new BigDecimal(m), LocalDate.now())));
        }
        assertThrows(ValidationException.class,
                () -> parMedecin.ajouter(new ChargeCreateRequest("", null, BigDecimal.TEN, LocalDate.now())));
    }

    @Test
    void periodeInverseeRefusee() {
        assertThrows(ValidationException.class,
                () -> parMedecin.lister(new PeriodeRequest(LocalDate.now(), LocalDate.now().minusDays(1))));
    }
}
