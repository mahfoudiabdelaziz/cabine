package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;

/** Ligne de facture affichée et imprimée. */
public record LigneFactureDto(String libelle, int quantite, BigDecimal prixUnitaire, BigDecimal montant) {
}
