package ma.emsi.cabinet.service.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.notification.NotificationServiceImpl;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;
import ma.emsi.cabinet.support.NotificationsEnMemoire;
import ma.emsi.cabinet.support.Sessions;

/** Qui reçoit quoi, et ce que la cloche annonce. */
class NotificationServiceImplTest {

    private final NotificationsEnMemoire base = new NotificationsEnMemoire();
    private final NotificationServiceImpl alami = service(2, Role.MEDECIN);
    private final NotificationServiceImpl bennani = service(4, Role.MEDECIN);
    private final NotificationServiceImpl sara = service(3, Role.SECRETAIRE);

    private NotificationServiceImpl service(long id, Role role) {
        return new NotificationServiceImpl(base, Sessions.avec(id, role));
    }

    @Test
    void larriveeDunPatientNePrevientQueSonMedecin() {
        sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Salma est arrivée.", 10L);

        var etat = alami.etat(0);
        assertEquals(1, etat.nonLues());
        assertEquals("Patient arrivé", etat.nouvelles().get(0).titre());
        assertEquals(10L, etat.nouvelles().get(0).idReference());
        assertEquals(0, bennani.etat(0).nonLues());
        assertEquals(0, sara.etat(0).nonLues(), "celle qui agit n'est pas notifiée");
    }

    @Test
    void laSituationFinancierePrevientToutLeSecretariat() {
        alami.notifierSecretariat(TypeNotification.SITUATION_FINANCIERE, "Salma : 350,00 DH à facturer.", 5L);

        assertEquals(1, sara.etat(0).nonLues());
        assertEquals(1, service(9, Role.SECRETAIRE).etat(0).nonLues());
        assertEquals(0, alami.etat(0).nonLues());
        assertEquals(0, service(1, Role.ADMIN).etat(0).nonLues());
    }

    @Test
    void unMedecinNestPasNotifieDeSaPropreAction() {
        alami.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Salma est arrivée.", 10L);
        assertTrue(base.lignes.isEmpty());
    }

    @Test
    void laClocheNannonceQueLesNouvellesNonLues() {
        for (int i = 1; i <= 5; i++) {
            sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Patient " + i, (long) i);
        }
        var debut = alami.etat(0);
        assertEquals(5, debut.nonLues());
        assertEquals(3, debut.nouvelles().size(), "au début de la session, seulement les dernières");
        assertEquals("Patient 5", debut.nouvelles().get(2).message());

        assertTrue(alami.etat(5).nouvelles().isEmpty());
        sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Patient 6", 6L);
        assertEquals("Patient 6", alami.etat(5).nouvelles().get(0).message());
    }

    @Test
    void chacunMarqueSesNotificationsCommeLues() {
        sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Un", 1L);
        sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "Deux", 2L);

        bennani.marquerLue(1);
        assertEquals(2, alami.etat(0).nonLues(), "un autre médecin ne peut pas les marquer");
        alami.marquerLue(1);
        assertEquals(1, alami.etat(0).nonLues());
        assertEquals(1, alami.marquerToutesLues());
        assertEquals(0, alami.etat(0).nonLues());
        assertTrue(alami.dernieres().stream().allMatch(n -> n.lue()));
        assertEquals("Deux", alami.dernieres().get(0).message(), "les plus récentes d'abord");
    }

    @Test
    void unMessageTropLongEstCoupeEtSansSessionToutEstRefuse() {
        sara.notifierMedecin(2, TypeNotification.PATIENT_ARRIVE, "x".repeat(900), 1L);
        assertEquals(300, base.lignes.get(0).message().length());
        assertFalse(base.lignes.get(0).lue());
        NotificationServiceImpl anonyme = new NotificationServiceImpl(base, new SessionServiceImpl());
        assertThrows(AccessDeniedException.class, anonyme::dernieres);
    }
}
