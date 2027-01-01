package ma.emsi.cabinet.repository.mysql.rappel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.Rappel;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.repository.api.rappel.RappelRepository;

/** JDBC de la table rappels (Abdelaziz). */
public class MySqlRappelRepository implements RappelRepository {

    private static final String SELECT = """
            SELECT x.id_rappel, x.id_rdv, x.canal, x.telephone, x.message, x.statut, x.envoye_le,
                   x.id_utilisateur, u.nom_complet, x.detail
            FROM rappels x JOIN utilisateur u ON u.id = x.id_utilisateur
            """;

    private final DbConnection db;

    public MySqlRappelRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public long save(Rappel r) {
        String sql = """
                INSERT INTO rappels (id_rdv, canal, telephone, message, statut, envoye_le, id_utilisateur, detail)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, r.idRdv());
            ps.setString(2, r.canal().name());
            ps.setString(3, r.telephone());
            ps.setString(4, r.message());
            ps.setString(5, r.statut().name());
            ps.setTimestamp(6, Timestamp.valueOf(r.envoyeLe()));
            ps.setLong(7, r.idUtilisateur());
            ps.setString(8, r.detail());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new RepositoryException("Identifiant du rappel non retourné", null);
                }
                return cles.getLong(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du rappel impossible", e);
        }
    }

    @Override
    public Optional<Rappel> dernierReussi(long idRdv) {
        List<Rappel> l = lire(SELECT + "WHERE x.id_rdv = ? AND x.statut IN ('ENVOYE', 'OUVERT') "
                + "ORDER BY x.envoye_le DESC, x.id_rappel DESC LIMIT 1", idRdv);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(0));
    }

    @Override
    public List<Rappel> parRendezVous(long idRdv) {
        return lire(SELECT + "WHERE x.id_rdv = ? ORDER BY x.envoye_le DESC, x.id_rappel DESC", idRdv);
    }

    private List<Rappel> lire(String sql, long idRdv) {
        List<Rappel> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idRdv);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Rappel(rs.getLong(1), rs.getLong(2), Canal.valueOf(rs.getString(3)), rs.getString(4),
                            rs.getString(5), StatutRappel.valueOf(rs.getString(6)), rs.getTimestamp(7).toLocalDateTime(),
                            rs.getLong(8), rs.getString(9), rs.getString(10)));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des rappels impossible", e);
        }
    }
}
