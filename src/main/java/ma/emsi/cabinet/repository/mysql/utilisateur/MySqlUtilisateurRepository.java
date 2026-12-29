package ma.emsi.cabinet.repository.mysql.utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.utilisateur.UtilisateurRepository;

/**
 * Implémentation JDBC de UtilisateurRepository.
 * Modèle à suivre : PreparedStatement (jamais de concaténation de valeurs), try-with-resources, méthode map().
 */
public class MySqlUtilisateurRepository implements UtilisateurRepository {

    private static final String COLONNES = "id, login, mot_de_passe, nom_complet, role, actif";

    private final DbConnection db;

    public MySqlUtilisateurRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Utilisateur u) {
        String sql = "INSERT INTO utilisateur (login, mot_de_passe, nom_complet, role, actif) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getLogin());
            ps.setString(2, u.getMotDePasse());
            ps.setString(3, u.getNomComplet());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    u.setId(cles.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Création de l'utilisateur impossible", e);
        }
    }

    @Override
    public Optional<Utilisateur> findById(long id) {
        return chercherUn("SELECT " + COLONNES + " FROM utilisateur WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<Utilisateur> findByLogin(String login) {
        return chercherUn("SELECT " + COLONNES + " FROM utilisateur WHERE login = ?", ps -> ps.setString(1, login));
    }

    @Override
    public boolean existsByLogin(String login) {
        return findByLogin(login).isPresent();
    }

    @Override
    public List<Utilisateur> findAll() {
        String sql = "SELECT " + COLONNES + " FROM utilisateur ORDER BY nom_complet";
        List<Utilisateur> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(map(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des utilisateurs impossible", e);
        }
    }

    @Override
    public void update(Utilisateur u) {
        String sql = "UPDATE utilisateur SET login = ?, mot_de_passe = ?, nom_complet = ?, role = ?, actif = ? WHERE id = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getLogin());
            ps.setString(2, u.getMotDePasse());
            ps.setString(3, u.getNomComplet());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.setLong(6, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Modification de l'utilisateur impossible", e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM utilisateur WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Suppression de l'utilisateur impossible", e);
        }
    }

    /** Remplit les « ? » d'une requête. */
    @FunctionalInterface
    private interface Parametres {
        void remplir(PreparedStatement ps) throws SQLException;
    }

    private Optional<Utilisateur> chercherUn(String sql, Parametres parametres) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            parametres.remplir(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture de l'utilisateur impossible", e);
        }
    }

    /** Transforme une ligne du ResultSet en objet Utilisateur. */
    private Utilisateur map(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getLong("id"));
        u.setLogin(rs.getString("login"));
        u.setMotDePasse(rs.getString("mot_de_passe"));
        u.setNomComplet(rs.getString("nom_complet"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setActif(rs.getBoolean("actif"));
        return u;
    }
}
