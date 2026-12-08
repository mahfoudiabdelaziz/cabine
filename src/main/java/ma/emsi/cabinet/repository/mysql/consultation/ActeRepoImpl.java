package ma.emsi.cabinet.repository.mysql.consultation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.repository.api.consultation.ActeRepo;
import ma.emsi.cabinet.repository.jdbc.JdbcUtil;

/** Implémentation JDBC/MySQL du catalogue des actes (table acte). */
public class ActeRepoImpl implements ActeRepo {

    private static final String COLONNES = "id, libelle, categorie, prix_base, localise, actif";
    private final Connection connection;

    /** Reçoit la connexion partagée de DbConnection (injectée par l'ApplicationContext). */
    public ActeRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Acte> findAll() {
        return lire("SELECT " + COLONNES + " FROM acte ORDER BY categorie, libelle");
    }

    @Override
    public List<Acte> findActifs() {
        return lire("SELECT " + COLONNES + " FROM acte WHERE actif = TRUE ORDER BY categorie, libelle");
    }

    @Override
    public Acte findById(Long id) {
        List<Acte> r = lire("SELECT " + COLONNES + " FROM acte WHERE id = ?", id);
        return r.isEmpty() ? null : r.getFirst();
    }

    @Override
    public boolean existsByLibelle(String libelle, Long idExclu) {
        String sql = "SELECT COUNT(*) FROM acte WHERE LOWER(libelle) = LOWER(?) AND id <> ?";
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, libelle,
                idExclu == null ? -1L : idExclu);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getLong(1) > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Vérification du libellé impossible", e);
        }
    }

    @Override
    public Acte save(Acte a) {
        String sql = "INSERT INTO acte (libelle, categorie, prix_base, localise, actif) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, true,
                a.getLibelle(), a.getCategorie(), a.getPrixBase(), a.isLocalise(), a.isActif())) {
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    a.setId(cles.getLong(1));
                }
            }
            return a;
        } catch (SQLException e) {
            throw traduire("Ajout de l'acte impossible", e);
        }
    }

    @Override
    public boolean update(Acte a) {
        String sql = "UPDATE acte SET libelle = ?, categorie = ?, prix_base = ?, localise = ?, actif = ? WHERE id = ?";
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false,
                a.getLibelle(), a.getCategorie(), a.getPrixBase(), a.isLocalise(), a.isActif(), a.getId())) {
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw traduire("Modification de l'acte impossible", e);
        }
    }

    private static RepositoryException traduire(String message, SQLException e) {
        if (e.getErrorCode() == 1062) {      // UNIQUE (libelle) : deux postes ont saisi le même libellé
            return new DuplicateEntryException("Un acte porte déjà ce libellé", e);
        }
        return new RepositoryException(message, e);
    }

    private List<Acte> lire(String sql, Object... parametres) {
        List<Acte> actes = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                actes.add(ConsultationRowMappers.acte(rs));
            }
            return actes;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des actes impossible", e);
        }
    }
}
