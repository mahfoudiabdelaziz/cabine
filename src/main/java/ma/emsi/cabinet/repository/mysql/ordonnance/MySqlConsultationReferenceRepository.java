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
import ma.emsi.cabinet.model.entity.ordonnance.ConsultationReference;
import ma.emsi.cabinet.repository.api.ordonnance.ConsultationReferenceRepository;

/**
 * Lit les consultations du module de Marouan (table {@code consultation}, reliée au patient par
 * {@code dossiers_medicaux}). À activer dans application.properties après l'intégration de ce module.
 */
public class MySqlConsultationReferenceRepository implements ConsultationReferenceRepository {

    private static final String SELECT = """
            SELECT c.id, c.date_consultation, c.statut, c.medecin_id, d.id_patient,
                   CONCAT_WS(' ', p.prenom, p.nom) AS nom_patient
            FROM consultation c
            JOIN dossiers_medicaux d ON d.id_dossier = c.dossier_id
            JOIN patients p ON p.id_patient = d.id_patient
            """;

    private final DbConnection db;

    public MySqlConsultationReferenceRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<ConsultationReference> findById(long idConsultation) {
        List<ConsultationReference> resultat = chercher(SELECT + " WHERE c.id = ?", idConsultation);
        return resultat.stream().findFirst();
    }

    @Override
    public List<ConsultationReference> findByMedecin(long idMedecin) {
        return chercher(SELECT + " WHERE c.medecin_id = ? ORDER BY c.date_consultation DESC LIMIT 100", idMedecin);
    }

    private List<ConsultationReference> chercher(String sql, long parametre) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parametre);
            List<ConsultationReference> liste = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new ConsultationReference(rs.getLong("id"), rs.getLong("id_patient"),
                            rs.getString("nom_patient"), rs.getLong("medecin_id"),
                            rs.getTimestamp("date_consultation").toLocalDateTime(), rs.getString("statut")));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des consultations impossible", e);
        }
    }
}
