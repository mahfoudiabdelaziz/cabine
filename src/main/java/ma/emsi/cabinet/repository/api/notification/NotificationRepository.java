package ma.emsi.cabinet.repository.api.notification;

import java.util.List;

import ma.emsi.cabinet.model.entity.notification.Notification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;

/**
 * Notifications entre les sessions (table notifications). Un utilisateur voit celles de son rôle qui lui sont
 * adressées, ou adressées à tout le rôle, sauf celles que sa propre action a créées.
 */
public interface NotificationRepository {

    void save(Notification notification);

    /** Les plus récentes d'abord. */
    List<Notification> pour(long idUtilisateur, Role role, int limite);

    /** Non lues dont l'identifiant dépasse apresId, de la plus ancienne à la plus récente. */
    List<Notification> nonLuesApres(long idUtilisateur, Role role, long apresId, int limite);

    int compterNonLues(long idUtilisateur, Role role);

    /** @return faux si cette notification n'est pas adressée à cet utilisateur */
    boolean marquerLue(long idNotification, long idUtilisateur, Role role);

    int marquerToutesLues(long idUtilisateur, Role role);
}
