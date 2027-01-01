package ma.emsi.cabinet.model.entity.dentaire;

/** Constat du médecin sur une face. Une face sans enregistrement est saine. */
public enum EtatFace {
    SAINE("Saine"),
    CARIE("Carie"),
    OBTURATION("Obturation"),
    FRACTURE("Fracture"),
    A_SURVEILLER("À surveiller");

    private final String libelle;

    EtatFace(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
