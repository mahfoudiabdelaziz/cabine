package ma.emsi.cabinet.repository.mysql;

import ma.emsi.cabinet.repository.api.IRendezVousRepository;

import ma.emsi.cabinet.model.entity.RendezVous;
import ma.emsi.cabinet.config.DbConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RendezVousDAO implements IRendezVousRepository {
    private final DbConnection db;
    public RendezVousDAO(DbConnection db) { this.db = db; }


    // 1. AJOUTER UN RENDEZ-VOUS (appel autonome)
    @Override
    public void ajouter(RendezVous rdv) {
        try {
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    if (!verrouillerMedecin(cn, rdv.getIdMedecin()))
                        throw new IllegalArgumentException("Médecin inexistant ou inactif.");
                    if (IndisponibiliteDAO.existe(cn, rdv.getIdMedecin(), rdv.getDebut(), rdv.getFin()))
                        throw new IllegalArgumentException("Médecin indisponible sur ce créneau.");
                    if (existeChevauchement(cn, rdv.getIdMedecin(), rdv.getDebut(), rdv.getFin(), 0))
                        throw new IllegalArgumentException("Ce créneau est déjà occupé.");
                    ajouter(cn, rdv);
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

    // 2. AFFICHER TOUS LES RENDEZ-VOUS
    @Override
    public List<RendezVous> afficherTous() {
        try {
            List<RendezVous> liste = new ArrayList<>();

            String sql = "SELECT * FROM rendez_vous " +
                    "ORDER BY debut ASC";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    liste.add(mapperRendezVous(rs));
                }
            }

            return liste;
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // 3. CONFIRMER UN RENDEZ-VOUS
    @Override
    public boolean confirmer(long idRdv) {
        try {
            String sql = "UPDATE rendez_vous " +
                    "SET statut = 'CONFIRME' " +
                    "WHERE id_rdv = ? AND statut = 'PLANIFIE'";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql)) {

                ps.setLong(1, idRdv);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // 4. ANNULER UN RENDEZ-VOUS
    @Override
    public boolean annuler(long idRdv) {
        try {
            String sql = "UPDATE rendez_vous " +
                    "SET statut = 'ANNULE' " +
                    "WHERE id_rdv = ? " +
                    "AND statut IN ('PLANIFIE', 'CONFIRME')";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql)) {

                ps.setLong(1, idRdv);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // 5. DEPLACER UN RENDEZ-VOUS (appel autonome)
    @Override
    public boolean deplacer(long idRdv, LocalDateTime debut, LocalDateTime fin) {
        try {
            if (debut == null || fin == null || !fin.isAfter(debut))
                throw new IllegalArgumentException("La fin doit être après le début.");
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    long medecin = trouverIdMedecin(cn, idRdv);
                    if (!verrouillerMedecin(cn, medecin))
                        throw new IllegalArgumentException("Médecin inexistant ou inactif.");
                    if (IndisponibiliteDAO.existe(cn, medecin, debut, fin))
                        throw new IllegalArgumentException("Médecin indisponible sur ce créneau.");
                    if (existeChevauchement(cn, medecin, debut, fin, idRdv))
                        throw new IllegalArgumentException("Ce créneau est déjà occupé.");
                    boolean ok = deplacer(cn, idRdv, medecin, debut, fin);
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

    // 6. VERIFIER LES CHEVAUCHEMENTS
    @Override
    public boolean existeChevauchement(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            long idExclu) {
        try {
            String sql = "SELECT 1 FROM rendez_vous " +
                    "WHERE id_medecin = ? " +
                    "AND id_rdv <> ? " +
                    "AND statut IN ('PLANIFIE', 'CONFIRME', " +
                    "'ARRIVE', 'EN_COURS') " +
                    "AND debut < ? AND fin > ? LIMIT 1";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql)) {

                try (PreparedStatement medecin = connexion.prepareStatement(
                        "SELECT 1 FROM utilisateur WHERE id=? AND actif=TRUE AND role='MEDECIN'")) {
                    medecin.setLong(1, idMedecin);
                    try (ResultSet rs = medecin.executeQuery()) { if (!rs.next()) return true; }
                }
                if (IndisponibiliteDAO.existe(connexion, idMedecin, debut, fin)) return true;
                ps.setLong(1, idMedecin);
                ps.setLong(2, idExclu);
                ps.setTimestamp(3, Timestamp.valueOf(fin));
                ps.setTimestamp(4, Timestamp.valueOf(debut));

                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // =====================================
    // TRANSACTIONS
    // =====================================

    // 7. VERROUILLER LE MEDECIN
    boolean verrouillerMedecin(
            Connection connexion,
            long idMedecin) throws SQLException {

        // Le verrou porte directement sur le compte médecin commun.
        try (PreparedStatement ps = connexion.prepareStatement(
                "SELECT actif, role FROM utilisateur WHERE id=? FOR UPDATE")) {
            ps.setLong(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean("actif") && "MEDECIN".equals(rs.getString("role"));
            }
        }
    }

    // 8. CHEVAUCHEMENT AVEC TRANSACTION
    boolean existeChevauchement(
            Connection connexion,
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            long idExclu) throws SQLException {

        if (IndisponibiliteDAO.existe(connexion, idMedecin, debut, fin)) return true;

        String sql = "SELECT 1 FROM rendez_vous " +
                "WHERE id_medecin = ? " +
                "AND id_rdv <> ? " +
                "AND statut IN ('PLANIFIE', 'CONFIRME', " +
                "'ARRIVE', 'EN_COURS') " +
                "AND debut < ? AND fin > ? " +
                "LIMIT 1 FOR UPDATE";

        try (PreparedStatement ps =
                     connexion.prepareStatement(sql)) {

            ps.setLong(1, idMedecin);
            ps.setLong(2, idExclu);
            ps.setTimestamp(3, Timestamp.valueOf(fin));
            ps.setTimestamp(4, Timestamp.valueOf(debut));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 9. AJOUTER AVEC TRANSACTION
    void ajouter(
            Connection connexion,
            RendezVous rdv) throws SQLException {

        if (!verrouillerMedecin(connexion, rdv.getIdMedecin())
                || IndisponibiliteDAO.existe(connexion, rdv.getIdMedecin(), rdv.getDebut(), rdv.getFin())) {
            throw new IllegalArgumentException("Médecin indisponible sur ce créneau.");
        }
        String sql = "INSERT INTO rendez_vous " +
                "(id_patient, id_medecin, debut, fin, motif) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps =
                     connexion.prepareStatement(sql)) {

            ps.setLong(1, rdv.getIdPatient());
            ps.setLong(2, rdv.getIdMedecin());
            ps.setTimestamp(3,
                    Timestamp.valueOf(rdv.getDebut()));
            ps.setTimestamp(4,
                    Timestamp.valueOf(rdv.getFin()));
            ps.setString(5, rdv.getMotif());

            ps.executeUpdate();
        }
    }

    // 10. TROUVER LE MEDECIN DU RDV
    long trouverIdMedecin(
            Connection connexion,
            long idRdv) throws SQLException {

        String sql = "SELECT id_medecin FROM rendez_vous " +
                "WHERE id_rdv = ?";

        try (PreparedStatement ps =
                     connexion.prepareStatement(sql)) {

            ps.setLong(1, idRdv);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getLong("id_medecin");
                }

                throw new IllegalArgumentException(
                        "Rendez-vous introuvable");
            }
        }
    }

    // 11. DEPLACER AVEC TRANSACTION
    boolean deplacer(
            Connection connexion,
            long idRdv,
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin) throws SQLException {

        if (!verrouillerMedecin(connexion, idMedecin)
                || IndisponibiliteDAO.existe(connexion, idMedecin, debut, fin)) return false;
        String sql = "UPDATE rendez_vous " +
                "SET debut = ?, fin = ? " +
                "WHERE id_rdv = ? AND id_medecin = ? " +
                "AND statut IN ('PLANIFIE', 'CONFIRME')";

        try (PreparedStatement ps =
                     connexion.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setLong(3, idRdv);
            ps.setLong(4, idMedecin);

            return ps.executeUpdate() > 0;
        }
    }

    // =====================================
    // FILE D'ATTENTE
    // =====================================

    // 12. ENREGISTRER L'ARRIVEE
    @Override
    public boolean enregistrerArrivee(long idRdv) {
        try {
            try (Connection cn = db.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    long medecin = trouverIdMedecin(cn, idRdv);
                    if (!verrouillerMedecin(cn, medecin)) {
                        cn.rollback(); return false;
                    }
                    // Même verrou médecin que le début de consultation et les indisponibilités.
                    String sql = """
                            UPDATE rendez_vous SET statut='ARRIVE', heure_arrivee=NOW()
                            WHERE id_rdv=? AND id_medecin=?
                              AND statut IN ('PLANIFIE','CONFIRME')
                              AND debut >= CURRENT_DATE()
                              AND debut < CURRENT_DATE() + INTERVAL 1 DAY
                              AND NOT EXISTS (
                                SELECT 1 FROM indisponibilite_medecin i
                                WHERE i.id_medecin=rendez_vous.id_medecin
                                  AND i.debut < rendez_vous.fin AND i.fin > rendez_vous.debut
                              )
                            """;
                    boolean ok;
                    try (PreparedStatement ps = cn.prepareStatement(sql)) {
                        ps.setLong(1, idRdv); ps.setLong(2, medecin);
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

    // 13. AFFICHER LA FILE D'ATTENTE
    @Override
    public List<RendezVous> afficherFileAttente() {
        try {
            List<RendezVous> liste = new ArrayList<>();

            String sql = "SELECT * FROM rendez_vous " +
                    "WHERE statut = 'ARRIVE' " +
                    "ORDER BY heure_arrivee ASC, id_rdv ASC";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    liste.add(mapperRendezVous(rs));
                }
            }

            return liste;
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // 14. COMMENCER UNE CONSULTATION
    @Override
    public boolean commencerConsultation(long idRdv, long medecinConnecte) {
        try {
            try (Connection connexion = db.getConnection()) {

                connexion.setAutoCommit(false);

                try {
                    long idMedecin = trouverIdMedecin(connexion, idRdv);
                    if (idMedecin != medecinConnecte) { connexion.rollback(); return false; }

                    // Verrouiller le médecin pendant la transaction
                    if (!verrouillerMedecin(connexion, idMedecin)) {
                        connexion.rollback();
                        return false;
                    }

                    // Vérifier si le médecin est déjà occupé
                    String verification = "SELECT 1 FROM rendez_vous " +
                            "WHERE id_medecin = ? " +
                            "AND statut = 'EN_COURS' LIMIT 1 FOR UPDATE";

                    try (PreparedStatement ps =
                                 connexion.prepareStatement(verification)) {

                        ps.setLong(1, idMedecin);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                connexion.rollback();
                                return false;
                            }
                        }
                    }

                    // FIFO par médecin, contrôlé dans la transaction et non seulement dans l'interface.
                    String premier = "SELECT id_rdv FROM rendez_vous " +
                            "WHERE id_medecin=? AND statut='ARRIVE' " +
                            "ORDER BY heure_arrivee ASC, id_rdv ASC LIMIT 1 FOR UPDATE";
                    try (PreparedStatement ps = connexion.prepareStatement(premier)) {
                        ps.setLong(1, idMedecin);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || rs.getLong(1) != idRdv) {
                                connexion.rollback(); return false;
                            }
                        }
                    }

                    // Commencer uniquement si le patient est arrivé
                    String sql = "UPDATE rendez_vous " +
                            "SET statut = 'EN_COURS' " +
                            "WHERE id_rdv = ? AND id_medecin = ? " +
                            "AND statut = 'ARRIVE' AND NOT EXISTS (SELECT 1 FROM indisponibilite_medecin i " +
                            "WHERE i.id_medecin=rendez_vous.id_medecin AND " +
                            "((i.debut < rendez_vous.fin AND i.fin > rendez_vous.debut) " +
                            "OR (i.debut <= NOW() AND i.fin > NOW())))";

                    boolean succes;

                    try (PreparedStatement ps =
                                 connexion.prepareStatement(sql)) {

                        ps.setLong(1, idRdv);
                        ps.setLong(2, idMedecin);

                        succes = ps.executeUpdate() > 0;
                    }

                    connexion.commit();
                    return succes;

                } catch (SQLException | RuntimeException e) {
                    try {
                        connexion.rollback();
                    } catch (SQLException erreurRollback) {
                        e.addSuppressed(erreurRollback);
                    }
                    throw e;
                }
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // =====================================
    // MAPPING SQL VERS OBJET JAVA
    // =====================================

    private RendezVous mapperRendezVous(ResultSet rs)
            throws SQLException {

        RendezVous rdv = new RendezVous();

        rdv.setIdRdv(rs.getLong("id_rdv"));
        rdv.setIdPatient(rs.getLong("id_patient"));
        rdv.setIdMedecin(rs.getLong("id_medecin"));

        rdv.setDebut(
                rs.getTimestamp("debut").toLocalDateTime());

        rdv.setFin(
                rs.getTimestamp("fin").toLocalDateTime());

        rdv.setMotif(rs.getString("motif"));
        rdv.setStatut(rs.getString("statut"));

        Timestamp arrivee =
                rs.getTimestamp("heure_arrivee");

        if (arrivee != null) {

            rdv.setHeureArrivee(
                    arrivee.toLocalDateTime());
        }

        return rdv;
    }
    // MARQUER UN PATIENT ABSENT
    @Override
    public boolean marquerAbsent(long idRdv) {
        try {
            String sql = "UPDATE rendez_vous " +
                    "SET statut = 'ABSENT' " +
                    "WHERE id_rdv = ? " +
                    "AND statut IN ('PLANIFIE', 'CONFIRME') " +
                    "AND fin <= NOW()";

            try (Connection connexion = db.getConnection();
                 PreparedStatement ps = connexion.prepareStatement(sql)) {

                ps.setLong(1, idRdv);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // TERMINER UNE CONSULTATION

}
