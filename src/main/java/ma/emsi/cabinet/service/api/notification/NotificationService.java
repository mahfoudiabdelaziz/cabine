package ma.emsi.cabinet.service.api.notification;

import java.util.List;

import ma.emsi.cabinet.dto.response.notification.EtatNotificationsDto;
import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;

/** Notifications entre les sessions : secrétaire, médecin et administrateur ne travaillent pas sur le même poste. */
public interface NotificationService {

    /** Prévient un médecin précis. L'émetteur est l'utilisateur connecté. */
    void notifierMedecin(long idMedecin, TypeNotification type, String message, Long idReference);

    /** Prévient tout le secrétariat. */
    void notifierSecretariat(TypeNotification type, String message, Long idReference);

    /** Dernières notifications de l'utilisateur connecté, les plus récentes d'abord. */
    List<NotificationDto> dernieres();

    /**
     * État de la cloche : nombre de non lues, et notifications arrivées depuis la dernière demande.
     * @param apresId identifiant de la dernière notification déjà annoncée, 0 au début de la session
     */
    EtatNotificationsDto etat(long apresId);

    void marquerLue(long idNotification);

    int marquerToutesLues();
}
