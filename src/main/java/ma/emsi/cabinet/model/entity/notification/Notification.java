package ma.emsi.cabinet.model.entity.notification;

import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.utilisateur.Role;

/**
 * Message adressé à un rôle, ou à un seul utilisateur de ce rôle (table notifications).
 * @param id              null avant l'enregistrement
 * @param idDestinataire  null : tous les utilisateurs du rôle (ex. tout le secrétariat)
 * @param idEmetteur      utilisateur dont l'action a créé la notification ; il ne la reçoit pas
 * @param nomEmetteur     lu en base, null à la création
 * @param idReference     rendez-vous, consultation ou facture concerné
 * @param creeeLe         donnée par la base, null à la création
 */
public record Notification(Long id, TypeNotification type, String message, Role role, Long idDestinataire,
                           Long idEmetteur, String nomEmetteur, Long idReference, LocalDateTime creeeLe, boolean lue) {

    public static Notification nouvelle(TypeNotification type, String message, Role role, Long idDestinataire,
                                        Long idEmetteur, Long idReference) {
        return new Notification(null, type, message, role, idDestinataire, idEmetteur, null, idReference, null, false);
    }
}
