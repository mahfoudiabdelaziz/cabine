package ma.emsi.cabinet.repository.mysql.stock;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.model.entity.stock.Lot;
import ma.emsi.cabinet.model.entity.stock.Mouvement;
import ma.emsi.cabinet.model.entity.stock.Produit;
import ma.emsi.cabinet.model.entity.stock.TypeMouvement;
import ma.emsi.cabinet.repository.api.stock.StockRepository;

/** JDBC des tables stock_produits, stock_lots et stock_mouvements (Abdelaziz). */
public class MySqlStockRepository implements StockRepository {

    private static final String PRODUIT =
            "SELECT id_produit, nom, categorie, unite, seuil_alerte, fournisseur, actif FROM stock_produits ";
    private static final String LOT =
            "SELECT id_lot, id_produit, numero_lot, date_peremption, quantite, date_entree FROM stock_lots ";
    /** Péremption la plus proche d'abord ; les lots sans date (produits qui ne périment pas) à la fin. */
    private static final String ORDRE_LOTS = "ORDER BY date_peremption IS NULL, date_peremption, id_lot";

    private final DbConnection db;

    public MySqlStockRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<Produit> produitsActifs() {
        List<Produit> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(PRODUIT + "WHERE actif = TRUE ORDER BY nom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(produit(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des produits impossible", e);
        }
    }

    @Override
    public Optional<Produit> findProduit(long idProduit) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(PRODUIT + "WHERE id_produit = ?")) {
            ps.setLong(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(produit(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du produit impossible", e);
        }
    }

    @Override
    public boolean nomExiste(String nom, Long saufIdProduit) {
        String sql = "SELECT COUNT(*) FROM stock_produits WHERE LOWER(nom) = LOWER(?)"
                + (saufIdProduit == null ? "" : " AND id_produit <> ?");
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nom);
            if (saufIdProduit != null) {
                ps.setLong(2, saufIdProduit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Vérification du nom du produit impossible", e);
        }
    }

    @Override
    public long saveProduit(Produit p) {
        String sql = "INSERT INTO stock_produits (nom, categorie, unite, seuil_alerte, fournisseur, actif) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            remplir(ps, p);
            ps.executeUpdate();
            return cle(ps);
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du produit impossible", e);
        }
    }

    @Override
    public void majProduit(Produit p) {
        String sql = "UPDATE stock_produits SET nom = ?, categorie = ?, unite = ?, seuil_alerte = ?, fournisseur = ?, "
                + "actif = ? WHERE id_produit = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            remplir(ps, p);
            ps.setLong(7, p.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Modification du produit impossible", e);
        }
    }

    @Override
    public List<Lot> lotsEnStock() {
        return lots(LOT + "WHERE quantite > 0 " + ORDRE_LOTS, null);
    }

    @Override
    public List<Lot> lots(long idProduit) {
        return lots(LOT + "WHERE id_produit = ? AND quantite > 0 " + ORDRE_LOTS, idProduit);
    }

    @Override
    public Optional<Lot> lotIdentique(long idProduit, String numero, LocalDate peremption) {
        String sql = LOT + "WHERE id_produit = ? AND numero_lot <=> ? AND date_peremption <=> ? ORDER BY id_lot LIMIT 1";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idProduit);
            ps.setString(2, numero);
            ps.setDate(3, peremption == null ? null : Date.valueOf(peremption));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lot(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Recherche du lot impossible", e);
        }
    }

    @Override
    public long saveLot(Lot l) {
        String sql = "INSERT INTO stock_lots (id_produit, numero_lot, date_peremption, quantite, date_entree) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, l.idProduit());
            ps.setString(2, l.numero());
            if (l.peremption() == null) {
                ps.setNull(3, Types.DATE);
            } else {
                ps.setDate(3, Date.valueOf(l.peremption()));
            }
            ps.setInt(4, l.quantite());
            ps.setDate(5, Date.valueOf(l.dateEntree()));
            ps.executeUpdate();
            return cle(ps);
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du lot impossible", e);
        }
    }

    @Override
    public void majQuantite(long idLot, int quantite) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE stock_lots SET quantite = ? WHERE id_lot = ?")) {
            ps.setInt(1, quantite);
            ps.setLong(2, idLot);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Mise à jour du lot impossible", e);
        }
    }

    @Override
    public long saveMouvement(Mouvement m) {
        String sql = "INSERT INTO stock_mouvements (id_produit, id_lot, type, quantite, date_mouvement, motif, "
                + "id_utilisateur) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, m.idProduit());
            if (m.idLot() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, m.idLot());
            }
            ps.setString(3, m.type().name());
            ps.setInt(4, m.quantite());
            ps.setTimestamp(5, Timestamp.valueOf(m.date()));
            ps.setString(6, m.motif());
            ps.setLong(7, m.idUtilisateur());
            ps.executeUpdate();
            return cle(ps);
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du mouvement impossible", e);
        }
    }

    @Override
    public List<Mouvement> mouvements(long idProduit, int limite) {
        String sql = """
                SELECT m.id_mouvement, m.id_produit, m.id_lot, m.type, m.quantite, m.date_mouvement, m.motif,
                       m.id_utilisateur, u.nom_complet, l.numero_lot
                FROM stock_mouvements m
                JOIN utilisateur u ON u.id = m.id_utilisateur
                LEFT JOIN stock_lots l ON l.id_lot = m.id_lot
                WHERE m.id_produit = ? ORDER BY m.date_mouvement DESC, m.id_mouvement DESC LIMIT ?
                """;
        List<Mouvement> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idProduit);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long idLot = rs.getLong(3);
                    liste.add(new Mouvement(rs.getLong(1), rs.getLong(2), rs.wasNull() ? null : idLot,
                            TypeMouvement.valueOf(rs.getString(4)), rs.getInt(5), rs.getTimestamp(6).toLocalDateTime(),
                            rs.getString(7), rs.getLong(8), rs.getString(9), rs.getString(10)));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des mouvements impossible", e);
        }
    }

    private List<Lot> lots(String sql, Long idProduit) {
        List<Lot> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (idProduit != null) {
                ps.setLong(1, idProduit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lot(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des lots impossible", e);
        }
    }

    private static void remplir(PreparedStatement ps, Produit p) throws SQLException {
        ps.setString(1, p.nom());
        ps.setString(2, p.categorie().name());
        ps.setString(3, p.unite());
        ps.setInt(4, p.seuilAlerte());
        ps.setString(5, p.fournisseur());
        ps.setBoolean(6, p.actif());
    }

    private static long cle(PreparedStatement ps) throws SQLException {
        try (ResultSet cles = ps.getGeneratedKeys()) {
            if (!cles.next()) {
                throw new SQLException("Identifiant généré non retourné");
            }
            return cles.getLong(1);
        }
    }

    private static Produit produit(ResultSet rs) throws SQLException {
        return new Produit(rs.getLong(1), rs.getString(2), CategorieProduit.valueOf(rs.getString(3)), rs.getString(4),
                rs.getInt(5), rs.getString(6), rs.getBoolean(7));
    }

    private static Lot lot(ResultSet rs) throws SQLException {
        Date peremption = rs.getDate(4);
        return new Lot(rs.getLong(1), rs.getLong(2), rs.getString(3), peremption == null ? null : peremption.toLocalDate(),
                rs.getInt(5), rs.getDate(6).toLocalDate());
    }
}
