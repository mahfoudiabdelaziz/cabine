package ma.emsi.cabinet.service.api.ordonnance;

import java.util.List;
import ma.emsi.cabinet.dto.request.ordonnance.OrdonnanceCreateRequest;
import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;

/**
 * Cas d'utilisation du module Ordonnances (réservé au médecin : secret médical).
 */
public interface OrdonnanceService {

    /** Consultations du médecin connecté, auxquelles il peut rattacher une ordonnance. */
    List<ConsultationOptionDto> consultationsDuMedecin();

    /** Médicaments actifs du catalogue. */
    List<MedicamentDto> medicamentsDisponibles();

    /**
     * Émet une ordonnance pour une consultation existante du médecin connecté.
     * Refusée si la consultation est absente, si elle appartient à un autre médecin ou si une ligne est invalide.
     */
    OrdonnanceDetailsDto emettre(OrdonnanceCreateRequest requete);

    /** Ordonnances émises par le médecin connecté, les plus récentes d'abord. */
    List<OrdonnanceDetailsDto> ordonnancesDuMedecin();

    /** Ordonnances rattachées à une consultation. */
    List<OrdonnanceDetailsDto> ordonnancesDeLaConsultation(long idConsultation);

    OrdonnanceDetailsDto trouver(long idOrdonnance);
}
