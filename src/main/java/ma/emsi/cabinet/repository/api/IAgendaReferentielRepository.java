package ma.emsi.cabinet.repository.api;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;

import java.util.List;

public interface IAgendaReferentielRepository {

    List<PersonneOptionDTO> listerPatients();

    List<PersonneOptionDTO> listerMedecins();


}
