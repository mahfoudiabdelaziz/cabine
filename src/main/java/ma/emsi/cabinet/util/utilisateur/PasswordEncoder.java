package ma.emsi.cabinet.util.utilisateur;

/** Hachage des mots de passe. Interface : les tests utilisent une fausse implémentation rapide. */
public interface PasswordEncoder {

    /** Retourne le hachage du mot de passe en clair. */
    String hacher(String motDePasse);

    /** Vrai si le mot de passe en clair correspond au hachage stocké. */
    boolean verifier(String motDePasse, String hachage);
}
