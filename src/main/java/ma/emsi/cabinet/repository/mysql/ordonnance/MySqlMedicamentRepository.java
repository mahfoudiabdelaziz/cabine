package ma.emsi.cabinet.repository.mysql.ordonnance;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.ordonnance.Medicament;
import ma.emsi.cabinet.repository.api.ordonnance.MedicamentRepository;

/** Implémentation JDBC du catalogue des médicaments (table {@code medicaments}). */
public class MySqlMedicamentRepository implements MedicamentRepository {

    private static final String COLONNES = "id_medicament, nom, forme, dosage, actif";

    private final DbConnection db;

    public MySqlMedicamentRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<Medicament> findActifs() {
        String sql = "SELECT " + COLONNES + " FROM medicaments WHERE actif = TRUE ORDER BY nom, dosage";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Medicament> liste = new ArrayList<>();
            while (rs.next()) {
                liste.add(map(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des médicaments impossible", e);
        }
    }

    @Override
    public Optional<Medicament> findById(long id) {
        String sql = "SELECT " + COLONNES + " FROM medicaments WHERE id_medicament = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du médicament impossible", e);
        }
    }

    static Medicament map(ResultSet rs) throws SQLException {
        return new Medicament(rs.getLong("id_medicament"), rs.getString("nom"), rs.getString("forme"),
                rs.getString("dosage"), rs.getBoolean("actif"));
    }
}
