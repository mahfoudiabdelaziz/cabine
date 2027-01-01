package ma.emsi.cabinet.repository.mysql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Certificat;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Consultation;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Facture;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Ordonnance;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;
import ma.emsi.cabinet.repository.api.patient.SuiviPatientRepository;

/** Requêtes de lecture du dossier médical : une par module, sans modifier les modules eux-mêmes (Abdelaziz). */
public class MySqlSuiviPatientRepository implements SuiviPatientRepository {

    private interface Lecteur<T> {
        T lire(ResultSet rs) throws SQLException;
    }

    private final DbConnection db;

    public MySqlSuiviPatientRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<Consultation> consultations(long idPatient) {
        return lire("""
                SELECT c.date_consultation, u.nom_complet, c.statut,
                       GROUP_CONCAT(CONCAT(i.libelle_acte_snapshot, IF(i.dent IS NULL, '', CONCAT(' (', i.dent, ')')))
                                    ORDER BY i.id SEPARATOR ', ') AS actes,
                       COALESCE(SUM(i.quantite * i.prix_unitaire), 0) AS total
                FROM consultation c
                JOIN dossiers_medicaux d ON d.id_dossier = c.dossier_id
                JOIN utilisateur u ON u.id = c.medecin_id
                LEFT JOIN intervention i ON i.consultation_id = c.id
                WHERE d.id_patient = ?
                GROUP BY c.id, c.date_consultation, u.nom_complet, c.statut
                ORDER BY c.date_consultation DESC, c.id DESC
                """, idPatient, rs -> new Consultation(rs.getObject("date_consultation", LocalDateTime.class),
                rs.getString("nom_complet"), rs.getString("actes"), rs.getBigDecimal("total"),
                "VALIDEE".equals(rs.getString("statut"))));
    }

    @Override
    public List<Ordonnance> ordonnances(long idPatient) {
        return lire("""
                SELECT o.date_emission, o.numero, u.nom_complet,
                       GROUP_CONCAT(CONCAT_WS(' ', m.nom, m.dosage) ORDER BY l.id_ligne SEPARATOR ', ') AS medicaments
                FROM ordonnances o
                JOIN utilisateur u ON u.id = o.id_medecin
                JOIN ordonnance_medicaments l ON l.id_ordonnance = o.id_ordonnance
                JOIN medicaments m ON m.id_medicament = l.id_medicament
                WHERE o.id_patient = ?
                GROUP BY o.id_ordonnance, o.date_emission, o.numero, u.nom_complet
                ORDER BY o.date_emission DESC, o.id_ordonnance DESC
                """, idPatient, rs -> new Ordonnance(rs.getObject("date_emission", LocalDate.class),
                rs.getString("numero"), rs.getString("nom_complet"), rs.getString("medicaments")));
    }

    @Override
    public List<Certificat> certificats(long idPatient) {
        return lire("""
                SELECT c.date_emission, c.numero, c.type_certificat, u.nom_complet, c.statut
                FROM certificats c
                JOIN utilisateur u ON u.id = c.id_medecin
                WHERE c.id_patient = ?
                ORDER BY c.date_emission DESC, c.id_certificat DESC
                """, idPatient, rs -> new Certificat(rs.getObject("date_emission", LocalDate.class),
                rs.getString("numero"), TypeCertificat.valueOf(rs.getString("type_certificat")).libelle(),
                rs.getString("nom_complet"), "ANNULE".equals(rs.getString("statut"))));
    }

    @Override
    public List<Facture> factures(long idPatient) {
        return lire("""
                SELECT f.date_facture, f.numero, f.montant_total, f.statut,
                       COALESCE((SELECT SUM(p.montant) FROM paiements p WHERE p.id_facture = f.id_facture), 0) AS paye
                FROM factures f
                WHERE f.id_patient = ?
                ORDER BY f.date_facture DESC, f.id_facture DESC
                """, idPatient, rs -> new Facture(rs.getObject("date_facture", LocalDate.class), rs.getString("numero"),
                rs.getBigDecimal("montant_total"), rs.getBigDecimal("paye"),
                StatutFacture.valueOf(rs.getString("statut")).getLibelle()));
    }

    private <T> List<T> lire(String sql, long idPatient, Lecteur<T> lecteur) {
        List<T> lignes = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignes.add(lecteur.lire(rs));
                }
            }
            return lignes;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du suivi du patient impossible", e);
        }
    }
}
