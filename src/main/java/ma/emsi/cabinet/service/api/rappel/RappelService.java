package ma.emsi.cabinet.service.api.rappel;

import java.time.LocalDate;
import java.util.List;

import ma.emsi.cabinet.dto.request.rappel.EnvoiRappelRequest;
import ma.emsi.cabinet.dto.response.rappel.ApercuMessageDto;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;

/** Rappels de rendez-vous par WhatsApp ou SMS (Abdelaziz). Secrétaire et médecin. */
public interface RappelService {

    /** Rendez-vous planifiés ou confirmés du jour donné (demain si null), avec leur dernier rappel. */
    List<RendezVousRappelDto> aRappeler(LocalDate jour);

    /** Texte du message pour ce rendez-vous, avec sa longueur, sans rien envoyer. */
    ApercuMessageDto apercu(long idRdv, String modele);

    /** Envoie le SMS ou prépare le message WhatsApp, et garde la trace du rappel. */
    RappelDto envoyer(EnvoiRappelRequest requete);

    /** Modèle de message proposé par défaut (application.properties, sinon le modèle intégré). */
    String modeleParDefaut();

    /** Fournisseur SMS en service, pour l'afficher à l'écran (simulation ou réel). */
    String fournisseurSms();
}
