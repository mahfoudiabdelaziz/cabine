package ma.emsi.cabinet.model.entity.dentaire;

import java.time.LocalDate;

/** Ce que le schéma dentaire lit d'un patient (module Patient). */
public record PatientDentaire(long id, String nom, String prenom, String cin, LocalDate dateNaissance) {

    /** « NOM Prénom ». */
    public String nomComplet() {
        String n = nom == null ? "" : nom.toUpperCase();
        return prenom == null || prenom.isBlank() ? n : n + " " + prenom;
    }
}
