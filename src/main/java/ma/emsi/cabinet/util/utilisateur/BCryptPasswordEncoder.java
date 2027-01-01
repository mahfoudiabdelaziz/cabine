package ma.emsi.cabinet.util.utilisateur;

import org.mindrot.jbcrypt.BCrypt;

/** Implémentation BCrypt (sel aléatoire, coût 10). Le résultat fait toujours 60 caractères. */
public class BCryptPasswordEncoder implements PasswordEncoder {

    private static final int COUT = 10;

    public BCryptPasswordEncoder() {
    }

    @Override
    public String hacher(String motDePasse) {
        return BCrypt.hashpw(motDePasse, BCrypt.gensalt(COUT));
    }

    @Override
    public boolean verifier(String motDePasse, String hachage) {
        if (motDePasse == null || hachage == null || !hachage.startsWith("$2")) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, hachage);
        } catch (IllegalArgumentException e) {   // hachage mal formé en base
            return false;
        }
    }
}
