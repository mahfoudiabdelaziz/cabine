package ma.emsi.cabinet.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.controller.IndisponibiliteController;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.mysql.IndisponibiliteDAO;
import ma.emsi.cabinet.repository.mysql.RendezVousDAO;
import ma.emsi.cabinet.service.impl.IndisponibiliteService;
import ma.emsi.cabinet.service.impl.RendezVousServiceImpl;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;
import ma.emsi.cabinet.view.model.patient.RendezVousPatientTableModel;

/** Contrôleurs et services réels, avec des DAO de test qui n'ouvrent aucune connexion. */
class AgendaDossierTest {
    private final SessionServiceImpl session = new SessionServiceImpl();
    private final LocalDateTime debut = LocalDateTime.now().plusDays(3).withNano(0);
    private final IndisponibiliteDTO blocage = new IndisponibiliteDTO(4, 8, debut, debut.plusHours(2), " Réunion ");
    private final RendezVousPatientDto rdv = new RendezVousPatientDto(
            debut, debut.plusMinutes(30), "Médecin test", null, "CONFIRME");

    private IndisponibiliteDTO enregistrement;
    private final IndisponibiliteController indispos = new IndisponibiliteController(
            new IndisponibiliteService(new IndisponibiliteDAO(null, null) {
                @Override public void ajouter(IndisponibiliteDTO i) { enregistrement = i; }
                @Override public boolean supprimer(IndisponibiliteDTO i) { return i.equals(blocage); }
            }, session));
    private final RendezVousController agenda = new RendezVousController(
            new RendezVousServiceImpl(new RendezVousDAO(null) {
                @Override public List<RendezVousPatientDto> listerParPatient(long idPatient) {
                    return idPatient == 4_000_000_019L ? List.of(rdv) : List.of();
                }
            }, session));

    private void connecter(long id, Role role) {
        session.ouvrir(new UtilisateurDetailsDto(id, "test", "Compte test", role, true));
    }

    @Test
    void secretairePeutBloquerPourLeMedecinChoisiMaisPasSupprimer() {
        connecter(27, Role.SECRETAIRE);
        indispos.ajouter(blocage);
        assertEquals(8L, enregistrement.idMedecin());
        assertEquals("Réunion", enregistrement.motif());
        assertThrows(AccessDeniedException.class, () -> indispos.supprimer(blocage));
    }

    @Test
    void medecinGereUniquementSesPropresBlocages() {
        connecter(9, Role.MEDECIN);
        assertThrows(AccessDeniedException.class, () -> indispos.ajouter(blocage));
        assertThrows(AccessDeniedException.class, () -> indispos.supprimer(blocage));
        assertNull(enregistrement);
        connecter(8, Role.MEDECIN);
        indispos.ajouter(blocage);
        assertEquals(8L, enregistrement.idMedecin());
        assertTrue(indispos.supprimer(blocage));
    }

    @Test
    void secretaireDoitFournirMedecinPeriodeEtMotifValides() {
        connecter(27, Role.SECRETAIRE);
        for (var invalide : List.of(
                new IndisponibiliteDTO(0, 0, debut, debut.plusHours(1), "Congé"),
                new IndisponibiliteDTO(0, 8, debut, debut.minusHours(1), "Congé"),
                new IndisponibiliteDTO(0, 8, debut.minusDays(8), debut.minusDays(7), "Congé"),
                new IndisponibiliteDTO(0, 8, debut, debut.plusHours(1), " "))) {
            assertThrows(IllegalArgumentException.class, () -> indispos.ajouter(invalide));
        }
        assertNull(enregistrement);
    }

    @Test
    void accesRefuseSansSessionEtPourUnAdministrateur() {
        assertThrows(AccessDeniedException.class, () -> indispos.ajouter(blocage));
        assertThrows(AccessDeniedException.class, () -> agenda.afficherParPatient(19L));
        connecter(5, Role.ADMIN);
        assertThrows(AccessDeniedException.class, () -> indispos.ajouter(blocage));
        assertThrows(AccessDeniedException.class, () -> agenda.afficherParPatient(19L));
    }

    @Test
    void lesDeuxRolesTransmettentLeBonIdentifiantPatientSansLeTronquer() {
        for (Role role : List.of(Role.MEDECIN, Role.SECRETAIRE)) {
            connecter(8, role);
            assertEquals(List.of(rdv), agenda.afficherParPatient(4_000_000_019L));
            assertTrue(agenda.afficherParPatient(31L).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> agenda.afficherParPatient(0L));
        }
    }

    @Test
    void laListeEnLectureSeuleNeConservePasLesAnciennesLignes() {
        var modele = new RendezVousPatientTableModel();
        modele.remplacer(List.of(rdv));
        assertEquals(5, modele.getColumnCount());
        assertFalse(modele.isCellEditable(0, 3));
        assertEquals(rdv.medecin(), modele.getValueAt(0, 2));
        assertEquals("—", modele.getValueAt(0, 3));
        assertEquals(rdv.statut(), modele.getValueAt(0, 4));
        modele.remplacer(List.of());
        assertEquals(0, modele.getRowCount());
    }
}
