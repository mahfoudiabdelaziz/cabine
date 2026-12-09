package ma.emsi.cabinet.dto.response.patient;

import ma.emsi.cabinet.model.enums.Sexe;

/** Informations légères destinées aux listes et résultats de recherche. */
public record PatientSummaryDto(
        Long id,
        String nomComplet,
        Integer age,
        String telephone,
        String email,
        String numeroDossier,
        Sexe sexe,
        String ville
) { }
