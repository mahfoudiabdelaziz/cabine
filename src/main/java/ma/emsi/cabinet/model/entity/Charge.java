package ma.emsi.cabinet.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Entité : une dépense du cabinet (table charge). Module d'Aya. */
public class Charge {

    private long id;
    private long auteurId;          // utilisateur (médecin) qui a saisi la dépense
    private String titre;
    private String description;
    private BigDecimal montant;
    private LocalDateTime dateCharge;

    public Charge() {
    }

    public Charge(long auteurId, String titre, String description, BigDecimal montant, LocalDateTime dateCharge) {
        this.auteurId = auteurId;
        this.titre = titre;
        this.description = description;
        this.montant = montant;
        this.dateCharge = dateCharge;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getAuteurId() {
        return auteurId;
    }

    public void setAuteurId(long auteurId) {
        this.auteurId = auteurId;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public LocalDateTime getDateCharge() {
        return dateCharge;
    }

    public void setDateCharge(LocalDateTime dateCharge) {
        this.dateCharge = dateCharge;
    }
}
