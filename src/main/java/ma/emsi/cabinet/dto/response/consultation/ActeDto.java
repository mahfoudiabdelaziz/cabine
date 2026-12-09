package ma.emsi.cabinet.dto.response.consultation;

import java.math.BigDecimal;

public record ActeDto(Long id, String libelle, String categorie, BigDecimal prixBase,
                      boolean localise, boolean actif) {

    /** Texte affiché dans la liste déroulante des actes. */
    @Override
    public String toString() {
        return libelle + " (" + prixBase + " MAD)";
    }
}
