package ma.emsi.cabinet.model.entity.ordonnance;

/** Médicament du catalogue du cabinet (dénomination commune, forme, dosage). */
public class Medicament {

    private long id;
    private String nom;
    private String forme;          // comprimé, gélule, sirop, bain de bouche, gel...
    private String dosage;         // ex. « 1 g », « 0,12 % »
    private boolean actif = true;  // un médicament retiré n'est plus proposé

    public Medicament() {
    }

    public Medicament(long id, String nom, String forme, String dosage, boolean actif) {
        this.id = id;
        this.nom = nom;
        this.forme = forme;
        this.dosage = dosage;
        this.actif = actif;
    }

    /** Libellé affiché et imprimé : « Amoxicilline 1 g (comprimé) ». */
    public String getLibelle() {
        return nom + (dosage == null || dosage.isBlank() ? "" : " " + dosage) + " (" + forme + ")";
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getForme() {
        return forme;
    }

    public void setForme(String forme) {
        this.forme = forme;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}
