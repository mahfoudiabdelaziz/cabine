package ma.emsi.cabinet.support;

import ma.emsi.cabinet.util.utilisateur.PasswordEncoder;

/** Faux hachage, rapide et prévisible, pour les tests (le vrai BCrypt est testé à part). */
public class FakePasswordEncoder implements PasswordEncoder {

    public FakePasswordEncoder() {
    }

    @Override
    public String hacher(String motDePasse) {
        return "hash:" + motDePasse;
    }

    @Override
    public boolean verifier(String motDePasse, String hachage) {
        return hachage != null && hachage.equals("hash:" + motDePasse);
    }
}
