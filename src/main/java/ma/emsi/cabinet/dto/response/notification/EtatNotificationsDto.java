package ma.emsi.cabinet.dto.response.notification;

import java.util.List;

/**
 * Ce que la cloche demande toutes les quelques secondes.
 * @param nonLues    nombre affiché sur la cloche
 * @param nouvelles  notifications non lues arrivées depuis la dernière demande, de la plus ancienne à la plus récente
 */
public record EtatNotificationsDto(int nonLues, List<NotificationDto> nouvelles) {
}
