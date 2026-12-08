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
 * Implémentation JDBC du tableau de bord (module d'Aya, reprise de DashboardDAOImpl).
 * INTEGRATION : requêtes adaptées au schéma commun : patient (id_patient, archive), rendez_vous de Souhaila
 * (id_rdv, id_patient, debut, statut, heure_arrivee), consultation de Marouan (dossier_id, date_consultation,
 * statut VALIDEE) et paiement (provisoire en attendant le module Facturation).
 */
public class MySqlDashboardRepository implements DashboardRepository {

    private final DbConnection db;

    public MySqlDashboardRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Statistiques lire(LocalDateTime debut, LocalDateTime fin) {
        try (Connection c = db.getConnection()) {
            long patients = compter(c, "SELECT COUNT(*) FROM patient WHERE archive = FALSE", null, null);
            long rdv = compter(c, "SELECT COUNT(*) FROM rendez_vous WHERE debut >= ? AND debut < ? AND statut <> 'ANNULE'", debut, fin);
            long recus = compter(c, "SELECT COUNT(DISTINCT dossier_id) FROM consultation "
                    + "WHERE date_consultation >= ? AND date_consultation < ? AND statut = 'VALIDEE'", debut, fin);
            long consultations = compter(c, "SELECT COUNT(*) FROM consultation "
                    + "WHERE date_consultation >= ? AND date_consultation < ?", debut, fin);
            BigDecimal recettes;
            try (PreparedStatement ps = preparer(c, "SELECT COALESCE(SUM(montant), 0) FROM paiement "
                    + "WHERE date_paiement >= ? AND date_paiement < ?", debut, fin);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                recettes = rs.getBigDecimal(1);
            }
            return new Statistiques(patients, rdv, recus, consultations, recettes,
                    lignes(c, debut, fin, false), lignes(c, debut, fin, true));
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du tableau de bord impossible : " + e.getMessage(), e);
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
    private static List<Ligne> lignes(Connection c, LocalDateTime debut, LocalDateTime fin, boolean fileAttente)
            throws SQLException {
        String sql = "SELECT r.id_rdv AS id, p.id_patient AS patient_id, CONCAT(p.nom, ' ', p.prenom) AS patient, "
                + "r.debut, r.statut FROM rendez_vous r JOIN patient p ON p.id_patient = r.id_patient "
                + "WHERE r.debut >= ? AND r.debut < ?"
                + (fileAttente ? " AND r.statut = 'ARRIVE' ORDER BY r.heure_arrivee, r.id_rdv"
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
