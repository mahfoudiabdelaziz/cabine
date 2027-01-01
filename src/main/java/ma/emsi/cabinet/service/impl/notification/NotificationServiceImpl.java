package ma.emsi.cabinet.service.impl.notification;

import java.util.List;

import ma.emsi.cabinet.dto.response.notification.EtatNotificationsDto;
import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.notification.Notification;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.notification.NotificationRepository;
import ma.emsi.cabinet.service.api.notification.NotificationService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Règles des notifications (Abdelaziz) :
 * <ul>
 *   <li>une notification va à un médecin précis ou à tout le secrétariat ;</li>
 *   <li>celui dont l'action l'a créée ne la reçoit pas ;</li>
 *   <li>chacun ne lit et ne marque que les siennes ;</li>
 *   <li>au début de la session, seules les {@value #ANNONCES} dernières non lues sont annoncées à l'écran.</li>
 * </ul>
 */
public class NotificationServiceImpl implements NotificationService {

    static final int HISTORIQUE = 30;
    static final int ANNONCES = 3;
    private static final int MESSAGE_MAX = 300;

    private final NotificationRepository notifications;
    private final SessionService session;

    public NotificationServiceImpl(NotificationRepository notifications, SessionService session) {
        this.notifications = notifications;
        this.session = session;
    }

    @Override
    public void notifierMedecin(long idMedecin, TypeNotification type, String message, Long idReference) {
        UtilisateurDetailsDto emetteur = connecte();
        if (emetteur.id() == idMedecin) {
            return;                                                // le médecin sait ce qu'il vient de faire
        }
        enregistrer(Notification.nouvelle(type, message, Role.MEDECIN, idMedecin, emetteur.id(), idReference));
    }

    @Override
    public void notifierSecretariat(TypeNotification type, String message, Long idReference) {
        enregistrer(Notification.nouvelle(type, message, Role.SECRETAIRE, null, connecte().id(), idReference));
    }

    @Override
    public List<NotificationDto> dernieres() {
        UtilisateurDetailsDto u = connecte();
        return notifications.pour(u.id(), u.role(), HISTORIQUE).stream().map(NotificationServiceImpl::versDto).toList();
    }

    @Override
    public EtatNotificationsDto etat(long apresId) {
        UtilisateurDetailsDto u = connecte();
        return new EtatNotificationsDto(notifications.compterNonLues(u.id(), u.role()),
                notifications.nonLuesApres(u.id(), u.role(), apresId, ANNONCES).stream()
                        .map(NotificationServiceImpl::versDto).toList());
    }

    @Override
    public void marquerLue(long idNotification) {
        UtilisateurDetailsDto u = connecte();
        notifications.marquerLue(idNotification, u.id(), u.role());
    }

    @Override
    public int marquerToutesLues() {
        UtilisateurDetailsDto u = connecte();
        return notifications.marquerToutesLues(u.id(), u.role());
    }

    private void enregistrer(Notification n) {
        if (n.type() == null || n.message() == null || n.message().isBlank()) {
            throw new ValidationException("Notification vide.");
        }
        notifications.save(n.message().length() <= MESSAGE_MAX ? n
                : Notification.nouvelle(n.type(), n.message().substring(0, MESSAGE_MAX), n.role(), n.idDestinataire(),
                        n.idEmetteur(), n.idReference()));
    }

    private UtilisateurDetailsDto connecte() {
        return session.exigerRole(Role.values());
    }

    private static NotificationDto versDto(Notification n) {
        return new NotificationDto(n.id(), n.type(), n.type().libelle(), n.message(), n.nomEmetteur(), n.idReference(),
                n.creeeLe(), n.lue());
    }
}
