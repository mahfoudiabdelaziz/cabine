package ma.emsi.cabinet.repository.mysql.consultation;

import static ma.emsi.cabinet.repository.mysql.consultation.ConsultationRowMappers.timestamp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.repository.api.consultation.ConsultationRepo;
import ma.emsi.cabinet.repository.jdbc.JdbcUtil;

/** Implémentation JDBC/MySQL des consultations (table consultation). */
public class ConsultationRepoImpl implements ConsultationRepo {

    private static final String COLONNES =
            "id, dossier_id, medecin_id, rdv_id, date_consultation, observation, statut, date_validation";
    private final Connection connection;

    public ConsultationRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Consultation findById(Long id) {
        List<Consultation> r = lire("SELECT " + COLONNES + " FROM consultation WHERE id = ?", id);
        return r.isEmpty() ? null : r.getFirst();
    }

    @Override
    public Consultation findByIdForUpdate(Long id) {
        // FOR UPDATE : une clôture depuis un autre poste attend la fin de la transaction en cours
        List<Consultation> r = lire("SELECT " + COLONNES + " FROM consultation WHERE id = ? FOR UPDATE", id);
        return r.isEmpty() ? null : r.getFirst();
    }

    @Override
    public List<Consultation> findByDossierId(Long dossierId) {
        return lire("SELECT " + COLONNES
                + " FROM consultation WHERE dossier_id = ? ORDER BY date_consultation DESC, id DESC", dossierId);
    }

    @Override
    public boolean existsByRdvId(Long rdvId) {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection,
                "SELECT COUNT(*) FROM consultation WHERE rdv_id = ?", false, rdvId);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getLong(1) > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Vérification du rendez-vous impossible", e);
        }
    }

    @Override
    public Consultation save(Consultation c) {
        String sql = """
                INSERT INTO consultation (dossier_id, medecin_id, rdv_id, date_consultation, observation, statut)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, true,
                c.getDossierId(), c.getMedecinId(), c.getRdvId(), timestamp(c.getDateConsultation()),
                c.getObservation(), c.getStatut().name())) {
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    c.setId(cles.getLong(1));
                }
            }
            return c;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {     // UNIQUE (rdv_id) : filet de sécurité en base (RG-06)
                throw new DuplicateEntryException("Une consultation existe déjà pour ce rendez-vous", e);
            }
            throw new RepositoryException("Enregistrement de la consultation impossible", e);
        }
    }

    @Override
    public boolean updateBrouillon(Consultation c) {
        String sql = "UPDATE consultation SET date_consultation = ?, observation = ? WHERE id = ? AND statut = 'BROUILLON'";
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false,
                timestamp(c.getDateConsultation()), c.getObservation(), c.getId())) {
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Modification de la consultation impossible", e);
        }
    }

    @Override
    public boolean valider(Long consultationId) {
        String sql = "UPDATE consultation SET statut = 'VALIDEE', date_validation = NOW() WHERE id = ? AND statut = 'BROUILLON'";
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, consultationId)) {
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Clôture de la consultation impossible", e);
        }
    }

    private List<Consultation> lire(String sql, Object... parametres) {
        List<Consultation> liste = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(ConsultationRowMappers.consultation(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des consultations impossible", e);
        }
    }
}
