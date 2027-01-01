package ma.emsi.cabinet.service.agenda;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.IRendezVousRepository;
import ma.emsi.cabinet.service.impl.RendezVousServiceImpl;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Contrats métier et droits sans base. Les scénarios MySQL sont à exécuter séparément. */
class AgendaServiceTest {
    private final List<String> appels = new ArrayList<>();
    private final SessionServiceImpl session = new SessionServiceImpl();
    private boolean conflit;
    private RendezVousServiceImpl service;
    private final LocalDateTime debut = LocalDateTime.now().plusDays(1);

    @BeforeEach void preparer() {
        IRendezVousRepository repo = (IRendezVousRepository) Proxy.newProxyInstance(
                IRendezVousRepository.class.getClassLoader(), new Class<?>[]{IRendezVousRepository.class},
                (proxy, methode, args) -> {
                    appels.add(methode.getName());
                    if (methode.getName().equals("ajouter") && conflit)
                        throw new IllegalArgumentException("Médecin indisponible sur ce créneau.");
                    if (methode.getName().equals("existeChevauchement")) return conflit;
                    if (methode.getReturnType() == boolean.class) return true;
                    return null;
                });
        service = new RendezVousServiceImpl(repo, session);
        connecter(Role.SECRETAIRE);
    }
    private void connecter(Role role) {
        session.ouvrir(new UtilisateurDetailsDto(2L, "demo", "Compte fictif", role, true));
    }
    private RendezVousDTO rdv(LocalDateTime d, LocalDateTime f) {
        return new RendezVousDTO(0L, 1L, 2L, d, f, "Contrôle", "PLANIFIE", null);
    }
    @Test void planificationConfirmerArriver() {
        service.planifierDTO(rdv(debut, debut.plusMinutes(30)));
        assertTrue(service.confirmer(1L));
        assertTrue(service.enregistrerArrivee(1L));
        assertEquals(List.of("ajouter", "confirmer", "enregistrerArrivee"), appels);
    }
    @Test void datesInvalidesRefuseesAvantRepository() {
        assertThrows(IllegalArgumentException.class, () -> service.planifierDTO(rdv(debut, debut.minusMinutes(1))));
        assertThrows(IllegalArgumentException.class, () -> service.planifierDTO(rdv(debut.minusDays(3), debut.minusDays(2))));
        assertTrue(appels.isEmpty());
    }
    @Test void conflitRetourneParRepository() {
        conflit = true;
        assertFalse(service.estDisponible(2L, debut, debut.plusMinutes(30)));
        assertThrows(IllegalArgumentException.class, () -> service.planifierDTO(rdv(debut, debut.plusMinutes(30))));
    }
    @Test void secretaireNeCommencePasConsultation() {
        assertThrows(AccessDeniedException.class, () -> service.commencerConsultation(1L));
        assertTrue(appels.isEmpty());
    }
    @Test void medecinPossedeDroitsCommunsEtPriseEnCharge() {
        connecter(Role.MEDECIN);
        assertTrue(service.confirmer(1L));
        assertTrue(service.commencerConsultation(1L));
        assertThrows(IllegalArgumentException.class, () -> service.terminerConsultation(1L));
        assertEquals(List.of("confirmer", "commencerConsultation"), appels);
    }
    @Test void adminNePlanifiePas() {
        connecter(Role.ADMIN);
        assertThrows(AccessDeniedException.class, () -> service.planifierDTO(rdv(debut, debut.plusMinutes(30))));
        assertTrue(appels.isEmpty());
    }
}
