package ma.emsi.cabinet.service.consultation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.consultation.ActeServiceImpl;
import ma.emsi.cabinet.service.impl.consultation.ConsultationValidatorImpl;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.support.Sessions;

class ActeServiceImplTest {

    private final ReposEnMemoire base = new ReposEnMemoire();

    private ActeServiceImpl service(Role role) {
        return new ActeServiceImpl(base.acteRepo, new ConsultationValidatorImpl(), Sessions.avec(1, role));
    }

    @Test
    void creerArrondiLeTarifEtRefuseUnLibelleEnDouble() {
        ActeDto a = service(Role.MEDECIN).creer(new ActeRequest(null, " Scellement ", "", new BigDecimal("150.456"), true, false));
        assertEquals("Scellement", a.libelle());
        assertEquals(new BigDecimal("150.46"), a.prixBase());
        assertTrue(a.actif());                              // un nouvel acte est toujours actif
        assertEquals(null, a.categorie());

        ChampsInvalidesException e = assertThrows(ChampsInvalidesException.class, () -> service(Role.MEDECIN)
                .creer(new ActeRequest(null, "consultation ET examen", null, BigDecimal.TEN, false, true)));
        assertTrue(e.getErreurs().containsKey("libelle"));
    }

    @Test
    void desactiverPlutotQueSupprimer() {
        ActeDto a = service(Role.MEDECIN).changerActivation(1L, false);
        assertFalse(a.actif());
        assertFalse(service(Role.MEDECIN).listerActifs().stream().anyMatch(x -> x.id() == 1L));
        assertTrue(service(Role.MEDECIN).listerTous().stream().anyMatch(x -> x.id() == 1L));
    }

    @Test
    void reserveAuMedecin() {
        assertThrows(AccessDeniedException.class, () -> service(Role.SECRETAIRE).listerTous());
        assertThrows(AccessDeniedException.class, () -> service(Role.ADMIN)
                .creer(new ActeRequest(null, "Test", null, BigDecimal.TEN, false, true)));
    }
}
