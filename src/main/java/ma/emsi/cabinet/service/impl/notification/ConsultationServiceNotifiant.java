package ma.emsi.cabinet.service.impl.notification;

import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;
import ma.emsi.cabinet.service.api.consultation.ConsultationService;
import ma.emsi.cabinet.service.api.notification.NotificationService;
import ma.emsi.cabinet.service.impl.consultation.ConsultationServiceImpl;

/**
 * Décorateur du service des consultations (Marouan) : à la clôture, la situation financière du patient change
 * et le secrétariat est prévenu. Les règles de la consultation ne sont pas modifiées ; la ligne
 * {@code service.consultation} de application.properties choisit cette classe.
 */
public class ConsultationServiceNotifiant implements ConsultationService {

    private final ConsultationService consultations;
    private final NotificationService notifications;
    private final ParcoursRepository parcours;

    public ConsultationServiceNotifiant(ConsultationServiceImpl consultations, NotificationService notifications,
                                        ParcoursRepository parcours) {
        this.consultations = consultations;
        this.notifications = notifications;
        this.parcours = parcours;
    }

    @Override
    public ConsultationDetailsDto cloturer(Long consultationId) {
        return annoncer(consultations.cloturer(consultationId));
    }

    @Override
    public ConsultationDetailsDto modifierEtCloturer(ConsultationUpdateRequest request) {
        return annoncer(consultations.modifierEtCloturer(request));
    }

    /** Appelée seulement si la clôture a réussi (sinon le service a levé une exception). */
    private ConsultationDetailsDto annoncer(ConsultationDetailsDto c) {
        Annonces.sansBloquer(() -> {
            String patient = parcours.patientDuDossier(c.dossierId()).orElse("Dossier n° " + c.dossierId());
            notifications.notifierSecretariat(TypeNotification.SITUATION_FINANCIERE,
                    patient + " : " + Dirhams.formater(c.total()) + " à facturer (consultation n° " + c.id() + ", "
                            + c.medecin() + ").", c.id());
        });
        return c;
    }

    // ------------------------------------------------------------------ inchangé

    @Override
    public List<DossierOptionDto> listerDossiers() {
        return consultations.listerDossiers();
    }

    @Override
    public List<RdvOptionDto> listerRdvDisponibles(Long dossierId) {
        return consultations.listerRdvDisponibles(dossierId);
    }

    @Override
    public List<ConsultationSummaryDto> historique(Long dossierId) {
        return consultations.historique(dossierId);
    }

    @Override
    public ConsultationDetailsDto consulter(Long consultationId) {
        return consultations.consulter(consultationId);
    }

    @Override
    public ConsultationDetailsDto creer(ConsultationCreateRequest request) {
        return consultations.creer(request);
    }

    @Override
    public ConsultationDetailsDto modifier(ConsultationUpdateRequest request) {
        return consultations.modifier(request);
    }

    @Override
    public ConsultationDetailsDto ajouterIntervention(Long consultationId, InterventionRequest request) {
        return consultations.ajouterIntervention(consultationId, request);
    }

    @Override
    public InterventionDto verifierIntervention(InterventionRequest request) {
        return consultations.verifierIntervention(request);
    }

    @Override
    public ConsultationDetailsDto supprimerIntervention(Long consultationId, Long interventionId) {
        return consultations.supprimerIntervention(consultationId, interventionId);
    }
}
