package ma.emsi.cabinet.model.entity.patient;

import java.time.LocalDateTime;
import java.util.UUID;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;

/**
 * Dossier médical initial du patient. Il identifie son propriétaire, le
 * médecin qui l'a créé et ses dates de création et de mise à jour.
 * Les antécédents sont directement portés par le patient.
 */
public class DossierMedical {

    private Long idDossier;
    private String numeroDossier;
    private Patient patientProprietaire;
    private Utilisateur medecinCreateur;
    private LocalDateTime dateCreation;
    private LocalDateTime dateDerniereMiseAJour;

    public DossierMedical() {
        this(null, null);
    }

    public DossierMedical(Patient patientProprietaire, Utilisateur medecinCreateur) {
        this.numeroDossier = genererNumeroDossier();
        this.patientProprietaire = patientProprietaire;
        this.medecinCreateur = medecinCreateur;
        this.dateCreation = LocalDateTime.now();
        this.dateDerniereMiseAJour = this.dateCreation;
    }

    /** Met à jour la date de dernière modification du dossier. */
    public void actualiserDateModification() {
        dateDerniereMiseAJour = LocalDateTime.now();
    }

    private String genererNumeroDossier() {
        return "DM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public Long getIdDossier() {
        return idDossier;
    }

    public void setIdDossier(Long idDossier) {
        this.idDossier = idDossier;
    }

    public String getNumeroDossier() {
        return numeroDossier;
    }

    public void setNumeroDossier(String numeroDossier) {
        this.numeroDossier = numeroDossier;
    }

    public Patient getPatientProprietaire() {
        return patientProprietaire;
    }

    public void setPatientProprietaire(Patient patientProprietaire) {
        this.patientProprietaire = patientProprietaire;
    }

    public Utilisateur getMedecinCreateur() {
        return medecinCreateur;
    }

    public void setMedecinCreateur(Utilisateur medecinCreateur) {
        this.medecinCreateur = medecinCreateur;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDateTime getDateDerniereMiseAJour() {
        return dateDerniereMiseAJour;
    }

    public void setDateDerniereMiseAJour(LocalDateTime dateDerniereMiseAJour) {
        this.dateDerniereMiseAJour = dateDerniereMiseAJour;
    }
}
