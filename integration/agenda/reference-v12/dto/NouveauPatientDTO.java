package ma.emsi.cabinet.dto;

import java.time.LocalDate;
import java.time.Period;

public record NouveauPatientDTO(

        String nom,
        String prenom,
        LocalDate dateNaissance,
        String sexe,
        String telephone,
        String adresse

) {

    // Calcul automatique de l'âge
    public int age() {

        if (dateNaissance == null) {
            return -1;
        }

        return Period.between(
                dateNaissance,
                LocalDate.now()
        ).getYears();
    }

    // Nom complet du patient
    public String nomComplet() {
        return prenom + " " + nom;
    }
}