package ma.emsi.cabinet.model.entity.stock;

import java.time.LocalDateTime;

/**
 * Trace d'un mouvement de stock (table stock_mouvements). Une sortie qui prend dans deux lots
 * donne deux mouvements, un par lot.
 * @param nomUtilisateur et numeroLot remplis à la lecture (jointures)
 */
public record Mouvement(Long id, long idProduit, Long idLot, TypeMouvement type, int quantite, LocalDateTime date,
                        String motif, long idUtilisateur, String nomUtilisateur, String numeroLot) {
}
