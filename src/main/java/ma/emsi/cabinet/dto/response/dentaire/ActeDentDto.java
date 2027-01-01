package ma.emsi.cabinet.dto.response.dentaire;

import java.time.LocalDateTime;

/** Ligne de l'historique d'une dent : acte réalisé pendant une consultation. */
public record ActeDentDto(LocalDateTime date, String libelle, int quantite, String medecin, String statut) {
}
