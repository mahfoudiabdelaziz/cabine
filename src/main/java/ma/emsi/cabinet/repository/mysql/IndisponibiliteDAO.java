package ma.emsi.cabinet.repository.mysql;

import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import ma.emsi.cabinet.config.DbConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class IndisponibiliteDAO {
    private final DbConnection db;
    public IndisponibiliteDAO(DbConnection db, RendezVousDAO rendezVous) { this.db = db; this.rendezVous = rendezVous; }

    private final RendezVousDAO rendezVous;
    // A appeler sous le même verrou médecin que la réservation.
    public static boolean existe(Connection cn, long medecin,
                                 LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = "SELECT 1 FROM indisponibilite_medecin WHERE id_medecin=? "
                   + "AND debut < ? AND fin > ? LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, medecin);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public List<IndisponibiliteDTO> lister() {
        try {
            List<IndisponibiliteDTO> liste = new ArrayList<>();
            String sql = "SELECT id_indisponibilite, id_medecin, debut, fin, motif "
                       + "FROM indisponibilite_medecin ORDER BY debut, id_indisponibilite";
            try (Connection cn = db.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(new IndisponibiliteDTO(rs.getLong(1), rs.getLong(2),
                    rs.getTimestamp(3).toLocalDateTime(), rs.getTimestamp(4).toLocalDateTime(), rs.getString(5)));
            }
            return liste;
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    public void ajouter(IndisponibiliteDTO i) {
        try {
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    if (!rendezVous.verrouillerMedecin(cn, i.idMedecin()))
                        throw new IllegalArgumentException("Médecin inactif ou introuvable.");
                    if (existe(cn, i.idMedecin(), i.debut(), i.fin()))
                        throw new IllegalArgumentException("Une indisponibilité existe déjà sur ce créneau.");
                    // Une consultation déjà en cours ne peut pas être interrompue par ce blocage.
                    String cours = "SELECT 1 FROM rendez_vous WHERE id_medecin=? AND statut='EN_COURS' "
                            + "AND debut < ? AND fin > ? LIMIT 1 FOR UPDATE";
                    try (PreparedStatement ps = cn.prepareStatement(cours)) {
                        ps.setLong(1, i.idMedecin());
                        ps.setTimestamp(2, Timestamp.valueOf(i.fin()));
                        ps.setTimestamp(3, Timestamp.valueOf(i.debut()));
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) throw new IllegalArgumentException("Une consultation est en cours sur cette période.");
                        }
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO indisponibilite_medecin(id_medecin,debut,fin,motif) VALUES(?,?,?,?)")) {
                        ps.setLong(1, i.idMedecin());
                        ps.setTimestamp(2, Timestamp.valueOf(i.debut()));
                        ps.setTimestamp(3, Timestamp.valueOf(i.fin()));
                        ps.setString(4, i.motif());
                        ps.executeUpdate();
                    }
                    cn.commit();
                } catch (SQLException | RuntimeException ex) {
                    try { cn.rollback(); } catch (SQLException r) { ex.addSuppressed(r); }
                    throw ex;
                }
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    public boolean supprimer(IndisponibiliteDTO i) {
        try {
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    // Verrouiller même si le médecin est devenu inactif.
                    try (PreparedStatement ps = cn.prepareStatement("SELECT id FROM utilisateur WHERE id=? FOR UPDATE")) {
                        ps.setLong(1, i.idMedecin());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new IllegalArgumentException("Médecin introuvable.");
                        }
                    }
                    boolean ok;
                    try (PreparedStatement ps = cn.prepareStatement("DELETE FROM indisponibilite_medecin WHERE id_indisponibilite=? AND id_medecin=?")) {
                        ps.setLong(1, i.id()); ps.setLong(2, i.idMedecin());
                        ok = ps.executeUpdate() == 1;
                    }
                    cn.commit(); return ok;
                } catch (SQLException | RuntimeException ex) {
                    try { cn.rollback(); } catch (SQLException r) { ex.addSuppressed(r); }
                    throw ex;
                }
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }
}
