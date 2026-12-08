package ma.emsi.cabinet.repository.api;

import ma.emsi.cabinet.model.entity.RendezVous;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface IRendezVousRepository {

    void ajouter(RendezVous rdv) throws SQLException;

    List<RendezVous> afficherTous() throws SQLException;

    boolean confirmer(long idRdv) throws SQLException;

    boolean annuler(long idRdv) throws SQLException;

    boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin
    ) throws SQLException;

    boolean existeChevauchement(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            long idExclu
    ) throws SQLException;

    // TRANSACTIONS

    boolean verrouillerMedecin(
            Connection connexion,
            long idMedecin
    ) throws SQLException;

    boolean existeChevauchement(
            Connection connexion,
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            long idExclu
    ) throws SQLException;

    void ajouter(
            Connection connexion,
            RendezVous rdv
    ) throws SQLException;

    long trouverIdMedecin(
            Connection connexion,
            long idRdv
    ) throws SQLException;

    boolean deplacer(
            Connection connexion,
            long idRdv,
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin
    ) throws SQLException;

    // FILE D'ATTENTE

    boolean enregistrerArrivee(long idRdv)
            throws SQLException;

    List<RendezVous> afficherFileAttente()
            throws SQLException;

    boolean commencerConsultation(long idRdv, long medecinConnecte)
            throws SQLException;

    // PATIENT ABSENT

    boolean marquerAbsent(long idRdv)
            throws SQLException;

    // TERMINER UNE CONSULTATION

    boolean terminerConsultation(long idRdv, long medecinConnecte)
            throws SQLException;
}
