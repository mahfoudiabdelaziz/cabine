package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.model.entity.Role;

import ma.emsi.cabinet.repository.mysql.AccueilSansRdvDAO;
import java.sql.SQLException;
import java.util.Objects;

public class AccueilSansRdvService {
    private final AccueilSansRdvDAO dao;
    private final SessionService session;

    public AccueilSansRdvService(AccueilSansRdvDAO dao, SessionService session) { this.session = session; this.dao = Objects.requireNonNull(dao); }

    public long accueillir(long idPatient, long idMedecin, int duree, String motif) throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (idPatient <= 0 || idMedecin <= 0) {
            throw new IllegalArgumentException("Sélectionnez un patient et un médecin.");
        }
        if (duree < 15 || duree > 120 || duree % 15 != 0) {
            throw new IllegalArgumentException("Durée invalide.");
        }
        String texte = motif == null ? "" : motif.trim();
        if (texte.length() > 255) throw new IllegalArgumentException("Le motif dépasse 255 caractères.");
        return dao.accueillir(idPatient, idMedecin, duree, texte);
    }
}
