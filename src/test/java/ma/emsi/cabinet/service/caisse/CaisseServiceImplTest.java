package ma.emsi.cabinet.service.caisse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.caisse.Encaissement;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.caisse.CaisseRepository;
import ma.emsi.cabinet.service.impl.caisse.CaisseServiceImpl;
import ma.emsi.cabinet.support.Sessions;

/** Totaux de la caisse et droits de la secrétaire. */
class CaisseServiceImplTest {

    private final CaisseRepository base = new CaisseRepository() {
        @Override
        public List<Encaissement> encaissements(LocalDate jour) {
            return List.of(ligne(1, ModePaiement.ESPECES, "350.00"), ligne(2, ModePaiement.CARTE, "500.00"),
                    ligne(3, ModePaiement.ESPECES, "150.50"));
        }

        @Override
        public BigDecimal totalEncaisse(LocalDate debut, LocalDate fin) {
            return debut.equals(fin) ? new BigDecimal("1000.50") : new BigDecimal("8200.00");
        }

        @Override
        public BigDecimal totalCharges(LocalDate jour) {
            return new BigDecimal("200.00");
        }
    };

    private static Encaissement ligne(long id, ModePaiement mode, String montant) {
        return new Encaissement(id, LocalTime.NOON, "FAC-" + id, "Patient " + id, mode, new BigDecimal(montant));
    }

    private CaisseServiceImpl service(Role role) {
        return new CaisseServiceImpl(base, Sessions.avec(3, role));
    }

    @Test
    void lesTotauxSontCalculesParModeDePaiement() {
        var j = service(Role.SECRETAIRE).journal(LocalDate.of(2026, 12, 15));
        assertEquals(new BigDecimal("1000.50"), j.total());
        assertEquals(new BigDecimal("500.50"), j.parMode().get(ModePaiement.ESPECES));
        assertEquals(new BigDecimal("500.00"), j.parMode().get(ModePaiement.CARTE));
        assertEquals(BigDecimal.ZERO, j.parMode().get(ModePaiement.VIREMENT));
        assertEquals(new BigDecimal("8200.00"), j.totalMois());
        assertEquals(3, j.lignes().size());
    }

    @Test
    void lesDepensesEtLeSoldeNeSontVisiblesQueParLeMedecin() {
        var secretaire = service(Role.SECRETAIRE).journal(null);
        assertNull(secretaire.depenses());
        assertNull(secretaire.solde());
        assertEquals(new BigDecimal("800.50"), service(Role.MEDECIN).journal(null).solde());
    }

    @Test
    void dateFutureEtAdministrateurRefuses() {
        assertThrows(ValidationException.class, () -> service(Role.MEDECIN).journal(LocalDate.now().plusDays(1)));
        assertThrows(AccessDeniedException.class, () -> service(Role.ADMIN).journal(null));
        assertThrows(AccessDeniedException.class, () -> service(Role.ADMIN).totalDuJour());
    }
}
