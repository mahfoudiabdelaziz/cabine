package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.repository.mysql.ModificationRdvDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
public class ModificationRdvService {
    private final ModificationRdvDAO dao;
    private final SessionService session;
    public ModificationRdvService(ModificationRdvDAO dao, SessionService session) { this.dao = dao; this.session = session; }
    public boolean modifier(long id, long ancienMedecin, long medecin, LocalDateTime debut, LocalDateTime fin, String motif) throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (id <= 0 || ancienMedecin <= 0 || medecin <= 0) throw new IllegalArgumentException("Identifiants invalides.");
        if (debut == null || fin == null || !fin.isAfter(debut) || debut.isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Choisissez un début futur et une fin après le début.");
        String m = motif == null ? "" : motif.trim();
        if (m.length() > 255) throw new IllegalArgumentException("Le motif dépasse 255 caractères.");
        return dao.modifier(id, ancienMedecin, medecin, debut, fin, m);
    }
}
