package ma.emsi.cabinet.dto.request.ordonnance;

/** Médicament saisi dans le formulaire d'ordonnance. */
public record LigneOrdonnanceRequest(long idMedicament, String posologie, int dureeJours, int quantite) {
}
