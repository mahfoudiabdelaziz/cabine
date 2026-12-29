package ma.emsi.cabinet.dto.response.ordonnance;

/** Ligne d'ordonnance telle qu'affichée et imprimée. */
public record LigneOrdonnanceDto(String medicament, String posologie, int dureeJours, int quantite) {
}
