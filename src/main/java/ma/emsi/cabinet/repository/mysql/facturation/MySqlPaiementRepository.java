package ma.emsi.cabinet.repository.mysql.facturation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.facturation.Paiement;
import ma.emsi.cabinet.repository.api.facturation.PaiementRepository;

/** Implémentation JDBC des paiements (table {@code paiements}). */
public class MySqlPaiementRepository implements PaiementRepository {

    private final DbConnection db;

    public MySqlPaiementRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Paiement p) {
        String sql = "INSERT INTO paiements (id_facture, date_paiement, montant, mode_paiement) VALUES (?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getIdFacture());
            ps.setDate(2, Date.valueOf(p.getDatePaiement()));
            ps.setBigDecimal(3, p.getMontant());
            ps.setString(4, p.getMode().name());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    p.setId(cles.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du paiement impossible", e);
        }
    }

    @Override
    public List<Paiement> findByFacture(long idFacture) {
        String sql = "SELECT id_paiement, id_facture, date_paiement, montant, mode_paiement FROM paiements "
                + "WHERE id_facture = ? ORDER BY date_paiement, id_paiement";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idFacture);
            List<Paiement> liste = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Paiement p = new Paiement(rs.getLong("id_facture"), rs.getDate("date_paiement").toLocalDate(),
                            rs.getBigDecimal("montant"), ModePaiement.valueOf(rs.getString("mode_paiement")));
                    p.setId(rs.getLong("id_paiement"));
                    liste.add(p);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des paiements impossible", e);
        }
    }

    @Override
    public BigDecimal totalPaye(long idFacture) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COALESCE(SUM(montant), 0) FROM paiements WHERE id_facture = ?")) {
            ps.setLong(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Calcul du montant payé impossible", e);
        }
    }
}
