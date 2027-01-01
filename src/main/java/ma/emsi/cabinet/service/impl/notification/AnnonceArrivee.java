package ma.emsi.cabinet.service.impl.notification;

import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;
import ma.emsi.cabinet.service.api.notification.NotificationService;

/** Arrivée d'un patient sans rendez-vous (écran « Accueil patient ») : le médecin choisi est prévenu. */
public class AnnonceArrivee {

    private final NotificationService notifications;
    private final ParcoursRepository parcours;

    public AnnonceArrivee(NotificationService notifications, ParcoursRepository parcours) {
        this.notifications = notifications;
        this.parcours = parcours;
    }

    public void sansRendezVous(long idRdv) {
        Annonces.sansBloquer(() -> parcours.passage(idRdv).ifPresent(p -> notifications.notifierMedecin(
                p.idMedecin(), TypeNotification.PATIENT_ARRIVE,
                p.patient() + " est en salle d'attente (sans rendez-vous).", idRdv)));
    }
}
