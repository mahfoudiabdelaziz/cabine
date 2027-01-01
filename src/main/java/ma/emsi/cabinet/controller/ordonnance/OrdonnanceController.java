package ma.emsi.cabinet.controller.ordonnance;

import java.util.List;
import ma.emsi.cabinet.dto.request.ordonnance.LigneOrdonnanceRequest;
import ma.emsi.cabinet.dto.request.ordonnance.OrdonnanceCreateRequest;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.ordonnance.OrdonnanceService;

/** Reçoit les actions de l'écran Ordonnances, construit les DTO et appelle le service. */
public class OrdonnanceController {

    private final OrdonnanceService service;
    private final CabinetService cabinet;

    public OrdonnanceController(OrdonnanceService service, CabinetService cabinet) {
        this.service = service;
        this.cabinet = cabinet;
    }

    /** En-tête imprimé sur l'ordonnance. */
    public EnteteCabinetDto entete() {
        return cabinet.entete();
    }

    public List<OrdonnanceDetailsDto> lister() {
        return service.ordonnancesDuMedecin();
    }

    public List<ConsultationOptionDto> consultations() {
        return service.consultationsDuMedecin();
    }

    public List<MedicamentDto> medicaments() {
        return service.medicamentsDisponibles();
    }

    public OrdonnanceDetailsDto emettre(long idConsultation, String remarques, List<LigneOrdonnanceRequest> lignes) {
        return service.emettre(new OrdonnanceCreateRequest(idConsultation, remarques, List.copyOf(lignes)));
    }

    public OrdonnanceDetailsDto trouver(long idOrdonnance) {
        return service.trouver(idOrdonnance);
    }
}
