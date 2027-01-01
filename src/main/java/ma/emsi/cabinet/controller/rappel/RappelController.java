package ma.emsi.cabinet.controller.rappel;

import java.time.LocalDate;
import java.util.List;

import ma.emsi.cabinet.dto.request.rappel.EnvoiRappelRequest;
import ma.emsi.cabinet.dto.response.rappel.ApercuMessageDto;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.service.api.rappel.RappelService;

/** Contrôleur de l'écran « Rappels » (Abdelaziz). */
public class RappelController {

    private final RappelService service;

    public RappelController(RappelService service) {
        this.service = service;
    }

    public List<RendezVousRappelDto> aRappeler(LocalDate jour) {
        return service.aRappeler(jour);
    }

    public ApercuMessageDto apercu(long idRdv, String modele) {
        return service.apercu(idRdv, modele);
    }

    public RappelDto envoyer(long idRdv, Canal canal, String modele, boolean renvoyer) {
        return service.envoyer(new EnvoiRappelRequest(idRdv, canal, modele, renvoyer));
    }

    public String modeleParDefaut() {
        return service.modeleParDefaut();
    }

    public String fournisseurSms() {
        return service.fournisseurSms();
    }
}
