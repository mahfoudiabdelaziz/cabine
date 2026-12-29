package ma.emsi.cabinet.model.entity.utilisateur;

import java.util.Objects;

/**
 * Entité : une ligne de la table utilisateur.
 * Utilisée uniquement par les services et les repositories, jamais par les écrans (voir UtilisateurDetailsDto).
 */
public class Utilisateur {

    private long id;
    private String login;
    private String motDePasse;   // hachage BCrypt, jamais le mot de passe en clair
    private String nomComplet;
    private Role role;
    private boolean actif = true;

    public Utilisateur() {
    }

    public Utilisateur(String login, String motDePasse, String nomComplet, Role role) {
        this.login = login;
        this.motDePasse = motDePasse;
        this.nomComplet = nomComplet;
        this.role = role;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public String getNomComplet() {
        return nomComplet;
    }

    public void setNomComplet(String nomComplet) {
        this.nomComplet = nomComplet;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Utilisateur other)) {
            return false;
        }
        return id == other.id && Objects.equals(login, other.login);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, login);
    }

    /** Le mot de passe n'apparaît jamais dans toString(). */
    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", login='" + login + "', role=" + role + ", actif=" + actif + "}";
    }
}
