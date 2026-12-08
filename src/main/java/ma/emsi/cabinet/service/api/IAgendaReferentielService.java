package ma.emsi.cabinet.service.api;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;

import java.sql.SQLException;
import java.util.List;

public interface IAgendaReferentielService {

    List<PersonneOptionDTO> listerPatients()
            throws SQLException;

    List<PersonneOptionDTO> listerMedecins()
            throws SQLException;


}
