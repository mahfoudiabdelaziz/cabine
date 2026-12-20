package ma.emsi.cabinet.repository.mysql.certificat;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.certificat.ConsultationReference;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;
import ma.emsi.cabinet.repository.api.certificat.CertificatReferenceRepository;

/** Lecture JDBC des patients (module Patient) et des consultations (module Consultations). */
public class MySqlCertificatReferenceRepository implements CertificatReferenceRepository {

    private static final String PATIENT = "SELECT id_patient, nom, prenom, cin, date_naissance, sexe FROM patients ";
    /** La consultation est rattachée au dossier médical, lui-même rattaché au patient. */
    private static final String CONSULTATION = """
            SELECT co.id, d.id_patient, co.date_consultation, co.statut
            FROM consultation co
            JOIN dossiers_medicaux d ON d.id_dossier = co.dossier_id
            """;

    private final DbConnection db;

    public MySqlCertificatReferenceRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<PatientReference> findPatient(long idPatient) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(PATIENT + "WHERE id_patient = ?")) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(patient(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du patient impossible", e);
        }
    }

    @Override
    public List<PatientReference> rechercherPatients(String texte, int limite) {
        boolean filtre = texte != null && !texte.isBlank();
        String sql = PATIENT
                + (filtre ? "WHERE nom LIKE ? OR prenom LIKE ? OR cin LIKE ? OR telephone LIKE ? " : "")
                + "ORDER BY nom, prenom LIMIT ?";
        List<PatientReference> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            if (filtre) {
                String motif = "%" + MySqlCertificatRepository.echapperLike(texte.strip()) + "%";
                for (; i <= 4; i++) {
                    ps.setString(i, motif);
                }
            }
            ps.setInt(i, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(patient(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Recherche des patients impossible", e);
        }
    }

    @Override
    public Optional<ConsultationReference> findConsultation(long idConsultation) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(CONSULTATION + "WHERE co.id = ?")) {
            ps.setLong(1, idConsultation);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(consultation(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture de la consultation impossible", e);
        }
    }

    @Override
    public List<ConsultationReference> consultationsDuPatient(long idPatient) {
        List<ConsultationReference> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(CONSULTATION
                     + "WHERE d.id_patient = ? ORDER BY co.date_consultation DESC")) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(consultation(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des consultations du patient impossible", e);
        }
    }

    private static PatientReference patient(ResultSet rs) throws SQLException {
        Date naissance = rs.getDate("date_naissance");
        return new PatientReference(rs.getLong("id_patient"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("cin"), naissance == null ? null : naissance.toLocalDate(), rs.getString("sexe"));
    }

    private static ConsultationReference consultation(ResultSet rs) throws SQLException {
        return new ConsultationReference(rs.getLong(1), rs.getLong(2), rs.getTimestamp(3).toLocalDateTime(),
                rs.getString(4));
    }
}
