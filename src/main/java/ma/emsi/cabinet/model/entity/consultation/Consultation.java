package ma.emsi.cabinet.model.entity.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.model.enums.StatutConsultation;

/** Rencontre clinique entre un médecin et le dossier médical d'un patient (BF-20). */
public class Consultation {

    private Long id;
    private Long dossierId;                 // dossiers_medicaux.id_dossier (module Patients)
    private Long medecinId;                 // utilisateur.id, rôle MEDECIN (socle)
    private Long rdvId;                     // rendez_vous.id_rdv, facultatif (RG-06)
    private LocalDateTime dateConsultation;
    private String observation;
    private StatutConsultation statut = StatutConsultation.BROUILLON;
    private LocalDateTime dateValidation;
    private List<Intervention> interventions = new ArrayList<>();

    public Consultation() {
    }

    public boolean isModifiable() {
        return statut == StatutConsultation.BROUILLON;
    }

    /** Total calculé à partir des interventions, jamais saisi (RG-08). */
    public BigDecimal getTotal() {
        return interventions.stream().map(Intervention::getSousTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }
    public Long getMedecinId() { return medecinId; }
    public void setMedecinId(Long medecinId) { this.medecinId = medecinId; }
    public Long getRdvId() { return rdvId; }
    public void setRdvId(Long rdvId) { this.rdvId = rdvId; }
    public LocalDateTime getDateConsultation() { return dateConsultation; }
    public void setDateConsultation(LocalDateTime d) { this.dateConsultation = d; }
    public String getObservation() { return observation; }
    public void setObservation(String observation) { this.observation = observation; }
    public StatutConsultation getStatut() { return statut; }
    public void setStatut(StatutConsultation statut) { this.statut = statut; }
    public LocalDateTime getDateValidation() { return dateValidation; }
    public void setDateValidation(LocalDateTime d) { this.dateValidation = d; }
    public List<Intervention> getInterventions() { return interventions; }

    public void setInterventions(List<Intervention> interventions) {
        this.interventions = interventions == null ? new ArrayList<>() : interventions;
    }
}
