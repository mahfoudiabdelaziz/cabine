package ma.emsi.cabinet.repository.mysql.consultation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.consultation.Intervention;
import ma.emsi.cabinet.repository.api.consultation.InterventionRepo;
import ma.emsi.cabinet.repository.jdbc.JdbcUtil;

/** Implémentation JDBC/MySQL des interventions (table intervention). */
public class InterventionRepoImpl implements InterventionRepo {

    private static final String COLONNES =
            "id, consultation_id, acte_id, libelle_acte_snapshot, dent, quantite, prix_unitaire";
    private final Connection connection;

    public InterventionRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Intervention> findByConsultationId(Long consultationId) {
        return lire("SELECT " + COLONNES + " FROM intervention WHERE consultation_id = ? ORDER BY id", consultationId);
    }

    @Override
    public Intervention findById(Long id) {
        List<Intervention> r = lire("SELECT " + COLONNES + " FROM intervention WHERE id = ?", id);
        return r.isEmpty() ? null : r.getFirst();
    }

    @Override
    public Intervention save(Intervention i) {
        String sql = """
                INSERT INTO intervention
                    (consultation_id, acte_id, libelle_acte_snapshot, dent, quantite, prix_unitaire)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, true,
                i.getConsultationId(), i.getActeId(), i.getLibelleActe(), i.getDent(),
                i.getQuantite(), i.getPrixUnitaire())) {
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    i.setId(cles.getLong(1));
                }
            }
            return i;
        } catch (SQLException e) {
            throw new RepositoryException("Ajout de l'intervention impossible", e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection,
                "DELETE FROM intervention WHERE id = ?", false, id)) {
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Suppression de l'intervention impossible", e);
        }
    }

    private List<Intervention> lire(String sql, Object... parametres) {
        List<Intervention> lignes = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lignes.add(ConsultationRowMappers.intervention(rs));
            }
            return lignes;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des interventions impossible", e);
        }
    }
}
