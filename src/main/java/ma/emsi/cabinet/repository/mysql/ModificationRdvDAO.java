package ma.emsi.cabinet.repository.mysql;

import ma.emsi.cabinet.config.DbConnection;
import java.sql.*;
import java.time.LocalDateTime;

public class ModificationRdvDAO {
    private final DbConnection db;
    public ModificationRdvDAO(DbConnection db, RendezVousDAO rendezVous) { this.db = db; this.rendezVous = rendezVous; }

    private final RendezVousDAO rendezVous;
    public boolean modifier(long id, long ancienMedecin, long medecin,
                            LocalDateTime debut, LocalDateTime fin, String motif) {
        try {
            RendezVousDAO dao = rendezVous;
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    // Verrouiller les médecins dans un ordre stable, même si l'ancien est inactif.
                    long premier = Math.min(ancienMedecin, medecin);
                    long second = Math.max(ancienMedecin, medecin);
                    for (long m : premier == second ? new long[]{premier} : new long[]{premier, second}) {
                        if (m == medecin) {
                            if (!dao.verrouillerMedecin(cn, m)) throw new IllegalArgumentException("Médecin inactif ou introuvable.");
                        } else {
                            try (PreparedStatement ps = cn.prepareStatement("SELECT id FROM utilisateur WHERE id=? FOR UPDATE")) {
                                ps.setLong(1, m);
                                try (ResultSet rs = ps.executeQuery()) {
                                    if (!rs.next()) throw new IllegalArgumentException("Ancien médecin introuvable.");
                                }
                            }
                        }
                    }
                    try (PreparedStatement ps = cn.prepareStatement("SELECT id_medecin, statut FROM rendez_vous WHERE id_rdv=? FOR UPDATE")) {
                        ps.setLong(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || rs.getLong(1) != ancienMedecin ||
                                    !("PLANIFIE".equals(rs.getString(2)) || "CONFIRME".equals(rs.getString(2)))) {
                                cn.rollback(); return false;
                            }
                        }
                    }
                    if (IndisponibiliteDAO.existe(cn, medecin, debut, fin))
                        throw new IllegalArgumentException("Le médecin est indisponible sur ce créneau.");
                    if (dao.existeChevauchement(cn, medecin, debut, fin, id))
                        throw new IllegalArgumentException("Ce créneau est déjà occupé.");
                    try (PreparedStatement ps = cn.prepareStatement("UPDATE rendez_vous SET id_medecin=?, debut=?, fin=?, motif=? WHERE id_rdv=?")) {
                        ps.setLong(1, medecin); ps.setTimestamp(2, Timestamp.valueOf(debut));
                        ps.setTimestamp(3, Timestamp.valueOf(fin)); ps.setString(4, motif); ps.setLong(5, id);
                        ps.executeUpdate();
                    }
                    cn.commit(); return true;
                } catch (SQLException | RuntimeException e) {
                    try { cn.rollback(); } catch (SQLException r) { e.addSuppressed(r); }
                    throw e;
                }
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }
}
