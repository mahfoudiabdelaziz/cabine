package ma.emsi.cabinet.dto.response.rappel;

import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;

/**
 * Résultat d'un rappel.
 * @param lienWhatsApp lien wa.me à ouvrir (canal WhatsApp), null pour un SMS
 * @param detail       référence du fournisseur, ou raison de l'échec
 */
public record RappelDto(long idRappel, long idRdv, String patient, Canal canal, StatutRappel statut, String message,
                        String telephone, String lienWhatsApp, LocalDateTime envoyeLe, String detail) {
}
