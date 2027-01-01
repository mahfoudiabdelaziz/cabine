package ma.emsi.cabinet.dto.response.cabinet;

/**
 * En-tête imprimé sur les factures, ordonnances et certificats : la fiche du cabinet créée par l'administrateur,
 * ou les clés cabinet.* de application.properties tant qu'elle n'existe pas.
 */
public record EnteteCabinetDto(String nom, String adresse, String telephone, String ville, String email, String ice) {

    public EnteteCabinetDto(String nom, String adresse, String telephone, String ville) {
        this(nom, adresse, telephone, ville, "", "");
    }

    /** « 12, avenue Mohammed V, Rabat » ; la ville seule si l'adresse est vide. */
    public String adresseComplete() {
        return adresse.isBlank() ? ville : adresse + ", " + ville;
    }
}
