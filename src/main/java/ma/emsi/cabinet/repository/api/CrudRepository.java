package ma.emsi.cabinet.repository.api;

import java.util.List;
import java.util.Optional;

/**
 * Contrat commun des repositories (accès aux données) du projet.
 * Chaque module crée son interface, par exemple {@code PatientRepository extends CrudRepository<Patient>},
 * et son implémentation JDBC dans repository.mysql, déclarée dans application.properties.
 *
 * @param <T> entité du package model.entity
 */
public interface CrudRepository<T> {

    /** Insère l'entité et renseigne son identifiant généré. */
    void save(T entite);

    Optional<T> findById(long id);

    List<T> findAll();

    void update(T entite);

    void deleteById(long id);
}
