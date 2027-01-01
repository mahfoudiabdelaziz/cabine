package ma.emsi.cabinet.repository.mysql;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.repository.api.DashboardRepository;

/**
 * Implémentation JDBC du tableau de bord (module d'Aya).
 * Accepte les noms du schéma commun et ceux de la base de démonstration.
 * Les modules dont les tables sont absentes contribuent des zéros et des listes vides.
 */
public class MySqlDashboardRepository implements DashboardRepository {

    private final DbConnection db;

    public MySqlDashboardRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Statistiques lire(LocalDateTime debut, LocalDateTime fin) {
        try (Connection c = db.getConnection()) {
            String tablePatients = tableExiste(c, "patients") ? "patients"
                    : tableExiste(c, "patient") ? "patient" : null;
            String tablePaiements = tableExiste(c, "paiements") ? "paiements"
                    : tableExiste(c, "paiement") ? "paiement" : null;
            boolean rdvExiste = tableExiste(c, "rendez_vous");
            boolean consultationExiste = tableExiste(c, "consultation");

            long patients = 0;
            long rdv = 0;
            long recus = 0;
            long consultations = 0;
            BigDecimal recettes = BigDecimal.ZERO;
            List<Ligne> listeRendezVous = List.of();
            List<Ligne> fileAttente = List.of();

            if (tablePatients != null) {
                String filtre = tablePatients.equals("patient") ? " WHERE archive = FALSE" : "";
                patients = compter(c, "SELECT COUNT(*) FROM " + tablePatients + filtre, null, null);
            }

            if (rdvExiste) {
                rdv = compter(c, "SELECT COUNT(*) FROM rendez_vous "
                        + "WHERE debut >= ? AND debut < ? AND statut <> 'ANNULE'", debut, fin);
                if (tablePatients != null) {
                    listeRendezVous = lignes(c, tablePatients, debut, fin, false);
                    fileAttente = lignes(c, tablePatients, debut, fin, true);
                }
            }

            if (consultationExiste) {
                recus = compter(c, "SELECT COUNT(DISTINCT dossier_id) FROM consultation "
                        + "WHERE date_consultation >= ? AND date_consultation < ? AND statut = 'VALIDEE'", debut, fin);
                consultations = compter(c, "SELECT COUNT(*) FROM consultation "
                        + "WHERE date_consultation >= ? AND date_consultation < ?", debut, fin);
            }

            if (tablePaiements != null) {
                try (PreparedStatement ps = preparer(c, "SELECT COALESCE(SUM(montant), 0) FROM " + tablePaiements
                        + " WHERE date_paiement >= ? AND date_paiement < ?", debut, fin);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        recettes = rs.getBigDecimal(1);
                    }
                }
            }

            return new Statistiques(patients, rdv, recus, consultations, recettes,
                    listeRendezVous, fileAttente);
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du tableau de bord impossible : " + e.getMessage(), e);
        }
    }

    private static boolean tableExiste(Connection c, String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    private static PreparedStatement preparer(Connection c, String sql, LocalDateTime debut, LocalDateTime fin)
            throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        if (debut != null) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(fin));
        }
        return ps;
    }

    private static long compter(Connection c, String sql, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        try (PreparedStatement ps = preparer(c, sql, debut, fin);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    /** Rendez-vous de la période ; avec fileAttente = true, seulement les patients arrivés (statut ARRIVE). */
    private static List<Ligne> lignes(Connection c, String tablePatients, LocalDateTime debut, LocalDateTime fin,
                                      boolean fileAttente) throws SQLException {
        String sql = "SELECT r.id_rdv AS id, p.id_patient AS patient_id, CONCAT_WS(' ', p.nom, p.prenom) AS patient, "
                + "r.debut, r.statut FROM rendez_vous r JOIN " + tablePatients + " p ON p.id_patient = r.id_patient "
                + "WHERE r.debut >= ? AND r.debut < ?"
                + (fileAttente ? " AND r.statut = 'ARRIVE' AND r.heure_arrivee BETWEEN CURRENT_DATE() AND NOW()"
                        + " ORDER BY r.heure_arrivee, r.id_rdv"
                        : " ORDER BY r.debut, r.id_rdv");
        List<Ligne> resultat = new ArrayList<>();
        try (PreparedStatement ps = preparer(c, sql, debut, fin);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resultat.add(new Ligne(rs.getLong("id"), rs.getLong("patient_id"), rs.getString("patient"),
                        rs.getTimestamp("debut").toLocalDateTime(), rs.getString("statut")));
            }
        }
        return resultat;
    }
}
