package ma.emsi.cabinet.dto.response.notification;

import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.notification.TypeNotification;

/** Notification telle que l'écran l'affiche. */
public record NotificationDto(long id, TypeNotification type, String titre, String message, String emetteur,
                              Long idReference, LocalDateTime creeeLe, boolean lue) {
}
