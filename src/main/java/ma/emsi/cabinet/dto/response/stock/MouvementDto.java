package ma.emsi.cabinet.dto.response.stock;

import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.stock.TypeMouvement;

/** Ligne de l'historique d'un produit. */
public record MouvementDto(LocalDateTime date, TypeMouvement type, int quantite, String numeroLot, String motif,
                           String utilisateur) {
}
