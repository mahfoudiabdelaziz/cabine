package ma.emsi.cabinet.repository.api;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;

import java.sql.SQLException;
import java.util.List;

public interface IAgendaReferentielRepository {

    List<PersonneOptionDTO> listerPatients()
            throws SQLException;

    List<PersonneOptionDTO> listerMedecins()
            throws SQLException;


}
