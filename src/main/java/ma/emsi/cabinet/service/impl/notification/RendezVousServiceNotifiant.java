package ma.emsi.cabinet.service.impl.notification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;
import ma.emsi.cabinet.model.entity.RendezVous;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;
import ma.emsi.cabinet.service.api.IRendezVousService;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.notification.NotificationService;
import ma.emsi.cabinet.service.impl.RendezVousServiceImpl;

/**
 * Décorateur du service des rendez-vous (Souhaila) : il garde toutes ses règles et ajoute, autour,
 * les horaires du cabinet et les notifications entre le secrétariat et le médecin.
 *
 * <p>Le module Agenda n'est pas modifié : c'est la ligne {@code service.agenda.rdv} de application.properties
 * qui choisit cette classe à la place de {@link RendezVousServiceImpl}.</p>
 */
public class RendezVousServiceNotifiant implements IRendezVousService {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final IRendezVousService agenda;
    private final CabinetService cabinet;
    private final NotificationService notifications;
    private final ParcoursRepository parcours;

    public RendezVousServiceNotifiant(RendezVousServiceImpl agenda, CabinetService cabinet,
                                      NotificationService notifications, ParcoursRepository parcours) {
        this.agenda = agenda;
        this.cabinet = cabinet;
        this.notifications = notifications;
        this.parcours = parcours;
    }

    // ------------------------------------------------------------------ horaires du cabinet

    @Override
    public void planifier(RendezVous rdv) {
        if (rdv != null) {
            cabinet.verifierOuverture(rdv.getDebut(), rdv.getFin());
        }
        agenda.planifier(rdv);
    }

    @Override
    public void planifierDTO(RendezVousDTO dto) {
        if (dto != null) {
            cabinet.verifierOuverture(dto.debut(), dto.fin());
        }
        agenda.planifierDTO(dto);
    }

    @Override
    public boolean deplacer(long idRdv, LocalDateTime debut, LocalDateTime fin) {
        cabinet.verifierOuverture(debut, fin);
        return agenda.deplacer(idRdv, debut, fin);
    }

    // ------------------------------------------------------------------ notifications

    /** Le patient est là : le médecin concerné est prévenu. */
    @Override
    public boolean enregistrerArrivee(long idRdv) {
        boolean arrive = agenda.enregistrerArrivee(idRdv);
        if (arrive) {
            Annonces.sansBloquer(() -> parcours.passage(idRdv).ifPresent(p -> notifications.notifierMedecin(
                    p.idMedecin(), TypeNotification.PATIENT_ARRIVE,
                    p.patient() + " est en salle d'attente (rendez-vous de " + p.debut().format(HEURE) + ").", idRdv)));
        }
        return arrive;
    }

    /** Le médecin appelle le patient : le secrétariat le fait entrer. */
    @Override
    public boolean commencerConsultation(long idRdv) {
        boolean commencee = agenda.commencerConsultation(idRdv);
        if (commencee) {
            Annonces.sansBloquer(() -> parcours.passage(idRdv).ifPresent(p -> notifications.notifierSecretariat(
                    TypeNotification.PATIENT_APPELE,
                    p.medecin() + " appelle " + p.patient() + " : faites entrer le patient.", idRdv)));
        }
        return commencee;
    }

    // ------------------------------------------------------------------ inchangé

    @Override
    public boolean estDisponible(long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        return agenda.estDisponible(idMedecin, debut, fin);
    }

    @Override
    public List<RendezVous> afficherFileAttente() {
        return agenda.afficherFileAttente();
    }

    @Override
    public SalleAttenteDto lireSalle() {
        return agenda.lireSalle();
    }

    @Override
    public int compterEnAttente() {
        return agenda.compterEnAttente();
    }

    @Override
    public boolean confirmer(long idRdv) {
        return agenda.confirmer(idRdv);
    }

    @Override
    public boolean annuler(long idRdv) {
        return agenda.annuler(idRdv);
    }

    @Override
    public List<RendezVousDTO> listerRendezVous() {
        return agenda.listerRendezVous();
    }

    @Override
    public List<RendezVousPatientDto> listerParPatient(long idPatient) {
        return agenda.listerParPatient(idPatient);
    }

    @Override
    public List<RendezVousDTO> listerFileAttente() {
        return agenda.listerFileAttente();
    }

    @Override
    public boolean marquerAbsent(long idRdv) {
        return agenda.marquerAbsent(idRdv);
    }

    @Override
    public boolean terminerConsultation(long idRdv) {
        return agenda.terminerConsultation(idRdv);
    }
}
