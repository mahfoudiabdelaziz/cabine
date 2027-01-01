package ma.emsi.cabinet.parcours;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.controller.cabinet.CabinetController;
import ma.emsi.cabinet.controller.caisse.CaisseController;
import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.controller.notification.NotificationController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.controller.utilisateur.UtilisateurController;
import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.Sexe;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Le scénario de la soutenance, joué par les contrôleurs sur la vraie base, avec trois sessions :
 * administrateur (cabinet et comptes) → secrétaire (patient, rendez-vous, arrivée) → médecin (appel, actes, clôture)
 * → secrétaire (notification, facture, paiement, caisse).
 *
 * <p>IGNORÉ si application.properties est absent ou MySQL arrêté. Tout ce qui est créé est effacé à la fin et la
 * fiche du cabinet est remise comme avant.</p>
 */
class ParcoursPatientMySqlTest {

    private static final char[] MOT_DE_PASSE = "Parcours2027".toCharArray();
    private final String suffixe = Long.toString(System.currentTimeMillis() % 10_000_000);
    private ApplicationContext contexte;
    private LoginController login;
    private Optional<CabinetDto> cabinetAvant = Optional.empty();
    private UtilisateurDetailsDto medecin;
    private UtilisateurDetailsDto secretaire;
    private Long idPatient;

    @BeforeEach
    void preparer() {
        Path fichier = Path.of("application.properties");
        assumeTrue(Files.isRegularFile(fichier), "application.properties absent : test ignoré");
        assumeTrue(LocalTime.now().isBefore(LocalTime.of(23, 0)), "trop tard pour un rendez-vous aujourd'hui");
        try {
            contexte = ApplicationContext.depuisFichier(fichier);
            try (Connection c = connexion()) {
                assumeTrue(c.isValid(2), "MySQL non disponible : test ignoré");
            }
        } catch (Exception e) {
            assumeTrue(false, "MySQL non disponible : test ignoré (" + e.getMessage() + ")");
        }
        login = contexte.getBean(LoginController.class);
    }

    @Test
    void duCabinetCreeJusquaLaCaisseMiseAJour() {
        // ----- session administrateur : cabinet et comptes
        enTantQuAdministrateur();
        CabinetController cabinet = contexte.getBean(CabinetController.class);
        cabinetAvant = cabinet.cabinet();
        cabinet.enregistrer("Cabinet du parcours", "1, rue du Test", "Rabat", "0537000001", null, null,
                LocalTime.MIDNIGHT, LocalTime.of(23, 59), EnumSet.allOf(DayOfWeek.class), 30);
        UtilisateurController comptes = contexte.getBean(UtilisateurController.class);
        medecin = comptes.creer("dr.test" + suffixe, MOT_DE_PASSE.clone(), "Dr Test Parcours", Role.MEDECIN);
        secretaire = comptes.creer("sec.test" + suffixe, MOT_DE_PASSE.clone(), "Secrétaire Parcours", Role.SECRETAIRE);
        assertThrows(AccessDeniedException.class, () -> contexte.getBean(PatientController.class).loadPage(0, ""));
        login.deconnecter();

        // ----- session secrétaire : patient, rendez-vous, arrivée
        connecter(secretaire);
        assertThrows(AccessDeniedException.class, comptes::lister);
        var patient = contexte.getBean(PatientController.class).save(new PatientCreateRequest("Parcours" + suffixe, "Salma",
                null, LocalDate.of(1994, 3, 12), Sexe.values()[1], "T" + suffixe, "0612345678", null, "Rabat", null,
                null, null, null, null, null, null, List.of()));
        idPatient = patient.id();
        RendezVousController agenda = contexte.getBean(RendezVousController.class);
        LocalDateTime debut = LocalDateTime.now().plusMinutes(5).withSecond(0).withNano(0);
        LocalDateTime fin = debut.plusMinutes(15);
        agenda.ajouter(new RendezVousDTO(0, idPatient, medecin.id(), debut, fin, "Douleur", "PLANIFIE", null));
        assertThrows(RuntimeException.class, () -> agenda.ajouter(
                new RendezVousDTO(0, 1, medecin.id(), debut.plusMinutes(5), fin, "Doublon", "PLANIFIE", null)),
                "le médecin n'est plus disponible à cette heure");
        long rdv = agenda.afficherTous().stream().filter(r -> r.idPatient() == idPatient).findFirst().orElseThrow().idRdv();
        assertTrue(agenda.enregistrerArrivee(rdv));
        login.deconnecter();

        // ----- session médecin : notification, appel, consultation, actes, clôture
        connecter(medecin);
        NotificationController cloche = contexte.getBean(NotificationController.class);
        var arrivee = cloche.etat(0);
        assertEquals(1, arrivee.nonLues());
        assertEquals(TypeNotification.PATIENT_ARRIVE, arrivee.nouvelles().get(0).type());
        var passage = agenda.lireSalle().liste(Etat.ATTENTE, medecin.id()).get(0);
        assertEquals(rdv, passage.idRdv());
        assertEquals("Avec RDV", passage.typePassage());
        assertTrue(agenda.commencerConsultation(rdv));
        ConsultationController consultations = contexte.getBean(ConsultationController.class);
        var acte = consultations.actesActifs().stream().filter(a -> a.localise()).findFirst().orElseThrow();
        var consultation = consultations.creer(passage.dossierId(), rdv, LocalDateTime.now(), "Carie profonde",
                List.of(consultations.ligne(acte.id(), "36", 1, null)));
        consultation = consultations.enregistrerEtCloturer(consultation.id(), consultation.dateConsultation(), "Carie profonde");
        BigDecimal total = consultation.total();
        assertTrue(total.signum() > 0);
        login.deconnecter();

        // ----- retour à la secrétaire : notification, situation financière, facture, paiement, caisse
        connecter(secretaire);
        var nouvelles = cloche.etat(0).nouvelles();
        assertTrue(nouvelles.stream().anyMatch(n -> n.type() == TypeNotification.PATIENT_APPELE));
        long idConsultation = consultation.id();
        var situation = nouvelles.stream().filter(n -> n.type() == TypeNotification.SITUATION_FINANCIERE
                && n.idReference() == idConsultation).findFirst().orElseThrow();
        assertTrue(situation.message().contains("Salma Parcours" + suffixe), situation.message());
        cloche.marquerLue(situation.id());

        FacturationController facturation = contexte.getBean(FacturationController.class);
        assertEquals(0, total.compareTo(situationDuPatient(facturation).aFacturer()));
        CaisseController caisse = contexte.getBean(CaisseController.class);
        BigDecimal caisseAvant = caisse.journal(null).total();

        var facture = facturation.generer(idConsultation);
        assertEquals(0, total.compareTo(facture.montantTotal()));
        assertThrows(ValidationException.class, () -> facturation.generer(idConsultation), "une seule facture");
        assertThrows(ValidationException.class,
                () -> facturation.encaisser(facture.id(), total.add(BigDecimal.ONE), ModePaiement.ESPECES));
        var reglee = facturation.encaisser(facture.id(), total, ModePaiement.ESPECES);
        assertEquals("Payée", reglee.statut());

        assertEquals(0, BigDecimal.ZERO.compareTo(situationDuPatient(facturation).resteAPayer()));
        var journal = caisse.journal(null);
        assertEquals(0, caisseAvant.add(total).compareTo(journal.total()), "la caisse augmente du montant encaissé");
        assertTrue(journal.lignes().stream().anyMatch(l -> l.numeroFacture().equals(facture.numero())));
        assertEquals("Cabinet du parcours", facturation.entete().nom(), "en-tête de la facture");
        login.deconnecter();

        // ----- le médecin apprend que son patient a payé
        connecter(medecin);
        assertTrue(cloche.etat(0).nouvelles().stream().anyMatch(n -> n.type() == TypeNotification.PAIEMENT_RECU));
        login.deconnecter();
    }

    private ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto situationDuPatient(FacturationController f) {
        return f.situations().stream().filter(s -> s.idPatient() == idPatient).findFirst().orElseThrow();
    }

    private void connecter(UtilisateurDetailsDto compte) {
        assertNotNull(login.connecter(compte.login(), MOT_DE_PASSE.clone()));
        assertEquals(compte.role(), login.utilisateurConnecte().role());
    }

    private void enTantQuAdministrateur() {
        contexte.getBean(SessionService.class).ouvrir(
                new UtilisateurDetailsDto(1, "admin", "Administrateur", Role.ADMIN, true));
    }

    // ------------------------------------------------------------------ nettoyage

    @AfterEach
    void nettoyer() throws Exception {
        if (contexte == null || login == null) {
            return;
        }
        long m = medecin == null ? -1 : medecin.id();
        long s = secretaire == null ? -1 : secretaire.id();
        long p = idPatient == null ? -1 : idPatient;
        try (Connection c = connexion()) {
            effacer(c, "DELETE FROM notifications WHERE id_emetteur IN (?, ?) OR id_destinataire = ?", m, s, m);
            effacer(c, "DELETE pa FROM paiements pa JOIN factures f ON f.id_facture = pa.id_facture WHERE f.id_patient = ?", p);
            effacer(c, "DELETE FROM factures WHERE id_patient = ?", p);
            effacer(c, "DELETE i FROM intervention i JOIN consultation co ON co.id = i.consultation_id WHERE co.medecin_id = ?", m);
            effacer(c, "DELETE FROM consultation WHERE medecin_id = ?", m);
            effacer(c, "DELETE FROM rendez_vous WHERE id_medecin = ?", m);
            effacer(c, "DELETE FROM dossiers_medicaux WHERE id_patient = ?", p);
            effacer(c, "DELETE FROM patients WHERE id_patient = ?", p);
            effacer(c, "DELETE FROM utilisateur WHERE id IN (?, ?)", m, s);
            if (medecin != null && cabinetAvant.isEmpty()) {
                effacer(c, "DELETE FROM cabinet");
            }
        }
        if (cabinetAvant.isPresent()) {
            enTantQuAdministrateur();
            CabinetDto f = cabinetAvant.get();
            contexte.getBean(CabinetController.class).enregistrer(f.nom(), f.adresse(), f.ville(), f.telephone(),
                    f.email(), f.ice(), f.ouverture(), f.fermeture(), f.joursOuverts(), f.dureeRdv());
        }
    }

    private static void effacer(Connection c, String sql, long... valeurs) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setLong(i + 1, valeurs[i]);
            }
            ps.executeUpdate();
        }
    }

    private Connection connexion() throws Exception {
        return DriverManager.getConnection(contexte.getPropriete("dataSource.url"),
                contexte.getPropriete("dataSource.user"), contexte.getPropriete("dataSource.pass"));
    }
}
