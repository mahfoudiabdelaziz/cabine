package ma.emsi.cabinet.model.entity;

import java.time.LocalDateTime;

public class RendezVous {

    // Attributs
    private long idRdv;
    private long idPatient;
    private long idMedecin;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String motif;
    private String statut;
    private LocalDateTime heureArrivee;

    // Constructeur vide
    public RendezVous() {
    }

    // Constructeur pour ajouter un rendez-vous
    public RendezVous(long idPatient, long idMedecin,
                      LocalDateTime debut, LocalDateTime fin,
                      String motif) {

        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
        this.debut = debut;
        this.fin = fin;
        this.motif = motif;
        this.statut = "PLANIFIE";
    }

    // Getters et setters

    public long getIdRdv() {
        return idRdv;
    }

    public void setIdRdv(long idRdv) {
        this.idRdv = idRdv;
    }

    public long getIdPatient() {
        return idPatient;
    }

    public void setIdPatient(long idPatient) {
        this.idPatient = idPatient;
    }

    public long getIdMedecin() {
        return idMedecin;
    }

    public void setIdMedecin(long idMedecin) {
        this.idMedecin = idMedecin;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public void setDebut(LocalDateTime debut) {
        this.debut = debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public void setFin(LocalDateTime fin) {
        this.fin = fin;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getHeureArrivee() {
        return heureArrivee;
    }

    public void setHeureArrivee(LocalDateTime heureArrivee) {
        this.heureArrivee = heureArrivee;
    }
}
