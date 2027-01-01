package ma.emsi.cabinet.controller.caisse;

import java.time.LocalDate;

import ma.emsi.cabinet.dto.response.caisse.JournalCaisseDto;
import ma.emsi.cabinet.service.api.caisse.CaisseService;

/** Contrôleur de l'écran « Caisse » (Abdelaziz). */
public class CaisseController {

    private final CaisseService service;

    public CaisseController(CaisseService service) {
        this.service = service;
    }

    public JournalCaisseDto journal(LocalDate jour) {
        return service.journal(jour);
    }
}
