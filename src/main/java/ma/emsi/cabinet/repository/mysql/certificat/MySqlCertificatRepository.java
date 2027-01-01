package ma.emsi.cabinet.repository.mysql.certificat;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.certificat.Certificat;
import ma.emsi.cabinet.model.entity.certificat.CertificatDetaille;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.repository.api.certificat.CertificatRepository;

/** Implémentation JDBC de CertificatRepository. */
public class MySqlCertificatRepository implements CertificatRepository {

    private static final String SELECT = """
            SELECT c.id_certificat, c.numero, c.type_certificat, c.id_patient, c.id_medecin, c.id_consultation,
                   c.date_emission, c.date_debut, c.nombre_jours, c.observations, c.statut, c.motif_annulation,
                   p.nom, p.prenom, p.cin, p.date_naissance, p.sexe,
                   u.nom_complet AS nom_medecin, co.date_consultation
            FROM certificats c
            JOIN patients p ON p.id_patient = c.id_patient
            JOIN utilisateur u ON u.id = c.id_medecin
            LEFT JOIN consultation co ON co.id = c.id_consultation
            """;

    private final DbConnection db;

    public MySqlCertificatRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Certificat certificat) {
        String sql = "INSERT INTO certificats (numero, type_certificat, id_patient, id_medecin, id_consultation, "
                + "date_emission, date_debut, nombre_jours, observations, statut) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, certificat.getNumero());
            ps.setString(2, certificat.getType().name());
            ps.setLong(3, certificat.getIdPatient());
            ps.setLong(4, certificat.getIdMedecin());
            if (certificat.getIdConsultation() == null) {
                ps.setNull(5, Types.BIGINT);
            } else {
                ps.setLong(5, certificat.getIdConsultation());
            }
            ps.setDate(6, Date.valueOf(certificat.getDateEmission()));
            ps.setDate(7, certificat.getDateDebut() == null ? null : Date.valueOf(certificat.getDateDebut()));
            if (certificat.getNombreJours() == null) {
                ps.setNull(8, Types.INTEGER);
            } else {
                ps.setInt(8, certificat.getNombreJours());
            }
            ps.setString(9, certificat.getObservations());
            ps.setString(10, certificat.getStatut());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    certificat.setId(cles.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement du certificat impossible", e);
        }
    }

    @Override
    public Optional<CertificatDetaille> findById(long id) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.id_certificat = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du certificat impossible", e);
        }
    }

    @Override
    public List<CertificatDetaille> findByPeriode(LocalDate debut, LocalDate fin, String recherche) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE c.date_emission BETWEEN ? AND ? ");
        boolean filtre = recherche != null && !recherche.isBlank();
        if (filtre) {
            sql.append("AND (c.numero LIKE ? OR p.nom LIKE ? OR p.prenom LIKE ? OR p.cin LIKE ?) ");
        }
        sql.append("ORDER BY c.date_emission DESC, c.id_certificat DESC");
        List<CertificatDetaille> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            ps.setDate(1, Date.valueOf(debut));
            ps.setDate(2, Date.valueOf(fin));
            if (filtre) {
                String motif = "%" + echapperLike(recherche.strip()) + "%";
                for (int i = 3; i <= 6; i++) {
                    ps.setString(i, motif);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des certificats impossible", e);
        }
    }

    @Override
    public boolean existsByNumero(String numero) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM certificats WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Vérification du numéro de certificat impossible", e);
        }
    }

    @Override
    public boolean annuler(long id, String motif) {
        String sql = "UPDATE certificats SET statut = 'ANNULE', motif_annulation = ? "
                + "WHERE id_certificat = ? AND statut = 'VALIDE'";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, motif);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Annulation du certificat impossible", e);
        }
    }

    private static CertificatDetaille lire(ResultSet rs) throws SQLException {
        Certificat c = new Certificat();
        c.setId(rs.getLong("id_certificat"));
        c.setNumero(rs.getString("numero"));
        c.setType(TypeCertificat.valueOf(rs.getString("type_certificat")));
        c.setIdPatient(rs.getLong("id_patient"));
        c.setIdMedecin(rs.getLong("id_medecin"));
        long consultation = rs.getLong("id_consultation");
        c.setIdConsultation(rs.wasNull() ? null : consultation);
        c.setDateEmission(rs.getDate("date_emission").toLocalDate());
        Date debut = rs.getDate("date_debut");
        c.setDateDebut(debut == null ? null : debut.toLocalDate());
        int jours = rs.getInt("nombre_jours");
        c.setNombreJours(rs.wasNull() ? null : jours);
        c.setObservations(rs.getString("observations"));
        c.setStatut(rs.getString("statut"));
        c.setMotifAnnulation(rs.getString("motif_annulation"));
        Date naissance = rs.getDate("date_naissance");
        PatientReference patient = new PatientReference(c.getIdPatient(), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("cin"), naissance == null ? null : naissance.toLocalDate(), rs.getString("sexe"));
        Timestamp consultee = rs.getTimestamp("date_consultation");
        return new CertificatDetaille(c, patient, rs.getString("nom_medecin"),
                consultee == null ? null : consultee.toLocalDateTime());
    }

    /** Les caractères % et _ saisis par l'utilisateur sont cherchés tels quels, pas comme jokers. */
    static String echapperLike(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
