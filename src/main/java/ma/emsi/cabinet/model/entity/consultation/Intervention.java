package ma.emsi.cabinet.model.entity.consultation;

import java.math.BigDecimal;

/**
 * Acte réalisé pendant une consultation.
 * Le libellé et le prix sont copiés au moment de l'enregistrement :
 * une modification du catalogue ne change pas l'historique (RG-07, CA-22).
 */
public class Intervention {

    private Long id;
    private Long consultationId;
    private Long acteId;
    private String libelleActe;
    private String dent;               // numéro FDI, null pour un acte global
    private int quantite;
    private BigDecimal prixUnitaire;

    public Intervention() {
    }

    public Intervention(Long id, Long consultationId, Long acteId, String libelleActe,
                        String dent, int quantite, BigDecimal prixUnitaire) {
        this.id = id;
        this.consultationId = consultationId;
        this.acteId = acteId;
        this.libelleActe = libelleActe;
        this.dent = dent;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    /** Sous-total = quantité x prix unitaire (jamais saisi, RG-08). */
    public BigDecimal getSousTotal() {
        if (prixUnitaire == null) {
            return BigDecimal.ZERO;
        }
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getConsultationId() { return consultationId; }
    public void setConsultationId(Long consultationId) { this.consultationId = consultationId; }
    public Long getActeId() { return acteId; }
    public void setActeId(Long acteId) { this.acteId = acteId; }
    public String getLibelleActe() { return libelleActe; }
    public void setLibelleActe(String libelleActe) { this.libelleActe = libelleActe; }
    public String getDent() { return dent; }
    public void setDent(String dent) { this.dent = dent; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
}
