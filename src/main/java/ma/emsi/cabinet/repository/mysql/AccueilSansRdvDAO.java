package ma.emsi.cabinet.repository.mysql;

import ma.emsi.cabinet.config.DbConnection;
import java.sql.*;
import java.time.LocalDateTime;

/** Adaptateur JDBC pour la base commune du module Agenda. */
public class AccueilSansRdvDAO {
    private final DbConnection db;
    public AccueilSansRdvDAO(DbConnection db, RendezVousDAO rendezVous) { this.db = db; this.rendezVous = rendezVous; }

    private final RendezVousDAO rendezVous;

    public long accueillir(long idPatient, long idMedecin, int duree, String motif) {
        try {
            try (Connection cn = db.getConnection()) {
                if (!cn.getAutoCommit()) {
                    throw new SQLException("Une connexion autonome est nécessaire.");
                }
                cn.setAutoCommit(false);
                try {
                    // Même verrou que la planification et le déplacement existants.
                    if (!rendezVous.verrouillerMedecin(cn, idMedecin)) {
                        throw new IllegalArgumentException("Ce médecin n’est pas actif.");
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "SELECT id_patient FROM patients WHERE id_patient = ? FOR UPDATE")) {
                        ps.setLong(1, idPatient);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new IllegalArgumentException("Patient introuvable.");
                        }
                    }
                    LocalDateTime debut;
                    try (PreparedStatement ps = cn.prepareStatement("SELECT NOW()");
                         ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        debut = rs.getTimestamp(1).toLocalDateTime();
                    }
                    LocalDateTime fin = debut.plusMinutes(duree);
                    if (!fin.toLocalDate().equals(debut.toLocalDate())) {
                        throw new IllegalArgumentException("Le créneau doit se terminer aujourd’hui.");
                    }
                    // Un patient déjà pris en charge ou ayant un RDV actif aujourd’hui
                    // doit utiliser son rendez-vous existant.
                    String verification = """
                            SELECT id_rdv FROM rendez_vous
                            WHERE id_patient = ? AND (
                              statut = 'EN_COURS' OR (%s) OR
                              (statut IN ('PLANIFIE','CONFIRME') AND debut >= ? AND debut < ?)
                            ) LIMIT 1 FOR UPDATE
                            """.formatted(FileAttenteJdbc.PRESENT);
                    try (PreparedStatement ps = cn.prepareStatement(verification)) {
                        ps.setLong(1, idPatient);
                        ps.setTimestamp(2, Timestamp.valueOf(debut.toLocalDate().atStartOfDay()));
                        ps.setTimestamp(3, Timestamp.valueOf(debut.toLocalDate().plusDays(1).atStartOfDay()));
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) throw new IllegalArgumentException(
                                    "Ce patient a déjà un rendez-vous actif. Consultez son dossier.");
                        }
                    }
                    if (rendezVous.existeChevauchement(cn, idMedecin, debut, fin, 0)) {
                        throw new IllegalArgumentException(
                                "Créneau occupé. Choisissez un autre médecin ou planifiez un rendez-vous.");
                    }
                    boolean typeDisponible = FileAttenteJdbc.typeDisponible(cn);
                    String sql = """
                            INSERT INTO rendez_vous
                            (id_patient, id_medecin, debut, fin, motif, statut, heure_arrivee%s)
                            VALUES (?, ?, ?, ?, ?, 'ARRIVE', ?%s)
                            """.formatted(typeDisponible ? ", sans_rdv" : "", typeDisponible ? ", TRUE" : "");
                    long id;
                    try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setLong(1, idPatient);
                        ps.setLong(2, idMedecin);
                        ps.setTimestamp(3, Timestamp.valueOf(debut));
                        ps.setTimestamp(4, Timestamp.valueOf(fin));
                        ps.setString(5, motif);
                        ps.setTimestamp(6, Timestamp.valueOf(debut));
                        if (ps.executeUpdate() != 1) throw new SQLException("Création du rendez-vous impossible.");
                        try (ResultSet rs = ps.getGeneratedKeys()) {
                            if (!rs.next()) throw new SQLException("Identifiant du rendez-vous introuvable.");
                            id = rs.getLong(1);
                        }
                    }
                    cn.commit();
                    return id;
                } catch (SQLException | RuntimeException ex) {
                    try { cn.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                    throw ex;
                }
                // La connexion est fermée par try-with-resources ; ne pas réactiver
                // autoCommit après un éventuel échec de rollback.
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }
}
