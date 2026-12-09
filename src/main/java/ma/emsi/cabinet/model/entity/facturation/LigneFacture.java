package ma.emsi.cabinet.model.entity.facturation;

import java.math.BigDecimal;

/**
 * Ligne de facture : un acte réalisé pendant la consultation. Le libellé et le prix sont copiés au moment
 * de la facturation, pour que la facture ne change plus si le tarif de l'acte change ensuite.
 */
public class LigneFacture {

    private long id;
    private String libelle;
    private int quantite;
    private BigDecimal prixUnitaire;

    public LigneFacture() {
    }

    public LigneFacture(String libelle, int quantite, BigDecimal prixUnitaire) {
        this.libelle = libelle;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getMontant() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }
}
