package ma.emsi.cabinet.controller.notification;

import java.util.List;

import ma.emsi.cabinet.dto.response.notification.EtatNotificationsDto;
import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.service.api.notification.NotificationService;

/** Contrôleur de la cloche de notifications (Abdelaziz). */
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    public List<NotificationDto> dernieres() {
        return service.dernieres();
    }

    public EtatNotificationsDto etat(long apresId) {
        return service.etat(apresId);
    }

    public void marquerLue(long idNotification) {
        service.marquerLue(idNotification);
    }

    public int marquerToutesLues() {
        return service.marquerToutesLues();
    }
}
