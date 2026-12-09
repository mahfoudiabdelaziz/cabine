package ma.emsi.cabinet.repository.mysql;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.Charge;
import ma.emsi.cabinet.repository.api.ChargeRepository;

/** Implémentation JDBC de ChargeRepository (module d'Aya, reprise de ChargeDAOImpl). */
public class MySqlChargeRepository implements ChargeRepository {

    private final DbConnection db;

    public MySqlChargeRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Charge charge) {
        String sql = "INSERT INTO charge (auteur_id, titre, description, montant, date_charge) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, charge.getAuteurId());
            ps.setString(2, charge.getTitre());
            ps.setString(3, charge.getDescription());
            ps.setBigDecimal(4, charge.getMontant());
            ps.setTimestamp(5, Timestamp.valueOf(charge.getDateCharge()));
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    charge.setId(cles.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement de la charge impossible", e);
        }
    }

    @Override
    public List<Charge> findByPeriode(LocalDateTime debutInclus, LocalDateTime finExclue) {
        String sql = "SELECT id, auteur_id, titre, description, montant, date_charge FROM charge "
                + "WHERE date_charge >= ? AND date_charge < ? ORDER BY date_charge DESC, id DESC";
        List<Charge> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutInclus));
            ps.setTimestamp(2, Timestamp.valueOf(finExclue));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Charge ch = new Charge(rs.getLong("auteur_id"), rs.getString("titre"), rs.getString("description"),
                            rs.getBigDecimal("montant"), rs.getTimestamp("date_charge").toLocalDateTime());
                    ch.setId(rs.getLong("id"));
                    liste.add(ch);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des charges impossible", e);
        }
    }

    @Override
    public BigDecimal total(LocalDateTime debutInclus, LocalDateTime finExclue) {
        String sql = "SELECT COALESCE(SUM(montant), 0) FROM charge WHERE date_charge >= ? AND date_charge < ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutInclus));
            ps.setTimestamp(2, Timestamp.valueOf(finExclue));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Calcul du total des charges impossible", e);
        }
    }
}
