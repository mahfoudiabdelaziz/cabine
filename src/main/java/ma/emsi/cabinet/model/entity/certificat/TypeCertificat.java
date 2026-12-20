package ma.emsi.cabinet.model.entity.certificat;

/** Types de certificats délivrés au cabinet. Les deux types « à durée » exigent une date de début et un nombre de jours. */
public enum TypeCertificat {

    PRESENCE("Certificat de présence", false),
    REPOS("Certificat de repos médical", true),
    DISPENSE_SPORT("Dispense d'activité physique", true),
    SOINS("Attestation de soins dentaires", false);

    private final String libelle;
    private final boolean aDuree;

    TypeCertificat(String libelle, boolean aDuree) {
        this.libelle = libelle;
        this.aDuree = aDuree;
    }

    public String libelle() {
        return libelle;
    }

    /** Vrai si le certificat couvre une période (repos, dispense) : date de début et nombre de jours obligatoires. */
    public boolean aDuree() {
        return aDuree;
    }
}
