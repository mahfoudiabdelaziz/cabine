package ma.emsi.cabinet.repository.api.cabinet;

import java.util.Optional;

import ma.emsi.cabinet.model.entity.cabinet.Cabinet;

/** Fiche du cabinet (table cabinet, une seule ligne). */
public interface CabinetRepository {

    /** Le cabinet, ou vide tant que l'administrateur ne l'a pas créé. */
    Optional<Cabinet> trouver();

    /** Crée le cabinet (id null) ou met à jour sa fiche. */
    Cabinet enregistrer(Cabinet cabinet);
}
