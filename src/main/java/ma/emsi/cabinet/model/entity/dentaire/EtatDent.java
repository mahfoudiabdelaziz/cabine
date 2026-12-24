package ma.emsi.cabinet.model.entity.dentaire;

/** État global d'une dent. Une dent sans enregistrement est présente. */
public enum EtatDent {
    PRESENTE("Présente"),
    ABSENTE("Absente"),
    IMPLANT("Implant"),
    COURONNE("Couronne"),
    A_EXTRAIRE("À extraire");

    private final String libelle;

    EtatDent(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    /** Une dent absente n'a plus de faces : on ne peut pas y noter de carie ni d'obturation. */
    public boolean aDesFaces() {
        return this != ABSENTE;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
