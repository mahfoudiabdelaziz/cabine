package ma.emsi.cabinet.service.api;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;

import java.util.List;

public interface IAgendaReferentielService {

    List<PersonneOptionDTO> listerPatients();

    List<PersonneOptionDTO> listerMedecins();


}
