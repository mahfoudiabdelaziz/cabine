package ma.emsi.cabinet.service.impl.facturation;

import java.util.List;
import ma.emsi.cabinet.dto.response.facturation.ConsultationAFacturerDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.LigneFactureDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.facturation.Paiement;

/** Conversion entités → DTO de la facturation. */
final class FacturationMapper {

    private FacturationMapper() {
    }

    static FactureDetailsDto versDto(Facture f, List<Paiement> paiements) {
        return new FactureDetailsDto(f.getId(), f.getNumero(), f.getDateFacture(), f.getIdConsultation(),
                f.getIdPatient(), f.getNomPatient(), f.getMontantTotal(), f.getMontantPaye(), f.getResteDu(),
                f.getStatut().getLibelle(),
                f.getLignes().stream()
                        .map(l -> new LigneFactureDto(l.getLibelle(), l.getQuantite(), l.getPrixUnitaire(), l.getMontant()))
                        .toList(),
                paiements.stream().map(FacturationMapper::versDto).toList());
    }

    static PaiementDto versDto(Paiement p) {
        return new PaiementDto(p.getId(), p.getIdFacture(), p.getDatePaiement(), p.getMontant(), p.getMode().getLibelle());
    }

    static ConsultationAFacturerDto versDto(ConsultationFacturable c) {
        return new ConsultationAFacturerDto(c.idConsultation(), c.nomPatient(), c.nomMedecin(), c.date(), c.montant());
    }
}
