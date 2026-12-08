package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.model.entity.Role;

import ma.emsi.cabinet.repository.mysql.IndisponibiliteDAO;
import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class IndisponibiliteService {
    private final SessionService session;
    private final IndisponibiliteDAO dao;
    public IndisponibiliteService(IndisponibiliteDAO dao, SessionService session) { this.dao = dao; this.session = session; }
    public List<IndisponibiliteDTO> lister() throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE); return dao.lister(); }
    public void ajouter(IndisponibiliteDTO i) throws SQLException {
        long medecinConnecte = session.exigerRole(Role.MEDECIN).id();
        if (i != null && i.idMedecin() != medecinConnecte) throw new SecurityException("Agenda d’un autre médecin.");
        if (i == null || i.idMedecin() <= 0 || i.debut() == null || i.fin() == null
                || !i.fin().isAfter(i.debut()) || !i.fin().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Choisissez un médecin et une période valide non terminée.");
        if (i.motif() == null || i.motif().isBlank() || i.motif().length() > 255)
            throw new IllegalArgumentException("Le motif est obligatoire (255 caractères maximum).");
        dao.ajouter(new IndisponibiliteDTO(0,i.idMedecin(),i.debut(),i.fin(),i.motif().trim()));
    }
    public boolean supprimer(IndisponibiliteDTO i) throws SQLException {
        long medecinConnecte = session.exigerRole(Role.MEDECIN).id();
        if (i != null && i.idMedecin() != medecinConnecte) throw new SecurityException("Agenda d’un autre médecin.");
        if (i == null || i.id() <= 0 || i.idMedecin() <= 0) throw new IllegalArgumentException("Blocage introuvable.");
        return dao.supprimer(i);
    }
}
