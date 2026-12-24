package ma.emsi.cabinet.dto.request.rappel;

import ma.emsi.cabinet.model.entity.rappel.Canal;

/**
 * Demande de rappel d'un rendez-vous.
 * @param modele texte avec variables ({patient}, {date}…) ; null ou vide : modèle par défaut
 * @param forcer vrai pour renvoyer un rappel à un patient déjà rappelé
 */
public record EnvoiRappelRequest(long idRdv, Canal canal, String modele, boolean forcer) {
}
