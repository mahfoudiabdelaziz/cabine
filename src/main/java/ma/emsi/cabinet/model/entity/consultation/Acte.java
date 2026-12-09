package ma.emsi.cabinet.model.entity.consultation;

import java.math.BigDecimal;

/** Acte du catalogue avec son tarif de référence (BF-22). Jamais supprimé : désactivé. */
public class Acte {

    private Long id;
    private String libelle;
    private String categorie;
    private BigDecimal prixBase;
    private boolean localise;      // true : l'acte concerne une dent précise (dent obligatoire)
    private boolean actif = true;

    public Acte() {
    }

    public Acte(Long id, String libelle, String categorie, BigDecimal prixBase, boolean localise, boolean actif) {
        this.id = id;
        this.libelle = libelle;
        this.categorie = categorie;
        this.prixBase = prixBase;
        this.localise = localise;
        this.actif = actif;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public BigDecimal getPrixBase() { return prixBase; }
    public void setPrixBase(BigDecimal prixBase) { this.prixBase = prixBase; }
    public boolean isLocalise() { return localise; }
    public void setLocalise(boolean localise) { this.localise = localise; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}
