package ma.emsi.cabinet.repository.mysql.facturation;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.facturation.LigneFacture;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;
import ma.emsi.cabinet.repository.api.facturation.FactureRepository;

/**
 * Implémentation JDBC des factures (tables {@code factures} et {@code facture_lignes}).
 * Appelée dans {@code TransactionManager.executer}, l'en-tête et les lignes sont écrits tout ou rien.
 */
public class MySqlFactureRepository implements FactureRepository {

    private static final String SELECT = """
            SELECT f.id_facture, f.numero, f.id_consultation, f.id_patient, f.date_facture, f.montant_total, f.statut,
                   CONCAT_WS(' ', p.prenom, p.nom) AS nom_patient,
                   COALESCE((SELECT SUM(pa.montant) FROM paiements pa WHERE pa.id_facture = f.id_facture), 0) AS montant_paye
            FROM factures f
            JOIN patients p ON p.id_patient = f.id_patient
            """;

    private final DbConnection db;

    public MySqlFactureRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Facture f) {
        String sqlFacture = "INSERT INTO factures (numero, id_consultation, id_patient, date_facture, montant_total, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String sqlLigne = "INSERT INTO facture_lignes (id_facture, libelle, quantite, prix_unitaire) VALUES (?, ?, ?, ?)";
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(sqlFacture, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, f.getNumero());
                ps.setLong(2, f.getIdConsultation());
                ps.setLong(3, f.getIdPatient());
                ps.setDate(4, Date.valueOf(f.getDateFacture()));
                ps.setBigDecimal(5, f.getMontantTotal());
                ps.setString(6, f.getStatut().name());
                ps.executeUpdate();
                try (ResultSet cles = ps.getGeneratedKeys()) {
                    if (!cles.next()) {
                        throw new RepositoryException("MySQL n'a retourné aucun identifiant de facture", null);
                    }
                    f.setId(cles.getLong(1));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sqlLigne, Statement.RETURN_GENERATED_KEYS)) {
                for (LigneFacture l : f.getLignes()) {
                    ps.setLong(1, f.getId());
                    ps.setString(2, l.getLibelle());
                    ps.setInt(3, l.getQuantite());
                    ps.setBigDecimal(4, l.getPrixUnitaire());
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        if (cles.next()) {
                            l.setId(cles.getLong(1));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement de la facture impossible", e);
        }
    }

    @Override
    public Optional<Facture> findById(long id) {
        return chercher(SELECT + " WHERE f.id_facture = ?", id).stream().findFirst();
    }

    @Override
    public List<Facture> findAll() {
        return chercher(SELECT + " ORDER BY f.date_facture DESC, f.id_facture DESC", null);
    }

    @Override
    public boolean existsByConsultation(long idConsultation) {
        return existe("SELECT 1 FROM factures WHERE id_consultation = ?", idConsultation);
    }

    @Override
    public boolean verrouiller(long id) {
        return existe("SELECT 1 FROM factures WHERE id_facture = ? FOR UPDATE", id);
    }

    @Override
    public void updateStatut(long id, StatutFacture statut) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE factures SET statut = ? WHERE id_facture = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Mise à jour du statut de la facture impossible", e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM factures WHERE id_facture = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Suppression de la facture impossible", e);
        }
    }

    private boolean existe(String sql, long parametre) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parametre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des factures impossible", e);
        }
    }

    private List<Facture> chercher(String sql, Long parametre) {
        try (Connection c = db.getConnection()) {
            List<Facture> liste = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                if (parametre != null) {
                    ps.setLong(1, parametre);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(map(rs));
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id_ligne, libelle, quantite, prix_unitaire FROM facture_lignes WHERE id_facture = ? ORDER BY id_ligne")) {
                for (Facture f : liste) {
                    ps.setLong(1, f.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            LigneFacture l = new LigneFacture(rs.getString("libelle"), rs.getInt("quantite"),
                                    rs.getBigDecimal("prix_unitaire"));
                            l.setId(rs.getLong("id_ligne"));
                            f.ajouterLigne(l);
                        }
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des factures impossible", e);
        }
    }

    private static Facture map(ResultSet rs) throws SQLException {
        Facture f = new Facture();
        f.setId(rs.getLong("id_facture"));
        f.setNumero(rs.getString("numero"));
        f.setIdConsultation(rs.getLong("id_consultation"));
        f.setIdPatient(rs.getLong("id_patient"));
        f.setNomPatient(rs.getString("nom_patient"));
        f.setDateFacture(rs.getDate("date_facture").toLocalDate());
        f.setMontantTotal(rs.getBigDecimal("montant_total"));
        f.setMontantPaye(rs.getBigDecimal("montant_paye"));
        f.setStatut(StatutFacture.valueOf(rs.getString("statut")));
        return f;
    }
}
