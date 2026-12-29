package ma.emsi.cabinet.model.entity.ordonnance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ordonnance émise par un médecin à la fin d'une consultation.
 * Elle est rattachée à la consultation, donc au patient et au médecin de cette consultation.
 */
public class Ordonnance {

    private long id;
    private String numero;             // ex. ORD-20261207-4F2A, unique
    private long idConsultation;
    private long idPatient;
    private String nomPatient;         // lu par jointure (patients), pour l'affichage
    private long idMedecin;
    private String nomMedecin;         // lu par jointure (utilisateur), pour l'affichage
    private LocalDate dateEmission;
    private String remarques;
    private final List<OrdonnanceMedicament> lignes = new ArrayList<>();

    public Ordonnance() {
    }

    public Ordonnance(String numero, ConsultationReference consultation, String nomMedecin,
                      LocalDate dateEmission, String remarques, List<OrdonnanceMedicament> lignes) {
        this.numero = numero;
        this.idConsultation = consultation.idConsultation();
        this.idPatient = consultation.idPatient();
        this.nomPatient = consultation.nomPatient();
        this.idMedecin = consultation.idMedecin();
        this.nomMedecin = nomMedecin;
        this.dateEmission = dateEmission;
        this.remarques = remarques;
        this.lignes.addAll(lignes);
    }

    public List<OrdonnanceMedicament> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public void ajouterLigne(OrdonnanceMedicament ligne) {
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

    public long getIdMedecin() {
        return idMedecin;
    }

    public void setIdMedecin(long idMedecin) {
        this.idMedecin = idMedecin;
    }

    public String getNomMedecin() {
        return nomMedecin;
    }

    public void setNomMedecin(String nomMedecin) {
        this.nomMedecin = nomMedecin;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }

    public String getRemarques() {
        return remarques;
    }

    public void setRemarques(String remarques) {
        this.remarques = remarques;
    }
}
