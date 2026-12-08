package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.model.entity.Role;

import ma.emsi.cabinet.service.api.IRendezVousService;

import ma.emsi.cabinet.repository.api.IRendezVousRepository;
import ma.emsi.cabinet.model.entity.RendezVous;
import ma.emsi.cabinet.config.DbConnection;
import java.util.List;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.service.impl.RendezVousMapper;

public class RendezVousServiceImpl
        implements IRendezVousService {

    private final IRendezVousRepository dao;
    private final DbConnection db;
    private final SessionService session;
    public RendezVousServiceImpl(IRendezVousRepository dao, DbConnection db, SessionService session) { this.dao = dao; this.db = db; this.session = session; }

    // Vérifier les dates
    private void verifierDates(LocalDateTime debut,
                               LocalDateTime fin) {

        if (debut == null || fin == null) {
            throw new IllegalArgumentException(
                    "Les dates sont obligatoires");
        }

        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException(
                    "La fin doit être après le début");
        }
    }

    // Vérifier la disponibilité
    @Override
    public boolean estDisponible(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin) throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idMedecin <= 0) {
            throw new IllegalArgumentException(
                    "Médecin invalide");
        }

        verifierDates(debut, fin);

        return !dao.existeChevauchement(
                idMedecin, debut, fin, 0);
    }

    // Planifier un rendez-vous
    @Override
    public void planifier(RendezVous rdv)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (rdv == null) {
            throw new IllegalArgumentException(
                    "Rendez-vous obligatoire");
        }

        if (rdv.getIdPatient() <= 0 ||
                rdv.getIdMedecin() <= 0) {

            throw new IllegalArgumentException(
                    "Patient ou médecin invalide");
        }

        verifierDates(rdv.getDebut(), rdv.getFin());

        if (rdv.getDebut().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Impossible de réserver dans le passé");
        }

        try (Connection connexion =
                     db.getConnection()) {

            connexion.setAutoCommit(false);

            try {

                if (!dao.verrouillerMedecin(
                        connexion, rdv.getIdMedecin())) {

                    throw new IllegalArgumentException(
                            "Médecin inexistant ou inactif");
                }

                if (dao.existeChevauchement(
                        connexion,
                        rdv.getIdMedecin(),
                        rdv.getDebut(),
                        rdv.getFin(),
                        0)) {

                    throw new IllegalArgumentException(
                            "Ce créneau est déjà occupé");
                }

                dao.ajouter(connexion, rdv);

                connexion.commit();

            } catch (SQLException | RuntimeException e) {

                connexion.rollback();
                throw e;
            }
        }
    }

    @Override
    public boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin) throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        verifierDates(debut, fin);

        if (debut.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Date passée interdite");
        }

        try (Connection connexion =
                     db.getConnection()) {

            connexion.setAutoCommit(false);

            try {
                long idMedecin = dao.trouverIdMedecin(
                        connexion, idRdv);

                if (!dao.verrouillerMedecin(
                        connexion, idMedecin)) {

                    throw new IllegalArgumentException(
                            "Médecin inexistant ou inactif");
                }

                if (dao.existeChevauchement(
                        connexion, idMedecin,
                        debut, fin, idRdv)) {

                    throw new IllegalArgumentException(
                            "Ce créneau est déjà occupé");
                }

                boolean resultat = dao.deplacer(
                        connexion, idRdv,
                        idMedecin, debut, fin);

                connexion.commit();

                return resultat;

            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    // ENREGISTRER L'ARRIVEE
    @Override
    public boolean enregistrerArrivee(long idRdv)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.enregistrerArrivee(idRdv);
    }

    // AFFICHER LA FILE D'ATTENTE
    @Override
    public List<RendezVous> afficherFileAttente()
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.afficherFileAttente();
    }

    // COMMENCER UNE CONSULTATION
    @Override
    public boolean commencerConsultation(long idRdv)
            throws SQLException {
        long medecinConnecte = session.exigerRole(Role.MEDECIN).id();

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.commencerConsultation(idRdv, medecinConnecte);
    }

    // CONFIRMER UN RDV
    @Override
    public boolean confirmer(long idRdv)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.confirmer(idRdv);
    }

    // ANNULER UN RDV
    @Override
    public boolean annuler(long idRdv)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.annuler(idRdv);
    }

    // PLANIFIER A PARTIR DU DTO
    @Override
    public void planifierDTO(RendezVousDTO dto)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (dto == null) {
            throw new IllegalArgumentException(
                    "Rendez-vous obligatoire");
        }

        planifier(RendezVousMapper.versModel(dto));
    }

    // LISTER LES RENDEZ-VOUS
    @Override
    public List<RendezVousDTO> listerRendezVous()
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.afficherTous()
                .stream()
                .map(RendezVousMapper::versDTO)
                .toList();
    }

    // LISTER LA FILE D'ATTENTE
    @Override
    public List<RendezVousDTO> listerFileAttente()
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.afficherFileAttente()
                .stream()
                .map(RendezVousMapper::versDTO)
                .toList();
    }
    // MARQUER UN PATIENT ABSENT
    @Override
    public boolean marquerAbsent(long idRdv)
            throws SQLException {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.marquerAbsent(idRdv);
    }

    // TERMINER UNE CONSULTATION
    @Override
    public boolean terminerConsultation(long idRdv)
            throws SQLException {
        long medecinConnecte = session.exigerRole(Role.MEDECIN).id();

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.terminerConsultation(idRdv, medecinConnecte);
    }

}
