package ma.emsi.cabinet.model.entity.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Paiement (acompte ou solde) enregistré sur une facture. */
public class Paiement {

    private long id;
    private long idFacture;
    private LocalDate datePaiement;
    private BigDecimal montant;
    private ModePaiement mode;

    public Paiement() {
    }

    public Paiement(long idFacture, LocalDate datePaiement, BigDecimal montant, ModePaiement mode) {
        this.idFacture = idFacture;
        this.datePaiement = datePaiement;
        this.montant = montant;
        this.mode = mode;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getIdFacture() {
        return idFacture;
    }

    public void setIdFacture(long idFacture) {
        this.idFacture = idFacture;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public ModePaiement getMode() {
        return mode;
    }

    public void setMode(ModePaiement mode) {
        this.mode = mode;
    }
}
