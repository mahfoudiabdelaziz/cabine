package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import ma.emsi.cabinet.service.impl.IndisponibiliteService;
import java.util.List;

public class IndisponibiliteController {
    private final IndisponibiliteService service;
    public IndisponibiliteController(IndisponibiliteService service) { this.service = service; }
    public List<IndisponibiliteDTO> lister() { return service.lister(); }
    public void ajouter(IndisponibiliteDTO i) { service.ajouter(i); }
    public boolean supprimer(IndisponibiliteDTO i) { return service.supprimer(i); }
}
