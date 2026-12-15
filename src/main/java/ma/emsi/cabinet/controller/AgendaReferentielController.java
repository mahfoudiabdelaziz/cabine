package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.service.api.IAgendaReferentielService;

import java.util.List;

public class AgendaReferentielController {

    private final IAgendaReferentielService service;


    public AgendaReferentielController(
            IAgendaReferentielService service) {
        this.service = service;
    }

    // LISTER LES PATIENTS

    public List<PersonneOptionDTO> listerPatients() {

        return service.listerPatients();
    }

    // LISTER LES MEDECINS

    public List<PersonneOptionDTO> listerMedecins() {

        return service.listerMedecins();
    }

}
