package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.service.api.IRendezVousService;

import java.time.LocalDateTime;
import java.util.List;

public class RendezVousController {

    private final IRendezVousService service;
    public RendezVousController(IRendezVousService service) { this.service = service; }

    public void ajouter(RendezVousDTO dto) {
        service.planifierDTO(dto);
    }

    public List<RendezVousDTO> afficherTous() {
        return service.listerRendezVous();
    }

    public boolean confirmer(long idRdv) {
        return service.confirmer(idRdv);
    }

    public boolean annuler(long idRdv) {
        return service.annuler(idRdv);
    }

    public boolean deplacer(long idRdv,
                            LocalDateTime debut,
                            LocalDateTime fin) {
        return service.deplacer(idRdv, debut, fin);
    }

    public boolean enregistrerArrivee(long idRdv) {
        return service.enregistrerArrivee(idRdv);
    }

    public List<RendezVousDTO> afficherFileAttente() {
        return service.listerFileAttente();
    }

    public boolean commencerConsultation(long idRdv) {
        return service.commencerConsultation(idRdv);
    }

    public boolean marquerAbsent(long idRdv) {
        return service.marquerAbsent(idRdv);
    }

    public boolean terminerConsultation(long idRdv) {
        return service.terminerConsultation(idRdv);
    }
}
