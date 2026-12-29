package ma.emsi.cabinet.dto.response.ordonnance;

/** Médicament proposé dans la liste du formulaire. */
public record MedicamentDto(long id, String nom, String forme, String dosage, String libelle) {

    @Override
    public String toString() {
        return libelle;
    }
}
