package ma.emsi.cabinet.dto.mapper.consultation;

import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.model.entity.consultation.Intervention;

/** Conversion entités <-> DTO : la vue ne manipule jamais les entités. */
public final class ConsultationDtoMapper {

    private ConsultationDtoMapper() {
    }

    public static ActeDto toDto(Acte a) {
        return new ActeDto(a.getId(), a.getLibelle(), a.getCategorie(), a.getPrixBase(), a.isLocalise(), a.isActif());
    }

    public static Acte toEntity(ActeRequest r) {
        return new Acte(r.id(), r.libelle() == null ? null : r.libelle().trim(),
                r.categorie() == null || r.categorie().isBlank() ? null : r.categorie().trim(),
                r.prixBase(), r.localise(), r.actif());
    }

    public static InterventionDto toDto(Intervention i) {
        return new InterventionDto(i.getId(), i.getActeId(), i.getLibelleActe(), i.getDent(),
                i.getQuantite(), i.getPrixUnitaire(), i.getSousTotal());
    }

    public static ConsultationSummaryDto toSummary(Consultation c, String medecin) {
        return new ConsultationSummaryDto(c.getId(), c.getDateConsultation(), medecin,
                c.getStatut(), c.getInterventions().size(), c.getTotal());
    }

    public static ConsultationDetailsDto toDetails(Consultation c, String medecin) {
        List<InterventionDto> lignes = c.getInterventions().stream().map(ConsultationDtoMapper::toDto).toList();
        return new ConsultationDetailsDto(c.getId(), c.getDossierId(), c.getMedecinId(), medecin,
                c.getRdvId(), c.getDateConsultation(), c.getObservation(), c.getStatut(),
                c.getDateValidation(), lignes, c.getTotal());
    }
}
