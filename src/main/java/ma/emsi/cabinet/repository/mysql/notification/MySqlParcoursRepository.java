package ma.emsi.cabinet.repository.mysql.notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;

/** Lecture des rendez-vous, dossiers et factures pour le texte des notifications (Abdelaziz). */
public class MySqlParcoursRepository implements ParcoursRepository {

    private static final String NOM_PATIENT = "TRIM(CONCAT_WS(' ', p.prenom, p.nom))";

    private interface Lecteur<T> {
        T lire(ResultSet rs) throws SQLException;
    }

    private final DbConnection db;

    public MySqlParcoursRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<Passage> passage(long idRdv) {
        return trouver("SELECT r.id_rdv, " + NOM_PATIENT + " AS patient, r.id_medecin, u.nom_complet, r.debut "
                + "FROM rendez_vous r JOIN patients p ON p.id_patient = r.id_patient "
                + "JOIN utilisateur u ON u.id = r.id_medecin WHERE r.id_rdv = ?", idRdv,
                rs -> new Passage(rs.getLong("id_rdv"), rs.getString("patient"), rs.getLong("id_medecin"),
                        rs.getString("nom_complet"), rs.getObject("debut", LocalDateTime.class)));
    }

    @Override
    public Optional<String> patientDuDossier(long idDossier) {
        return trouver("SELECT " + NOM_PATIENT + " FROM dossiers_medicaux d "
                + "JOIN patients p ON p.id_patient = d.id_patient WHERE d.id_dossier = ?", idDossier,
                rs -> rs.getString(1));
    }

    @Override
    public Optional<Long> medecinDeLaFacture(long idFacture) {
        return trouver("SELECT c.medecin_id FROM factures f JOIN consultation c ON c.id = f.id_consultation "
                + "WHERE f.id_facture = ?", idFacture, rs -> rs.getLong(1));
    }

    private <T> Optional<T> trouver(String sql, long id, Lecteur<T> lecteur) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(lecteur.lire(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du parcours du patient impossible", e);
        }
    }
}
