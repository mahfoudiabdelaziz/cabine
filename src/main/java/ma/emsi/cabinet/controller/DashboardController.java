package ma.emsi.cabinet.controller;

import java.time.LocalDate;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.DashboardDto;
import ma.emsi.cabinet.service.api.DashboardService;

/** Contrôleur du tableau de bord (module d'Aya). */
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    public DashboardDto charger(LocalDate debut, LocalDate fin) {
        return service.charger(new PeriodeRequest(debut, fin));
    }
}
