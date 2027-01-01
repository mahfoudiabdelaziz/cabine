package ma.emsi.cabinet.repository.mysql.cabinet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.cabinet.Cabinet;
import ma.emsi.cabinet.repository.api.cabinet.CabinetRepository;

/** JDBC de la table cabinet (Abdelaziz). Les jours sont rangés en clair : « MONDAY,TUESDAY… ». */
public class MySqlCabinetRepository implements CabinetRepository {

    private static final int CLE_EN_DOUBLE = 1062;

    private final DbConnection db;

    public MySqlCabinetRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<Cabinet> trouver() {
        String sql = "SELECT id_cabinet, nom, adresse, ville, telephone, email, ice, heure_ouverture, heure_fermeture, "
                + "jours_ouverts, duree_rdv FROM cabinet ORDER BY id_cabinet LIMIT 1";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du cabinet impossible", e);
        }
    }

    @Override
    public Cabinet enregistrer(Cabinet cabinet) {
        boolean creation = cabinet.id() == null;
        String sql = creation
                ? "INSERT INTO cabinet (nom, adresse, ville, telephone, email, ice, heure_ouverture, heure_fermeture, "
                        + "jours_ouverts, duree_rdv) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                : "UPDATE cabinet SET nom = ?, adresse = ?, ville = ?, telephone = ?, email = ?, ice = ?, "
                        + "heure_ouverture = ?, heure_fermeture = ?, jours_ouverts = ?, duree_rdv = ? WHERE id_cabinet = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cabinet.nom());
            ps.setString(2, cabinet.adresse());
            ps.setString(3, cabinet.ville());
            ps.setString(4, cabinet.telephone());
            ps.setString(5, cabinet.email());
            ps.setString(6, cabinet.ice());
            ps.setString(7, cabinet.ouverture().toString());
            ps.setString(8, cabinet.fermeture().toString());
            ps.setString(9, ecrireJours(cabinet.joursOuverts()));
            ps.setInt(10, cabinet.dureeRdv());
            if (!creation) {
                ps.setLong(11, cabinet.id());
                ps.executeUpdate();
                return cabinet;
            }
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                return cabinet.avecId(cles.getLong(1));
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == CLE_EN_DOUBLE) {             // deux administrateurs au même instant
                throw new DuplicateEntryException("Le cabinet vient d'être créé depuis un autre poste. Rouvrez l'écran.", e);
            }
            throw new RepositoryException("Enregistrement du cabinet impossible", e);
        }
    }

    private static Cabinet lire(ResultSet rs) throws SQLException {
        return new Cabinet(rs.getLong("id_cabinet"), rs.getString("nom"), rs.getString("adresse"),
                rs.getString("ville"), rs.getString("telephone"), rs.getString("email"), rs.getString("ice"),
                LocalTime.parse(rs.getString("heure_ouverture")), LocalTime.parse(rs.getString("heure_fermeture")),
                lireJours(rs.getString("jours_ouverts")), rs.getInt("duree_rdv"));
    }

    static String ecrireJours(Set<DayOfWeek> jours) {
        return jours.stream().sorted().map(DayOfWeek::name).collect(Collectors.joining(","));
    }

    static Set<DayOfWeek> lireJours(String texte) {
        EnumSet<DayOfWeek> jours = EnumSet.noneOf(DayOfWeek.class);
        for (String jour : texte.split(",")) {
            if (!jour.isBlank()) {
                jours.add(DayOfWeek.valueOf(jour.trim()));
            }
        }
        return jours;
    }
}
