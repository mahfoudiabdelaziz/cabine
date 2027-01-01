package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.impl.notification.AnnonceArrivee;
import ma.emsi.cabinet.model.entity.utilisateur.Role;

import ma.emsi.cabinet.repository.mysql.AccueilSansRdvDAO;
import java.util.Objects;

public class AccueilSansRdvService {
    private final AccueilSansRdvDAO dao;
    private final SessionService session;
    private final AnnonceArrivee annonce;

    public AccueilSansRdvService(AccueilSansRdvDAO dao, SessionService session, AnnonceArrivee annonce) {
        this.session = session;
        this.dao = Objects.requireNonNull(dao);
        this.annonce = Objects.requireNonNull(annonce);
    }

    public long accueillir(long idPatient, long idMedecin, int duree, String motif) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (idPatient <= 0 || idMedecin <= 0) {
            throw new IllegalArgumentException("Sélectionnez un patient et un médecin.");
        }
        if (duree < 15 || duree > 120 || duree % 15 != 0) {
            throw new IllegalArgumentException("Durée invalide.");
        }
        String texte = motif == null ? "" : motif.trim();
        if (texte.length() > 255) throw new IllegalArgumentException("Le motif dépasse 255 caractères.");
        long idRdv = dao.accueillir(idPatient, idMedecin, duree, texte);
        annonce.sansRendezVous(idRdv);
        return idRdv;
    }
}
