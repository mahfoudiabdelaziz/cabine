package ma.emsi.cabinet.repository.mysql.caisse;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.caisse.Encaissement;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.repository.api.caisse.CaisseRepository;

/** JDBC de la caisse : tables paiements, factures, patients et charge (Abdelaziz). */
public class MySqlCaisseRepository implements CaisseRepository {

    private final DbConnection db;

    public MySqlCaisseRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<Encaissement> encaissements(LocalDate jour) {
        String sql = "SELECT pa.id_paiement, pa.date_creation, f.numero, TRIM(CONCAT_WS(' ', p.prenom, p.nom)) AS patient, "
                + "pa.mode_paiement, pa.montant FROM paiements pa JOIN factures f ON f.id_facture = pa.id_facture "
                + "JOIN patients p ON p.id_patient = f.id_patient WHERE pa.date_paiement = ? "
                + "ORDER BY pa.date_creation, pa.id_paiement";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, jour);
            List<Encaissement> liste = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Encaissement(rs.getLong("id_paiement"),
                            rs.getObject("date_creation", LocalDateTime.class).toLocalTime(), rs.getString("numero"),
                            rs.getString("patient"), ModePaiement.valueOf(rs.getString("mode_paiement")),
                            rs.getBigDecimal("montant")));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture de la caisse impossible", e);
        }
    }

    @Override
    public BigDecimal totalEncaisse(LocalDate debut, LocalDate fin) {
        return somme("SELECT COALESCE(SUM(montant), 0) FROM paiements WHERE date_paiement BETWEEN ? AND ?", debut, fin);
    }

    @Override
    public BigDecimal totalCharges(LocalDate jour) {
        return somme("SELECT COALESCE(SUM(montant), 0) FROM charge WHERE date_charge >= ? AND date_charge < ?",
                jour, jour.plusDays(1));
    }

    private BigDecimal somme(String sql, LocalDate debut, LocalDate fin) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, debut);
            ps.setObject(2, fin);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Calcul de la caisse impossible", e);
        }
    }
}
