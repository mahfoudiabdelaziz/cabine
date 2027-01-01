package ma.emsi.cabinet.dto.response.stock;

import java.time.LocalDate;

/** Lot en stock ; joursRestants est null pour un produit qui ne périme pas, négatif pour un lot périmé. */
public record LotDto(long id, String numero, LocalDate peremption, int quantite, LocalDate dateEntree,
                     Long joursRestants) {

    public boolean perime() {
        return joursRestants != null && joursRestants < 0;
    }
}
