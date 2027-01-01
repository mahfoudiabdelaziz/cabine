package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.dto.response.RendezVousDTO;

import ma.emsi.cabinet.model.entity.RendezVous;

public class RendezVousMapper {

    public static RendezVousDTO versDTO(RendezVous rdv) {

        return new RendezVousDTO(
                rdv.getIdRdv(),
                rdv.getIdPatient(),
                rdv.getIdMedecin(),
                rdv.getDebut(),
                rdv.getFin(),
                rdv.getMotif(),
                rdv.getStatut(),
                rdv.getHeureArrivee()
        );
    }

    public static RendezVous versModel(RendezVousDTO dto) {

        return new RendezVous(
                dto.idPatient(),
                dto.idMedecin(),
                dto.debut(),
                dto.fin(),
                dto.motif()
        );
    }
}
