package ma.emsi.cabinet.repository.mysql.rappel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.RendezVousARappeler;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.repository.api.rappel.RendezVousRappelRepository;

/**
 * Lecture JDBC de l'agenda pour les rappels : rendez_vous (Souhaila), patients (module Patient),
 * utilisateur (médecin) et le dernier rappel réussi de chaque rendez-vous.
 */
public class MySqlRendezVousRappelRepository implements RendezVousRappelRepository {

    private static final String SELECT = """
            SELECT r.id_rdv, r.debut, r.motif, r.statut, p.id_patient, p.prenom, p.nom, p.telephone, m.nom_complet,
                   x.canal, x.statut, x.envoye_le, u.nom_complet
            FROM rendez_vous r
            JOIN patients p ON p.id_patient = r.id_patient
            JOIN utilisateur m ON m.id = r.id_medecin
            LEFT JOIN rappels x ON x.id_rappel = (SELECT MAX(y.id_rappel) FROM rappels y
                                                  WHERE y.id_rdv = r.id_rdv AND y.statut IN ('ENVOYE', 'OUVERT'))
            LEFT JOIN utilisateur u ON u.id = x.id_utilisateur
            """;

    private final DbConnection db;

    public MySqlRendezVousRappelRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<RendezVousARappeler> aRappeler(LocalDate jour) {
        String sql = SELECT + "WHERE r.debut >= ? AND r.debut < ? AND r.statut IN ('PLANIFIE', 'CONFIRME') "
                + "ORDER BY r.debut, r.id_rdv";
        List<RendezVousARappeler> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(jour.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(jour.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(ligne(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des rendez-vous à rappeler impossible", e);
        }
    }

    @Override
    public Optional<RendezVousARappeler> findById(long idRdv) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE r.id_rdv = ?")) {
            ps.setLong(1, idRdv);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(ligne(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du rendez-vous impossible", e);
        }
    }

    private static RendezVousARappeler ligne(ResultSet rs) throws SQLException {
        String canal = rs.getString(10);
        Timestamp le = rs.getTimestamp(12);
        return new RendezVousARappeler(rs.getLong(1), rs.getTimestamp(2).toLocalDateTime(), rs.getString(3),
                rs.getString(4), rs.getLong(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9),
                canal == null ? null : Canal.valueOf(canal),
                canal == null ? null : StatutRappel.valueOf(rs.getString(11)),
                le == null ? null : le.toLocalDateTime(), rs.getString(13));
    }
}
