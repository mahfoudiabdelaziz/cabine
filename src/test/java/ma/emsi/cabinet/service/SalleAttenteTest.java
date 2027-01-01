package ma.emsi.cabinet.service;

import static ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Passage;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.mysql.RendezVousDAO;
import ma.emsi.cabinet.service.impl.RendezVousServiceImpl;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;
import ma.emsi.cabinet.view.model.agenda.SalleAttenteTableModel;

class SalleAttenteTest {
    private static final LocalDateTime HEURE = LocalDateTime.of(2026, 12, 29, 10, 0);

    private static Passage ligne(long id, long medecin, LocalDateTime arrivee, String statut, Boolean direct) {
        return new Passage(id, medecin, "Patient " + id, "Dr " + medecin, HEURE.plusMinutes(id),
                arrivee, null, statut, direct, id + 100, null);
    }

    private static Passage arrive(long id, long medecin, long minutes) {
        return ligne(id, medecin, HEURE.minusMinutes(minutes), "ARRIVE", false);
    }

    @Test void laFileDuJourConserveLesAnciensHorsDuClassement() {
        var salle = new SalleAttenteDto(HEURE, List.of(arrive(1, 7, 1440), arrive(2, 7, -2),
                ligne(3, 7, null, "ARRIVE", null), arrive(4, 7, 4)));
        assertEquals(3, salle.liste(A_VERIFIER, 7).size());
        assertEquals(1, salle.liste(ATTENTE, 7).size());
        assertEquals(4L, salle.suivant(7).idRdv());
    }

    @Test void minuitSepareLesDeuxJours() {
        var minuit = HEURE.toLocalDate().atStartOfDay();
        var salle = new SalleAttenteDto(minuit, List.of(ligne(1, 7, minuit.minusSeconds(1), "ARRIVE", null),
                ligne(2, 7, minuit, "ARRIVE", null)));
        assertEquals(2L, salle.suivant(7).idRdv());
        assertEquals(1L, salle.liste(A_VERIFIER, 7).get(0).idRdv());
    }

    @Test void fifoParMedecinPuisIdentifiantEnCasDEgalite() {
        var salle = new SalleAttenteDto(HEURE, List.of(arrive(8, 7, 12), arrive(4, 7, 9),
                arrive(6, 7, 12), arrive(2, 8, 20)));
        assertEquals(6L, salle.suivant(7).idRdv());
        assertEquals(2L, salle.suivant(8).idRdv());
        assertNull(salle.suivant(0));
        assertNull(salle.suivant(15));
        var modele = new SalleAttenteTableModel();
        modele.remplacer(ATTENTE, salle.liste(ATTENTE, 0), HEURE);
        assertEquals("1", modele.getValueAt(0, 0));
        assertEquals("1", modele.getValueAt(1, 0));
        assertEquals("2", modele.getValueAt(2, 0));
        assertEquals("3", modele.getValueAt(3, 0));
    }

    @Test void uneConsultationEncoreOuverteBloqueUniquementSonMedecin() {
        var salle = new SalleAttenteDto(HEURE, List.of(ligne(1, 7, HEURE.minusDays(1), "EN_COURS", null),
                arrive(2, 7, 5), arrive(3, 9, 2), ligne(4, 9, HEURE.minusHours(1), "TERMINE", true)));
        assertNull(salle.suivant(7));
        assertEquals(1, salle.liste(EN_COURS, 0).size());
        assertEquals(1, salle.liste(TERMINE, 0).size());
        assertEquals(3L, salle.suivant(9).idRdv());
    }

    @Test void laDureeEvolueSansChangerLesRangs() {
        var modele = new SalleAttenteTableModel();
        modele.remplacer(ATTENTE, List.of(arrive(1, 2, 59), arrive(2, 2, 0)), HEURE);
        assertEquals("59 min", modele.getValueAt(0, 5));
        assertEquals("< 1 min", modele.getValueAt(1, 5));
        modele.actualiserHeure(HEURE.plusMinutes(6));
        assertEquals("1 h 05", modele.getValueAt(0, 5));
        assertEquals("6 min", modele.getValueAt(1, 5));
        assertEquals("2", modele.getValueAt(1, 0));
        assertFalse(modele.isCellEditable(0, 0));
    }

    @Test void leTypeDuPassageNeSeDevinePas() {
        assertEquals("Non précisé", ligne(1, 7, HEURE, "ARRIVE", null).typePassage());
        assertEquals("Sans RDV", ligne(2, 7, HEURE, "ARRIVE", true).typePassage());
        assertEquals("Avec RDV", ligne(3, 7, HEURE, "ARRIVE", false).typePassage());
    }

    private final SessionServiceImpl session = new SessionServiceImpl();
    private Long perimetre;
    private final RendezVousController controleur = new RendezVousController(
            new RendezVousServiceImpl(new RendezVousDAO(null) {
                @Override public SalleAttenteDto lireSalle(Long medecin) {
                    perimetre = medecin;
                    return new SalleAttenteDto(HEURE, List.of());
                }
                @Override public int compterEnAttente(Long medecin) {
                    perimetre = medecin;
                    return 0;
                }
                @Override public boolean commencerConsultation(long idRdv, long medecin) {
                    perimetre = medecin;
                    return true;
                }
            }, session));

    private void connecter(Role role) {
        session.ouvrir(new UtilisateurDetailsDto(8L, "test", "Compte test", role, true));
    }

    @Test void laSecretaireConsulteLeCabinetSansDemarrerDeConsultation() {
        connecter(Role.SECRETAIRE);
        perimetre = -1L;
        controleur.lireSalle();
        assertNull(perimetre);
        assertThrows(AccessDeniedException.class, () -> controleur.commencerConsultation(32));
    }

    @Test void leMedecinEstIdentifieParLaSession() {
        connecter(Role.MEDECIN);
        controleur.lireSalle();
        assertEquals(Long.valueOf(8L), perimetre);
        perimetre = null;
        controleur.compterEnAttente();
        assertEquals(Long.valueOf(8L), perimetre);
        perimetre = null;
        assertTrue(controleur.commencerConsultation(32));
        assertEquals(Long.valueOf(8L), perimetre);
        assertThrows(IllegalArgumentException.class, () -> controleur.commencerConsultation(0));
        assertThrows(IllegalArgumentException.class, () -> controleur.terminerConsultation(32));
    }

    @Test void accesInterditHorsSessionEtPourAdmin() {
        assertThrows(AccessDeniedException.class, () -> controleur.lireSalle());
        connecter(Role.ADMIN);
        assertThrows(AccessDeniedException.class, () -> controleur.compterEnAttente());
        assertThrows(AccessDeniedException.class, () -> controleur.lireSalle());
    }
}
