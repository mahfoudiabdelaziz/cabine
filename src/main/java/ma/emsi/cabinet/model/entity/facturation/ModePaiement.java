package ma.emsi.cabinet.model.entity.facturation;

/** Modes de paiement acceptés par le cabinet. */
public enum ModePaiement {
    ESPECES("Espèces"),
    CARTE("Carte bancaire"),
    CHEQUE("Chèque"),
    VIREMENT("Virement");

    private final String libelle;

    ModePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
