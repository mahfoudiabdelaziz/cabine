package ma.emsi.cabinet.model.entity.certificat;

import java.time.LocalDate;

/** Ce que le module Certificats lit d'un patient (table patients du module Patient). */
public record PatientReference(long id, String nom, String prenom, String cin, LocalDate dateNaissance, String sexe) {

    /** « NOM Prénom », comme sur les documents officiels. */
    public String nomComplet() {
        String p = prenom == null || prenom.isBlank() ? "" : " " + prenom.strip();
        return (nom == null ? "" : nom.strip().toUpperCase()) + p;
    }
}
