package ma.emsi.cabinet.model.entity.certificat;

import java.time.LocalDate;

/**
 * Certificat médical rédigé par un médecin pour un patient (table certificats).
 * Un certificat n'est jamais supprimé : une erreur se corrige en l'annulant, avec un motif.
 */
public class Certificat {

    public static final String VALIDE = "VALIDE";
    public static final String ANNULE = "ANNULE";

    private long id;
    private String numero;
    private TypeCertificat type;
    private long idPatient;
    private long idMedecin;
    private Long idConsultation;
    private LocalDate dateEmission;
    private LocalDate dateDebut;
    private Integer nombreJours;
    private String observations;
    private String statut = VALIDE;
    private String motifAnnulation;

    public Certificat() {
    }

    public Certificat(String numero, TypeCertificat type, long idPatient, long idMedecin, Long idConsultation,
                      LocalDate dateEmission, LocalDate dateDebut, Integer nombreJours, String observations) {
        this.numero = numero;
        this.type = type;
        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
        this.idConsultation = idConsultation;
        this.dateEmission = dateEmission;
        this.dateDebut = dateDebut;
        this.nombreJours = nombreJours;
        this.observations = observations;
    }

    /** Dernier jour couvert (inclus), ou null pour un certificat sans durée. */
    public LocalDate getDateFin() {
        return dateDebut == null || nombreJours == null ? null : dateDebut.plusDays(nombreJours - 1L);
    }

    public boolean estAnnule() {
        return ANNULE.equals(statut);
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

    public TypeCertificat getType() {
        return type;
    }

    public void setType(TypeCertificat type) {
        this.type = type;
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

    public Long getIdConsultation() {
        return idConsultation;
    }

    public void setIdConsultation(Long idConsultation) {
        this.idConsultation = idConsultation;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public Integer getNombreJours() {
        return nombreJours;
    }

    public void setNombreJours(Integer nombreJours) {
        this.nombreJours = nombreJours;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public String getMotifAnnulation() {
        return motifAnnulation;
    }

    public void setMotifAnnulation(String motifAnnulation) {
        this.motifAnnulation = motifAnnulation;
    }
}
