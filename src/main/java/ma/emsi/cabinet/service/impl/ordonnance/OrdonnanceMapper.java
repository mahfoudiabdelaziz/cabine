package ma.emsi.cabinet.service.impl.ordonnance;

import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.LigneOrdonnanceDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.model.entity.ordonnance.ConsultationReference;
import ma.emsi.cabinet.model.entity.ordonnance.Medicament;
import ma.emsi.cabinet.model.entity.ordonnance.Ordonnance;

/** Conversion entités → DTO du module Ordonnances. */
final class OrdonnanceMapper {

    private OrdonnanceMapper() {
    }

    static OrdonnanceDetailsDto versDto(Ordonnance o) {
        return new OrdonnanceDetailsDto(o.getId(), o.getNumero(), o.getDateEmission(), o.getIdConsultation(),
                o.getIdPatient(), o.getNomPatient(), o.getNomMedecin(), o.getRemarques(),
                o.getLignes().stream()
                        .map(l -> new LigneOrdonnanceDto(l.getMedicament().getLibelle(), l.getPosologie(),
                                l.getDureeJours(), l.getQuantite()))
                        .toList());
    }

    static MedicamentDto versDto(Medicament m) {
        return new MedicamentDto(m.getId(), m.getNom(), m.getForme(), m.getDosage(), m.getLibelle());
    }

    static ConsultationOptionDto versDto(ConsultationReference c) {
        return new ConsultationOptionDto(c.idConsultation(), c.nomPatient(), c.date(), c.statut());
    }
}
