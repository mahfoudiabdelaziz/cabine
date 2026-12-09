package ma.emsi.cabinet.dto.response.patient;

import ma.emsi.cabinet.model.enums.PrioriteAntecedent;
import ma.emsi.cabinet.model.enums.TypeAntecedent;

/** Antécédent présentable dans une liste ou un formulaire de sélection. */
public record AntecedentDto(
        Long id,
        String code,
        TypeAntecedent type,
        String libelle,
        String description,
        PrioriteAntecedent priorite,
        boolean actif
) { }
