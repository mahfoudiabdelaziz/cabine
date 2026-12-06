package ma.emsi.cabinet.repository.api;

import java.util.Optional;

import ma.emsi.cabinet.model.entity.Utilisateur;

public interface UtilisateurRepository extends CrudRepository<Utilisateur> {

    Optional<Utilisateur> findByLogin(String login);

    boolean existsByLogin(String login);
}
