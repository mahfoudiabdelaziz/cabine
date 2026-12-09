package ma.emsi.cabinet.dto.request.patient;

import java.time.LocalDate;
import java.util.List;
import ma.emsi.cabinet.model.enums.GroupeSanguin;
import ma.emsi.cabinet.model.enums.Sexe;

/** Données modifiables de la fiche d'un patient existant. */
public record PatientUpdateRequest(
        Long idPatient,
        String nom,
        String prenom,
        Integer age,
        LocalDate dateNaissance,
        Sexe sexe,
        String cin,
        String telephone,
        String email,
        String adresse,
        String profession,
        GroupeSanguin groupeSanguin,
        String mutuelle,
        String numeroAssurance,
        String contactUrgenceNom,
        String contactUrgenceTelephone,
        List<Long> antecedentIds
) { }
