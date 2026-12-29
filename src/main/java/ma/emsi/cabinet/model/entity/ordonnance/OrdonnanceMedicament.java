package ma.emsi.cabinet.model.entity.ordonnance;

/** Ligne d'une ordonnance : un médicament prescrit avec sa posologie, sa durée et la quantité à délivrer. */
public class OrdonnanceMedicament {

    private long id;
    private Medicament medicament;
    private String posologie;      // ex. « 1 comprimé 3 fois par jour après les repas »
    private int dureeJours;
    private int quantite;          // nombre de boîtes / flacons

    public OrdonnanceMedicament() {
    }

    public OrdonnanceMedicament(Medicament medicament, String posologie, int dureeJours, int quantite) {
        this.medicament = medicament;
        this.posologie = posologie;
        this.dureeJours = dureeJours;
        this.quantite = quantite;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Medicament getMedicament() {
        return medicament;
    }

    public void setMedicament(Medicament medicament) {
        this.medicament = medicament;
    }

    public String getPosologie() {
        return posologie;
    }

    public void setPosologie(String posologie) {
        this.posologie = posologie;
    }

    public int getDureeJours() {
        return dureeJours;
    }

    public void setDureeJours(int dureeJours) {
        this.dureeJours = dureeJours;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }
}
