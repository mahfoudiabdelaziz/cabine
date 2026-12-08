package ma.emsi.cabinet.service.api;

import ma.emsi.cabinet.model.entity.RendezVous;
import ma.emsi.cabinet.dto.response.RendezVousDTO;

import java.time.LocalDateTime;
import java.sql.SQLException;
import java.util.List;

public interface IRendezVousService {

    boolean estDisponible(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin
    ) throws SQLException;

    void planifier(RendezVous rdv)
            throws SQLException;

    boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin
    ) throws SQLException;

    boolean enregistrerArrivee(long idRdv)
            throws SQLException;

    List<RendezVous> afficherFileAttente()
            throws SQLException;

    boolean commencerConsultation(long idRdv)
            throws SQLException;

    boolean confirmer(long idRdv)
            throws SQLException;

    boolean annuler(long idRdv)
            throws SQLException;

    void planifierDTO(RendezVousDTO dto)
            throws SQLException;

    List<RendezVousDTO> listerRendezVous()
            throws SQLException;

    List<RendezVousDTO> listerFileAttente()
            throws SQLException;

    // PATIENT ABSENT
    boolean marquerAbsent(long idRdv)
            throws SQLException;

    // TERMINER UNE CONSULTATION
    boolean terminerConsultation(long idRdv)
            throws SQLException;
}
