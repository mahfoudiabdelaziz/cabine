package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.model.entity.Role;

import ma.emsi.cabinet.service.api.IAgendaReferentielService;

import ma.emsi.cabinet.repository.api.IAgendaReferentielRepository;
import ma.emsi.cabinet.dto.response.PersonneOptionDTO;

import java.sql.SQLException;
import java.util.List;

public class AgendaReferentielServiceImpl
        implements IAgendaReferentielService {

    private final IAgendaReferentielRepository dao;
    private final SessionService session;


    public AgendaReferentielServiceImpl(
            IAgendaReferentielRepository dao, SessionService session) {
        this.session = session;
        this.dao = dao;
    }

    // LISTER LES PATIENTS

    @Override
    public List<PersonneOptionDTO> listerPatients()
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.listerPatients();
    }

    // LISTER LES MEDECINS

    @Override
    public List<PersonneOptionDTO> listerMedecins()
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.listerMedecins();
    }

}
