package ma.emsi.cabinet.repository.mysql.dentaire;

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
import ma.emsi.cabinet.model.entity.dentaire.ActeSurDent;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.PatientDentaire;
import ma.emsi.cabinet.repository.api.dentaire.SchemaReferenceRepository;

/** Lecture JDBC des patients (module Patient) et des actes localisés (module Consultations, lecture seule). */
public class MySqlSchemaReferenceRepository implements SchemaReferenceRepository {

    private static final String PATIENT = "SELECT id_patient, nom, prenom, cin, date_naissance FROM patients ";
    /** L'intervention appartient à une consultation, rattachée au dossier médical, lui-même rattaché au patient. */
    private static final String ACTES = """
            SELECT i.dent, co.date_consultation, i.libelle_acte_snapshot, i.quantite, u.nom_complet, co.statut
            FROM intervention i
            JOIN consultation co ON co.id = i.consultation_id
            JOIN dossiers_medicaux d ON d.id_dossier = co.dossier_id
            JOIN utilisateur u ON u.id = co.medecin_id
            WHERE d.id_patient = ? AND i.dent IS NOT NULL
            ORDER BY co.date_consultation DESC, i.id DESC
            """;

    private final DbConnection db;

    public MySqlSchemaReferenceRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<PatientDentaire> findPatient(long idPatient) {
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
    public List<PatientDentaire> rechercherPatients(String texte, int limite) {
        boolean filtre = texte != null && !texte.isBlank();
        String sql = PATIENT
                + (filtre ? "WHERE nom LIKE ? OR prenom LIKE ? OR cin LIKE ? OR telephone LIKE ? " : "")
                + "ORDER BY nom, prenom LIMIT ?";
        List<PatientDentaire> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            if (filtre) {
                String motif = "%" + echapperLike(texte.strip()) + "%";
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
    public Optional<Long> patientDuDossier(long idDossier) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id_patient FROM dossiers_medicaux WHERE id_dossier = ?")) {
            ps.setLong(1, idDossier);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du dossier médical impossible", e);
        }
    }

    @Override
    public List<ActeSurDent> actesDuPatient(long idPatient) {
        List<ActeSurDent> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(ACTES)) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer dent = numeroDent(rs.getString(1));
                    if (dent != null) {
                        liste.add(new ActeSurDent(dent, rs.getTimestamp(2).toLocalDateTime(), rs.getString(3),
                                rs.getInt(4), rs.getString(5), rs.getString(6)));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des actes du patient impossible", e);
        }
    }

    /** intervention.dent est un texte (VARCHAR(2)) : on ignore les valeurs qui ne sont pas un numéro FDI. */
    static Integer numeroDent(String texte) {
        if (texte == null) {
            return null;
        }
        try {
            int n = Integer.parseInt(texte.strip());
            return Dent.valide(n) ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Les caractères % et _ tapés par l'utilisateur sont cherchés tels quels. */
    static String echapperLike(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static PatientDentaire patient(ResultSet rs) throws SQLException {
        Date naissance = rs.getDate("date_naissance");
        return new PatientDentaire(rs.getLong("id_patient"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("cin"), naissance == null ? null : naissance.toLocalDate());
    }
}
