package ma.emsi.cabinet.service.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.cabinet.Cabinet;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;
import ma.emsi.cabinet.service.impl.RendezVousServiceImpl;
import ma.emsi.cabinet.service.impl.cabinet.CabinetServiceImpl;
import ma.emsi.cabinet.service.impl.consultation.ConsultationServiceImpl;
import ma.emsi.cabinet.service.impl.facturation.PaiementServiceImpl;
import ma.emsi.cabinet.service.impl.notification.ConsultationServiceNotifiant;
import ma.emsi.cabinet.service.impl.notification.NotificationServiceImpl;
import ma.emsi.cabinet.service.impl.notification.PaiementServiceNotifiant;
import ma.emsi.cabinet.service.impl.notification.RendezVousServiceNotifiant;
import ma.emsi.cabinet.support.CabinetEnMemoire;
import ma.emsi.cabinet.support.NotificationsEnMemoire;
import ma.emsi.cabinet.support.Sessions;

/** Les décorateurs gardent le résultat du service d'origine et ajoutent la notification, seulement en cas de succès. */
class DecorateursTest {

    private static final LocalDateTime DEBUT = LocalDate.now().atTime(10, 30);
    private final NotificationsEnMemoire base = new NotificationsEnMemoire();
    private final CabinetEnMemoire cabinet = new CabinetEnMemoire();
    private final List<String> appels = new ArrayList<>();
    private boolean resultat = true;
    private final ParcoursRepository parcours = new ParcoursRepository() {
        @Override
        public Optional<Passage> passage(long idRdv) {
            return Optional.of(new Passage(idRdv, "Salma Bennis", 2, "Dr Youssef Alami", DEBUT));
        }

        @Override
        public Optional<String> patientDuDossier(long idDossier) {
            return Optional.of("Salma Bennis");
        }

        @Override
        public Optional<Long> medecinDeLaFacture(long idFacture) {
            return Optional.of(2L);
        }
    };

    private NotificationServiceImpl notifications(long id, Role role) {
        return new NotificationServiceImpl(base, Sessions.avec(id, role));
    }

    private RendezVousServiceNotifiant agenda(long id, Role role) {
        RendezVousServiceImpl origine = new RendezVousServiceImpl(null, null) {
            @Override
            public boolean enregistrerArrivee(long idRdv) {
                return resultat;
            }

            @Override
            public boolean commencerConsultation(long idRdv) {
                return resultat;
            }

            @Override
            public void planifierDTO(RendezVousDTO dto) {
                appels.add("planifier " + dto.debut().toLocalTime());
            }

            @Override
            public boolean deplacer(long idRdv, LocalDateTime debut, LocalDateTime fin) {
                return appels.add("deplacer " + debut.toLocalTime());
            }
        };
        return new RendezVousServiceNotifiant(origine,
                new CabinetServiceImpl(cabinet, Sessions.avec(id, role), new Properties()), notifications(id, role), parcours);
    }

    @Test
    void larriveePrevientLeMedecinEtLappelPrevientLeSecretariat() {
        assertTrue(agenda(3, Role.SECRETAIRE).enregistrerArrivee(7));
        assertEquals(TypeNotification.PATIENT_ARRIVE, base.lignes.get(0).type());
        assertEquals("Salma Bennis est en salle d'attente (rendez-vous de 10:30).", base.lignes.get(0).message());
        assertEquals(2L, base.lignes.get(0).idDestinataire());

        assertTrue(agenda(2, Role.MEDECIN).commencerConsultation(7));
        assertEquals("Dr Youssef Alami appelle Salma Bennis : faites entrer le patient.", base.lignes.get(1).message());
        assertEquals(Role.SECRETAIRE, base.lignes.get(1).role());
    }

    @Test
    void uneActionRefuseeNenvoieRien() {
        resultat = false;
        assertFalse(agenda(3, Role.SECRETAIRE).enregistrerArrivee(7));
        assertFalse(agenda(2, Role.MEDECIN).commencerConsultation(7));
        assertTrue(base.lignes.isEmpty());
    }

    @Test
    void lesHorairesDuCabinetSontVerifiesAvantLagenda() {
        cabinet.fiche = new Cabinet(1L, "Cabinet", "Adresse", "Rabat", "0537123456", null, null, LocalTime.of(9, 0),
                LocalTime.of(18, 0), Set.of(DayOfWeek.values()), 30);
        LocalDate demain = LocalDate.now().plusDays(1);
        RendezVousServiceNotifiant agenda = agenda(3, Role.SECRETAIRE);

        agenda.planifierDTO(rdv(demain.atTime(9, 0)));
        assertThrows(ValidationException.class, () -> agenda.planifierDTO(rdv(demain.atTime(20, 0))));
        assertThrows(ValidationException.class,
                () -> agenda.deplacer(7, demain.atTime(7, 0), demain.atTime(7, 30)));
        assertEquals(List.of("planifier 09:00"), appels, "un créneau refusé n'arrive pas jusqu'à l'agenda");
    }

    @Test
    void laClotureAnnonceLeMontantAFacturer() {
        ConsultationDetailsDto cloturee = new ConsultationDetailsDto(5L, 12L, 2L, "Dr Youssef Alami", 7L, DEBUT, null,
                StatutConsultation.VALIDEE, DEBUT, List.of(), new BigDecimal("1250.00"));
        ConsultationServiceImpl origine = new ConsultationServiceImpl(null, null, null, null, null, null, null) {
            @Override
            public ConsultationDetailsDto cloturer(Long id) {
                return cloturee;
            }
        };
        var service = new ConsultationServiceNotifiant(origine, notifications(2, Role.MEDECIN), parcours);

        assertEquals(cloturee, service.cloturer(5L));
        String message = base.lignes.get(0).message().replaceAll("\\h", " ");
        assertEquals("Salma Bennis : 1 250,00 DH à facturer (consultation n° 5, Dr Youssef Alami).",
                message.replace('\u202f', ' '));
        assertEquals(5L, base.lignes.get(0).idReference());
    }

    @Test
    void lePaiementPrevientLeMedecinEtUneNotificationEnPanneNeBloquePas() {
        FactureDetailsDto facture = new FactureDetailsDto(9, "FAC-1", LocalDate.now(), 5, 4, "Salma Bennis",
                new BigDecimal("350"), new BigDecimal("350"), BigDecimal.ZERO, "Payée", List.of(), List.of());
        PaiementServiceImpl origine = new PaiementServiceImpl(null, null, null, null) {
            @Override
            public FactureDetailsDto encaisser(PaiementRequest requete) {
                return facture;
            }
        };
        PaiementRequest paiement = new PaiementRequest(9, new BigDecimal("350"), ModePaiement.ESPECES);
        new PaiementServiceNotifiant(origine, notifications(3, Role.SECRETAIRE), parcours).encaisser(paiement);
        assertEquals("Salma Bennis a réglé 350,00 DH (Espèces). Reste dû : 0,00 DH.", base.lignes.get(0).message());

        var enPanne = new NotificationServiceImpl(new NotificationsEnMemoire() {
            @Override
            public void save(ma.emsi.cabinet.model.entity.notification.Notification n) {
                throw new ma.emsi.cabinet.exception.RepositoryException("base arrêtée", null);
            }
        }, Sessions.avec(3, Role.SECRETAIRE));
        assertEquals(facture, new PaiementServiceNotifiant(origine, enPanne, parcours).encaisser(paiement));
    }

    private static RendezVousDTO rdv(LocalDateTime debut) {
        return new RendezVousDTO(0, 1, 2, debut, debut.plusMinutes(30), "Contrôle", "PLANIFIE", null);
    }
}
