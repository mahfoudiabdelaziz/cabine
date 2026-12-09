package ma.emsi.cabinet.dto.request.consultation;

import java.math.BigDecimal;

/** Création (id null) ou modification d'un acte du catalogue (BF-22). */
public record ActeRequest(Long id, String libelle, String categorie, BigDecimal prixBase,
                          boolean localise, boolean actif) {
}
