package ma.emsi.cabinet.repository.api.utilisateur;

import java.util.Optional;

import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.CrudRepository;

public interface UtilisateurRepository extends CrudRepository<Utilisateur> {

    Optional<Utilisateur> findByLogin(String login);

    boolean existsByLogin(String login);
}
