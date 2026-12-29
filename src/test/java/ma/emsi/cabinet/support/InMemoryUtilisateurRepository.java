package ma.emsi.cabinet.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.utilisateur.UtilisateurRepository;

/** Faux repository en mémoire : permet de tester les services sans MySQL. */
public class InMemoryUtilisateurRepository implements UtilisateurRepository {

    private final List<Utilisateur> donnees = new ArrayList<>();
    private long sequence = 0;

    @Override
    public void save(Utilisateur u) {
        u.setId(++sequence);
        donnees.add(copie(u));
    }

    @Override
    public Optional<Utilisateur> findById(long id) {
        return donnees.stream().filter(u -> u.getId() == id).findFirst().map(InMemoryUtilisateurRepository::copie);
    }

    @Override
    public List<Utilisateur> findAll() {
        return donnees.stream().map(InMemoryUtilisateurRepository::copie).toList();
    }

    @Override
    public void update(Utilisateur u) {
        donnees.replaceAll(x -> x.getId() == u.getId() ? copie(u) : x);
    }

    @Override
    public void deleteById(long id) {
        donnees.removeIf(u -> u.getId() == id);
    }

    @Override
    public Optional<Utilisateur> findByLogin(String login) {
        return donnees.stream().filter(u -> u.getLogin().equals(login)).findFirst().map(InMemoryUtilisateurRepository::copie);
    }

    @Override
    public boolean existsByLogin(String login) {
        return findByLogin(login).isPresent();
    }

    /** Le hachage stocké, pour vérifier qu'aucun mot de passe en clair n'est enregistré. */
    public String hachageDe(String login) {
        return findByLogin(login).map(Utilisateur::getMotDePasse).orElse(null);
    }

    private static Utilisateur copie(Utilisateur u) {
        Utilisateur c = new Utilisateur(u.getLogin(), u.getMotDePasse(), u.getNomComplet(), u.getRole());
        c.setId(u.getId());
        c.setActif(u.isActif());
        return c;
    }
}
