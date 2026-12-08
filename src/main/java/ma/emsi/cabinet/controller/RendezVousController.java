package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.service.api.IRendezVousService;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class RendezVousController {

    private final IRendezVousService service;
    public RendezVousController(IRendezVousService service) { this.service = service; }

    public void ajouter(RendezVousDTO dto)
            throws SQLException {
        service.planifierDTO(dto);
    }

    public List<RendezVousDTO> afficherTous()
            throws SQLException {
        return service.listerRendezVous();
    }

    public boolean confirmer(long idRdv)
            throws SQLException {
        return service.confirmer(idRdv);
    }

    public boolean annuler(long idRdv)
            throws SQLException {
        return service.annuler(idRdv);
    }

    public boolean deplacer(long idRdv,
                            LocalDateTime debut,
                            LocalDateTime fin)
            throws SQLException {
        return service.deplacer(idRdv, debut, fin);
    }

    public boolean enregistrerArrivee(long idRdv)
            throws SQLException {
        return service.enregistrerArrivee(idRdv);
    }

    public List<RendezVousDTO> afficherFileAttente()
            throws SQLException {
        return service.listerFileAttente();
    }

    public boolean commencerConsultation(long idRdv)
            throws SQLException {
        return service.commencerConsultation(idRdv);
    }

    public boolean marquerAbsent(long idRdv)
            throws SQLException {
        return service.marquerAbsent(idRdv);
    }

    public boolean terminerConsultation(long idRdv)
            throws SQLException {
        return service.terminerConsultation(idRdv);
    }
}
