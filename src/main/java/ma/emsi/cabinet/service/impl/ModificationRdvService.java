package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.mysql.ModificationRdvDAO;
import java.time.LocalDateTime;
public class ModificationRdvService {
    private final ModificationRdvDAO dao;
    private final SessionService session;
    private final CabinetService cabinet;
    public ModificationRdvService(ModificationRdvDAO dao, SessionService session, CabinetService cabinet) {
        this.dao = dao; this.session = session; this.cabinet = cabinet;
    }
    public boolean modifier(long id, long ancienMedecin, long medecin, LocalDateTime debut, LocalDateTime fin, String motif) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (id <= 0 || ancienMedecin <= 0 || medecin <= 0) throw new IllegalArgumentException("Identifiants invalides.");
        if (debut == null || fin == null || !fin.isAfter(debut) || debut.isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Choisissez un début futur et une fin après le début.");
        cabinet.verifierOuverture(debut, fin);                               // horaires de l'écran Cabinet
        String m = motif == null ? "" : motif.trim();
        if (m.length() > 255) throw new IllegalArgumentException("Le motif dépasse 255 caractères.");
        return dao.modifier(id, ancienMedecin, medecin, debut, fin, m);
    }
}
