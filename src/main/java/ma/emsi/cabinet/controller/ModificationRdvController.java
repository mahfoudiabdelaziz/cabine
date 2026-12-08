package ma.emsi.cabinet.controller;
import ma.emsi.cabinet.service.impl.ModificationRdvService;
import java.sql.SQLException;
import java.time.LocalDateTime;
public class ModificationRdvController {
    private final ModificationRdvService service;
    public ModificationRdvController(ModificationRdvService service) { this.service = service; }
    public boolean modifier(long id, long ancienMedecin, long medecin, LocalDateTime debut, LocalDateTime fin, String motif) throws SQLException {
        return service.modifier(id, ancienMedecin, medecin, debut, fin, motif);
    }
}
