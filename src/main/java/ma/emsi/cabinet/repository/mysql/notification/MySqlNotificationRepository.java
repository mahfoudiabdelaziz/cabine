package ma.emsi.cabinet.repository.mysql.notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.notification.Notification;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.notification.NotificationRepository;

/** JDBC de la table notifications (Abdelaziz). */
public class MySqlNotificationRepository implements NotificationRepository {

    private static final String LECTURE = "SELECT n.id_notification, n.type, n.message, n.role_destinataire, "
            + "n.id_destinataire, n.id_emetteur, u.nom_complet AS emetteur, n.id_reference, n.date_creation, n.lue_le "
            + "FROM notifications n LEFT JOIN utilisateur u ON u.id = n.id_emetteur WHERE ";
    /** Deux paramètres de rôle et d'utilisateur, puis l'utilisateur à exclure comme émetteur. */
    private static final String ADRESSEE = "n.role_destinataire = ? AND (n.id_destinataire IS NULL OR n.id_destinataire = ?) "
            + "AND (n.id_emetteur IS NULL OR n.id_emetteur <> ?) ";

    private final DbConnection db;

    public MySqlNotificationRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Notification n) {
        String sql = "INSERT INTO notifications (type, message, role_destinataire, id_destinataire, id_emetteur, "
                + "id_reference) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, n.type().name());
            ps.setString(2, n.message());
            ps.setString(3, n.role().name());
            nombre(ps, 4, n.idDestinataire());
            nombre(ps, 5, n.idEmetteur());
            nombre(ps, 6, n.idReference());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement de la notification impossible", e);
        }
    }

    @Override
    public List<Notification> pour(long idUtilisateur, Role role, int limite) {
        return lire(LECTURE + ADRESSEE + "ORDER BY n.id_notification DESC LIMIT ?", idUtilisateur, role, limite);
    }

    @Override
    public List<Notification> nonLuesApres(long idUtilisateur, Role role, long apresId, int limite) {
        // les plus récentes d'abord pour respecter la limite, puis remises dans l'ordre d'arrivée
        List<Notification> liste = lire(LECTURE + ADRESSEE + "AND n.lue_le IS NULL AND n.id_notification > ? "
                + "ORDER BY n.id_notification DESC LIMIT ?", idUtilisateur, role, apresId, limite);
        return liste.reversed();
    }

    @Override
    public int compterNonLues(long idUtilisateur, Role role) {
        String sql = "SELECT COUNT(*) FROM notifications n WHERE " + ADRESSEE + "AND n.lue_le IS NULL";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            adresser(ps, idUtilisateur, role);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des notifications impossible", e);
        }
    }

    @Override
    public boolean marquerLue(long idNotification, long idUtilisateur, Role role) {
        return marquer("UPDATE notifications n SET n.lue_le = NOW() WHERE " + ADRESSEE
                + "AND n.lue_le IS NULL AND n.id_notification = ?", idUtilisateur, role, idNotification) == 1;
    }

    @Override
    public int marquerToutesLues(long idUtilisateur, Role role) {
        return marquer("UPDATE notifications n SET n.lue_le = NOW() WHERE " + ADRESSEE + "AND n.lue_le IS NULL",
                idUtilisateur, role);
    }

    private int marquer(String sql, long idUtilisateur, Role role, long... suite) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            completer(ps, idUtilisateur, role, suite);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Mise à jour des notifications impossible", e);
        }
    }

    private List<Notification> lire(String sql, long idUtilisateur, Role role, long... suite) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            completer(ps, idUtilisateur, role, suite);
            List<Notification> liste = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Notification(rs.getLong("id_notification"),
                            TypeNotification.valueOf(rs.getString("type")), rs.getString("message"),
                            Role.valueOf(rs.getString("role_destinataire")), rs.getObject("id_destinataire", Long.class),
                            rs.getObject("id_emetteur", Long.class), rs.getString("emetteur"),
                            rs.getObject("id_reference", Long.class), rs.getObject("date_creation", LocalDateTime.class),
                            rs.getObject("lue_le", LocalDateTime.class) != null));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des notifications impossible", e);
        }
    }

    private static void completer(PreparedStatement ps, long idUtilisateur, Role role, long... suite) throws SQLException {
        adresser(ps, idUtilisateur, role);
        for (int i = 0; i < suite.length; i++) {
            ps.setLong(4 + i, suite[i]);
        }
    }

    private static void adresser(PreparedStatement ps, long idUtilisateur, Role role) throws SQLException {
        ps.setString(1, role.name());
        ps.setLong(2, idUtilisateur);
        ps.setLong(3, idUtilisateur);
    }

    private static void nombre(PreparedStatement ps, int position, Long valeur) throws SQLException {
        if (valeur == null) {
            ps.setNull(position, Types.BIGINT);
        } else {
            ps.setLong(position, valeur);
        }
    }
}
