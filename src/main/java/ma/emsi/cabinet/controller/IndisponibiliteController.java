package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import ma.emsi.cabinet.service.impl.IndisponibiliteService;
import java.sql.SQLException;
import java.util.List;

public class IndisponibiliteController {
    private final IndisponibiliteService service;
    public IndisponibiliteController(IndisponibiliteService service) { this.service = service; }
    public List<IndisponibiliteDTO> lister() throws SQLException { return service.lister(); }
    public void ajouter(IndisponibiliteDTO i) throws SQLException { service.ajouter(i); }
    public boolean supprimer(IndisponibiliteDTO i) throws SQLException { return service.supprimer(i); }
}
