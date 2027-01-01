package ma.emsi.cabinet.controller.cabinet;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Optional;
import java.util.Set;

import ma.emsi.cabinet.dto.request.cabinet.CabinetRequest;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;

/** Contrôleur de l'écran « Cabinet » (Abdelaziz). */
public class CabinetController {

    private final CabinetService service;

    public CabinetController(CabinetService service) {
        this.service = service;
    }

    public Optional<CabinetDto> cabinet() {
        return service.trouver();
    }

    public CabinetDto enregistrer(String nom, String adresse, String ville, String telephone, String email, String ice,
                                  LocalTime ouverture, LocalTime fermeture, Set<DayOfWeek> joursOuverts, int dureeRdv) {
        return service.enregistrer(new CabinetRequest(nom, adresse, ville, telephone, email, ice, ouverture, fermeture,
                joursOuverts, dureeRdv));
    }

    public EnteteCabinetDto entete() {
        return service.entete();
    }
}
