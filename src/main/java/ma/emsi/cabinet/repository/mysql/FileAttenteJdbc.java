package ma.emsi.cabinet.repository.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Passage;

/** Requêtes communes à l'agenda et à la prise en charge. Ne valide jamais la transaction appelante. */
public final class FileAttenteJdbc {
    private FileAttenteJdbc() {}

    // Colonnes non qualifiées pour les requêtes sur la seule table rendez_vous.
    static final String PRESENT = "statut = 'ARRIVE' AND heure_arrivee >= CURRENT_DATE() AND heure_arrivee <= NOW()";
    private static final String CONFIGURATION = """
            SELECT NOW(), EXISTS (SELECT 1 FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'rendez_vous' AND column_name = 'sans_rdv')
            """;

    /** L'ancienne base fonctionne sans migration. Ne jamais déduire le type d'une égalité d'horaires. */
    static boolean typeDisponible(Connection cn) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(CONFIGURATION);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBoolean(2);
        }
    }

    static int compter(Connection cn, Long medecin) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rendez_vous WHERE " + PRESENT
                + (medecin == null ? "" : " AND id_medecin = ?");
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (medecin != null) ps.setLong(1, medecin);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    static SalleAttenteDto lire(Connection cn, Long medecin) throws SQLException {
        LocalDateTime heure;
        boolean distingueType;
        try (PreparedStatement ps = cn.prepareStatement(CONFIGURATION); ResultSet rs = ps.executeQuery()) {
            rs.next();
            heure = rs.getObject(1, LocalDateTime.class);
            distingueType = rs.getBoolean(2);
        }
        String sql = """
                SELECT r.id_rdv, r.id_medecin, r.debut, r.heure_arrivee, r.statut,
                       TRIM(CONCAT_WS(' ', p.prenom, p.nom)) AS patient, u.nom_complet AS medecin,
                       %s AS type_accueil, d.id_dossier, c.id AS consultation_id, c.date_validation
                FROM rendez_vous r
                JOIN patients p ON p.id_patient = r.id_patient
                JOIN utilisateur u ON u.id = r.id_medecin
                LEFT JOIN dossiers_medicaux d ON d.id_patient = r.id_patient
                LEFT JOIN consultation c ON c.rdv_id = r.id_rdv
                WHERE (r.statut IN ('ARRIVE', 'EN_COURS')
                    OR (r.statut = 'TERMINE' AND COALESCE(c.date_validation, r.heure_arrivee) BETWEEN ? AND ?))
                    %s
                """.formatted(distingueType ? "r.sans_rdv" : "NULL",
                              medecin == null ? "" : "AND r.id_medecin = ?");
        var lignes = new ArrayList<Passage>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, heure.toLocalDate().atStartOfDay());
            ps.setObject(2, heure);
            if (medecin != null) ps.setLong(3, medecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long rdv = rs.getLong("id_rdv");
                    boolean type = rs.getBoolean("type_accueil");
                    Boolean sansRdv = rs.wasNull() ? null : type;
                    lignes.add(new Passage(rdv, rs.getLong("id_medecin"), rs.getString("patient"),
                            rs.getString("medecin"), rs.getObject("debut", LocalDateTime.class),
                            rs.getObject("heure_arrivee", LocalDateTime.class),
                            rs.getObject("date_validation", LocalDateTime.class),
                            rs.getString("statut"), sansRdv,
                            rs.getObject("id_dossier", Long.class), rs.getObject("consultation_id", Long.class)));
                }
            }
        }
        return new SalleAttenteDto(heure, lignes);
    }

    /** Même verrou patient que pour l'accueil sans RDV, y compris entre deux médecins. */
    static Long patientLibre(Connection cn, long rdv) throws SQLException {
        long patient;
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT id_patient FROM patients
                WHERE id_patient = (SELECT id_patient FROM rendez_vous WHERE id_rdv = ?) FOR UPDATE
                """)) {
            ps.setLong(1, rdv);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                patient = rs.getLong(1);
            }
        }
        String sql = "SELECT 1 FROM rendez_vous WHERE id_patient = ? AND (statut = 'EN_COURS' OR ("
                + PRESENT + ")) LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, patient);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? null : patient;
            }
        }
    }

    /** L'ordre des verrous est toujours médecin, puis rendez-vous. */
    public static boolean verrouillerMedecin(Connection cn, long medecin) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT actif, role FROM utilisateur WHERE id=? FOR UPDATE")) {
            ps.setLong(1, medecin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean("actif") && "MEDECIN".equals(rs.getString("role"));
            }
        }
    }

    /** À appeler dans la transaction qui détient déjà le verrou du médecin. */
    public static boolean demarrer(Connection cn, long medecin, long rdv) throws SQLException {
        if (cn.getAutoCommit()) throw new SQLException("Transaction de prise en charge requise.");
        String occupation = "SELECT 1 FROM rendez_vous WHERE id_medecin=? AND statut='EN_COURS' LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(occupation)) {
            ps.setLong(1, medecin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return false;
            }
        }
        String premier = "SELECT id_rdv FROM rendez_vous WHERE id_medecin=? AND " + PRESENT
                + " ORDER BY heure_arrivee ASC, id_rdv ASC LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(premier)) {
            ps.setLong(1, medecin);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getLong(1) != rdv) return false;
            }
        }
        String sql = """
                UPDATE rendez_vous SET statut = 'EN_COURS'
                WHERE id_rdv = ? AND id_medecin = ? AND %s
                  AND NOT EXISTS (SELECT 1 FROM indisponibilite_medecin i
                      WHERE i.id_medecin = rendez_vous.id_medecin
                      AND ((i.debut < rendez_vous.fin AND i.fin > rendez_vous.debut)
                          OR (i.debut <= NOW() AND i.fin > NOW())))
                """.formatted(PRESENT);
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, rdv);
            ps.setLong(2, medecin);
            return ps.executeUpdate() == 1;
        }
    }
}
