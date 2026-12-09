package ma.emsi.cabinet.model.entity.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Facture d'une consultation clôturée (une seule facture par consultation).
 * Le montant total est la somme des lignes ; le montant payé est la somme des paiements enregistrés.
 */
public class Facture {

    private long id;
    private String numero;                         // ex. FAC-20261208-7B1E, unique
    private long idConsultation;
    private long idPatient;
    private String nomPatient;                     // lu par jointure (patients), pour l'affichage
    private LocalDate dateFacture;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private BigDecimal montantPaye = BigDecimal.ZERO;
    private StatutFacture statut = StatutFacture.NON_PAYEE;
    private final List<LigneFacture> lignes = new ArrayList<>();

    public Facture() {
    }

    public Facture(String numero, ConsultationFacturable consultation, LocalDate dateFacture) {
        this.numero = numero;
        this.idConsultation = consultation.idConsultation();
        this.idPatient = consultation.idPatient();
        this.nomPatient = consultation.nomPatient();
        this.dateFacture = dateFacture;
        consultation.actes().forEach(a -> lignes.add(new LigneFacture(a.libelle(), a.quantite(), a.prixUnitaire())));
        this.montantTotal = consultation.montant();
    }

    public BigDecimal getResteDu() {
        return montantTotal.subtract(montantPaye).max(BigDecimal.ZERO);
    }

    public List<LigneFacture> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public void ajouterLigne(LigneFacture ligne) {
        lignes.add(ligne);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public long getIdConsultation() {
        return idConsultation;
    }

    public void setIdConsultation(long idConsultation) {
        this.idConsultation = idConsultation;
    }

    public long getIdPatient() {
        return idPatient;
    }

    public void setIdPatient(long idPatient) {
        this.idPatient = idPatient;
    }

    public String getNomPatient() {
        return nomPatient;
    }

    public void setNomPatient(String nomPatient) {
        this.nomPatient = nomPatient;
    }

    public LocalDate getDateFacture() {
        return dateFacture;
    }

    public void setDateFacture(LocalDate dateFacture) {
        this.dateFacture = dateFacture;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public BigDecimal getMontantPaye() {
        return montantPaye;
    }

    public void setMontantPaye(BigDecimal montantPaye) {
        this.montantPaye = montantPaye;
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public void setStatut(StatutFacture statut) {
        this.statut = statut;
    }
}
