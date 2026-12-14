package ma.emsi.cabinet.model.entity.facturation;

import java.math.BigDecimal;

/** État de règlement d'une facture, recalculé à chaque paiement. */
public enum StatutFacture {
    NON_PAYEE("Non payée"),
    PARTIELLE("Partiellement payée"),
    PAYEE("Payée");

    private final String libelle;

    StatutFacture(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Statut correspondant à ce qui a déjà été payé sur un total. */
    public static StatutFacture pour(BigDecimal total, BigDecimal paye) {
        if (paye.signum() <= 0) {
            return NON_PAYEE;
        }
        return paye.compareTo(total) >= 0 ? PAYEE : PARTIELLE;
    }
}
