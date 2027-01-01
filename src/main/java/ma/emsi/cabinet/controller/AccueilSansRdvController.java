package ma.emsi.cabinet.controller;

import ma.emsi.cabinet.service.impl.AccueilSansRdvService;
import java.util.Objects;

public class AccueilSansRdvController {
    private final AccueilSansRdvService service;

    public AccueilSansRdvController(AccueilSansRdvService service) {
        this.service = Objects.requireNonNull(service);
    }

    public long accueillir(long idPatient, long idMedecin, int duree, String motif) {
        return service.accueillir(idPatient, idMedecin, duree, motif);
    }
}
