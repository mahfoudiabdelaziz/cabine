package ma.emsi.cabinet.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ma.emsi.cabinet.dto.request.ChargeCreateRequest;
import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.ChargeDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.service.api.ChargeService;

/** Contrôleur de l'écran « Charges » (module d'Aya). */
public class ChargeController {

    private final ChargeService service;

    public ChargeController(ChargeService service) {
        this.service = service;
    }

    /** montantSaisi accepte la virgule ou le point comme séparateur décimal. */
    public ChargeDto ajouter(String titre, String description, String montantSaisi, LocalDate date) {
        return service.ajouter(new ChargeCreateRequest(titre, description, lireMontant(montantSaisi), date));
    }

    public List<ChargeDto> lister(LocalDate debut, LocalDate fin) {
        return service.lister(new PeriodeRequest(debut, fin));
    }

    static BigDecimal lireMontant(String saisie) {
        if (saisie == null || saisie.isBlank()) {
            throw new ValidationException("Le montant est obligatoire.");
        }
        try {
            return new BigDecimal(saisie.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Montant invalide : « " + saisie.strip() + " ».");
        }
    }
}
