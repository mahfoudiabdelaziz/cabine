package ma.emsi.cabinet.model.entity.patient;

import java.time.LocalDate;
import java.util.*;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.model.enums.GroupeSanguin;
import ma.emsi.cabinet.model.enums.Sexe;

/**
 * Patient du cabinet et propriétaire de son dossier médical.
 */
public class Patient implements Comparable<Patient> {

    private Long idPatient;
    private String nom;
    private String prenom;
    private Integer age;
    private LocalDate dateNaissance;
    private Sexe sexe;
    private String cin;
    private String telephone;
    private String email;
    private String adresse;
    private String profession;
    private GroupeSanguin groupeSanguin = GroupeSanguin.INCONNU;
    private String mutuelle;
    private String numeroAssurance;
    private String contactUrgenceNom;
    private String contactUrgenceTelephone;

    /** Antécédents sélectionnés pour ce patient dans le référentiel. */
    private final List<Antecedent> antecedents = new ArrayList<>();

    private DossierMedical dossierMedical;

    public Patient() {
        initialiserDossierMedical(null);
    }

    /**
     * Constructeur historique conservé pour les repositories et exemples actuels.
     */
    public Patient(Long idPatient, String nom, Integer age) {
        this.idPatient = idPatient;
        this.nom = nom;
        this.age = age;
        initialiserDossierMedical(null);
    }

    /**
     * Crée un patient avec ses informations principales et initialise
     * automatiquement son dossier médical avec le médecin responsable.
     */
    public Patient(
            String nom,
            String prenom,
            LocalDate dateNaissance,
            Sexe sexe,
            String telephone,
            String email,
            Utilisateur medecinCreateur
    ) {
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
        this.telephone = telephone;
        this.email = email;
        initialiserDossierMedical(medecinCreateur);
    }

    /**
     * Garantit l'existence du dossier médical et complète son médecin créateur
     * lorsque celui-ci n'était pas encore connu.
     */
    public final void initialiserDossierMedical(Utilisateur medecinCreateur) {
        if (dossierMedical == null) {
            dossierMedical = new DossierMedical(this, medecinCreateur);
        } else {
            dossierMedical.setPatientProprietaire(this);
            if (dossierMedical.getMedecinCreateur() == null) {
                dossierMedical.setMedecinCreateur(medecinCreateur);
            }
        }
    }

    public String getNomComplet() {
        return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
    }

    /** Retourne une vue non modifiable des antécédents du patient. */
    public List<Antecedent> getAntecedents() {
        return Collections.unmodifiableList(antecedents);
    }

    /**
     * Remplace les antécédents du patient par ceux cochés dans l'interface.
     */
    public void chargerAntecedents(Collection<Antecedent> antecedentsSelectionnes) {
        antecedents.clear();
        if (antecedentsSelectionnes != null) {
            antecedentsSelectionnes.forEach(this::ajouterAntecedent);
        }
    }

    /** Associe au patient un antécédent coché dans l'interface. */
    public void ajouterAntecedent(Antecedent antecedent) {
        if (antecedent == null) {
            throw new IllegalArgumentException("L'antécédent ne peut pas être null");
        }
        if (!contientAntecedent(antecedent)) {
            antecedents.add(antecedent);
        }
    }

    /** Retire du patient un antécédent décoché dans l'interface. */
    public boolean supprimerAntecedent(Antecedent antecedent) {
        if (antecedent == null) return false;
        return antecedents.removeIf(existant -> memeAntecedent(existant, antecedent));
    }

    private boolean contientAntecedent(Antecedent antecedent) {
        return antecedents.stream().anyMatch(existant -> memeAntecedent(existant, antecedent));
    }

    private boolean memeAntecedent(Antecedent premier, Antecedent second) {
        if (premier.getIdAntecedent() != null && second.getIdAntecedent() != null) {
            return premier.getIdAntecedent().equals(second.getIdAntecedent());
        }
        return premier.getCode() != null
                && second.getCode() != null
                && premier.getCode().equalsIgnoreCase(second.getCode());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patient patient)) return false;
        return idPatient != null && Objects.equals(idPatient, patient.idPatient);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPatient);
    }


    @Override
    public int compareTo(Patient autre) {
        if (autre == null) return 1;
        return getNomComplet().compareToIgnoreCase(autre.getNomComplet());
    }

    // ---------------------------------------------------------------- accesseurs (générés par Lombok @Data dans DentalPro)

    public Long getIdPatient() {
        return idPatient;
    }

    public void setIdPatient(Long idPatient) {
        this.idPatient = idPatient;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public Sexe getSexe() {
        return sexe;
    }

    public void setSexe(Sexe sexe) {
        this.sexe = sexe;
    }

    public String getCin() {
        return cin;
    }

    public void setCin(String cin) {
        this.cin = cin;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getProfession() {
        return profession;
    }

    public void setProfession(String profession) {
        this.profession = profession;
    }

    public GroupeSanguin getGroupeSanguin() {
        return groupeSanguin;
    }

    public void setGroupeSanguin(GroupeSanguin groupeSanguin) {
        this.groupeSanguin = groupeSanguin;
    }

    public String getMutuelle() {
        return mutuelle;
    }

    public void setMutuelle(String mutuelle) {
        this.mutuelle = mutuelle;
    }

    public String getNumeroAssurance() {
        return numeroAssurance;
    }

    public void setNumeroAssurance(String numeroAssurance) {
        this.numeroAssurance = numeroAssurance;
    }

    public String getContactUrgenceNom() {
        return contactUrgenceNom;
    }

    public void setContactUrgenceNom(String contactUrgenceNom) {
        this.contactUrgenceNom = contactUrgenceNom;
    }

    public String getContactUrgenceTelephone() {
        return contactUrgenceTelephone;
    }

    public void setContactUrgenceTelephone(String contactUrgenceTelephone) {
        this.contactUrgenceTelephone = contactUrgenceTelephone;
    }

    public DossierMedical getDossierMedical() {
        return dossierMedical;
    }

    public void setDossierMedical(DossierMedical dossierMedical) {
        this.dossierMedical = dossierMedical;
    }

    @Override
    public String toString() {
        return "Patient(idPatient=" + idPatient + ", nom=" + nom + ", prenom=" + prenom + ", age=" + age
                + ", dateNaissance=" + dateNaissance + ", sexe=" + sexe + ", cin=" + cin
                + ", telephone=" + telephone + ", email=" + email + ", groupeSanguin=" + groupeSanguin
                + ", antecedents=" + antecedents + ")";
    }
}
