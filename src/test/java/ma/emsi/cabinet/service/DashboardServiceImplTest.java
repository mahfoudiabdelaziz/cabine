package ma.emsi.cabinet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.DashboardDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.Charge;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.DashboardServiceImpl;
import ma.emsi.cabinet.support.FakeChargeRepository;
import ma.emsi.cabinet.support.FakeDashboardRepository;
import ma.emsi.cabinet.support.Sessions;

/** Tableau de bord (module d'Aya) : RG-12 et droits par rôle. */
class DashboardServiceImplTest {

    private final FakeDashboardRepository dashboard = new FakeDashboardRepository();
    private final FakeChargeRepository charges = new FakeChargeRepository();
    private final PeriodeRequest aujourdhui = new PeriodeRequest(LocalDate.now(), LocalDate.now());

    @Test
    void medecinVoitChargesEtSolde() {
        charges.save(new Charge(2, "Fournitures", null, new BigDecimal("300.00"), LocalDate.now().atTime(9, 0)));
        DashboardDto d = new DashboardServiceImpl(dashboard, charges, Sessions.avec(2, Role.MEDECIN)).charger(aujourdhui);
        assertTrue(d.chargesVisibles());
        assertEquals(new BigDecimal("300.00"), d.charges());
        assertEquals(new BigDecimal("550.00"), d.solde());                // 850 - 300
        assertEquals(1, d.fileAttente().size());
    }

    @Test
    void secretaireNeVoitNiChargesNiSolde() {
        DashboardDto d = new DashboardServiceImpl(dashboard, charges, Sessions.avec(3, Role.SECRETAIRE)).charger(aujourdhui);
        assertFalse(d.chargesVisibles());
        assertNull(d.solde());
        assertEquals(new BigDecimal("850.00"), d.recettes());
    }

    @Test
    void administrateurRefuse() {
        assertThrows(AccessDeniedException.class,
                () -> new DashboardServiceImpl(dashboard, charges, Sessions.avec(1, Role.ADMIN)).charger(aujourdhui));
    }

    @Test
    void finDePeriodeIncluse() {
        new DashboardServiceImpl(dashboard, charges, Sessions.avec(2, Role.MEDECIN)).charger(aujourdhui);
        assertEquals(LocalDate.now().atStartOfDay(), dashboard.dernierDebut);
        assertEquals(LocalDate.now().plusDays(1).atStartOfDay(), dashboard.derniereFin);   // lendemain 0 h exclu
    }
}
