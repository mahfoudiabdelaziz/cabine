package ma.emsi.cabinet.repository.mysql.ordonnance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.ordonnance.Ordonnance;
import ma.emsi.cabinet.model.entity.ordonnance.OrdonnanceMedicament;
import ma.emsi.cabinet.repository.api.ordonnance.OrdonnanceRepository;

/**
 * Implémentation JDBC des ordonnances (tables {@code ordonnances} et {@code ordonnance_medicaments}).
 * L'en-tête et les lignes sont écrits avec la même connexion : appelée dans {@code TransactionManager.executer},
 * l'enregistrement est tout ou rien.
 */
public class MySqlOrdonnanceRepository implements OrdonnanceRepository {

    private static final String SELECT_ORDONNANCE = """
            SELECT o.id_ordonnance, o.numero, o.id_consultation, o.id_patient, o.id_medecin, o.date_emission,
                   o.remarques, CONCAT_WS(' ', p.prenom, p.nom) AS nom_patient, u.nom_complet AS nom_medecin
            FROM ordonnances o
            JOIN patients p ON p.id_patient = o.id_patient
            JOIN utilisateur u ON u.id = o.id_medecin
            """;

    private static final String SELECT_LIGNES = """
            SELECT l.id_ligne, l.posologie, l.duree_jours, l.quantite,
                   m.id_medicament, m.nom, m.forme, m.dosage, m.actif
            FROM ordonnance_medicaments l
            JOIN medicaments m ON m.id_medicament = l.id_medicament
            WHERE l.id_ordonnance = ?
            ORDER BY l.id_ligne
            """;

    private final DbConnection db;

    public MySqlOrdonnanceRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public void save(Ordonnance o) {
        String sqlOrdonnance = "INSERT INTO ordonnances (numero, id_consultation, id_patient, id_medecin, "
                + "date_emission, remarques) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlLigne = "INSERT INTO ordonnance_medicaments (id_ordonnance, id_medicament, posologie, "
                + "duree_jours, quantite) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(sqlOrdonnance, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, o.getNumero());
                ps.setLong(2, o.getIdConsultation());
                ps.setLong(3, o.getIdPatient());
                ps.setLong(4, o.getIdMedecin());
                ps.setDate(5, Date.valueOf(o.getDateEmission()));
                ps.setString(6, o.getRemarques());
                ps.executeUpdate();
                try (ResultSet cles = ps.getGeneratedKeys()) {
                    if (!cles.next()) {
                        throw new RepositoryException("MySQL n'a retourné aucun identifiant d'ordonnance", null);
                    }
                    o.setId(cles.getLong(1));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sqlLigne, Statement.RETURN_GENERATED_KEYS)) {
                for (OrdonnanceMedicament ligne : o.getLignes()) {
                    ps.setLong(1, o.getId());
                    ps.setLong(2, ligne.getMedicament().getId());
                    ps.setString(3, ligne.getPosologie());
                    ps.setInt(4, ligne.getDureeJours());
                    ps.setInt(5, ligne.getQuantite());
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        if (cles.next()) {
                            ligne.setId(cles.getLong(1));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Enregistrement de l'ordonnance impossible", e);
        }
    }

    @Override
    public Optional<Ordonnance> findById(long id) {
        return chercher(SELECT_ORDONNANCE + " WHERE o.id_ordonnance = ?", id).stream().findFirst();
    }

    @Override
    public List<Ordonnance> findByMedecin(long idMedecin) {
        return chercher(SELECT_ORDONNANCE + " WHERE o.id_medecin = ? ORDER BY o.date_emission DESC, o.id_ordonnance DESC",
                idMedecin);
    }

    @Override
    public List<Ordonnance> findByConsultation(long idConsultation) {
        return chercher(SELECT_ORDONNANCE + " WHERE o.id_consultation = ? ORDER BY o.id_ordonnance", idConsultation);
    }

    private List<Ordonnance> chercher(String sql, long parametre) {
        try (Connection c = db.getConnection()) {
            List<Ordonnance> liste = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, parametre);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(map(rs));
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(SELECT_LIGNES)) {
                for (Ordonnance o : liste) {
                    ps.setLong(1, o.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            OrdonnanceMedicament ligne = new OrdonnanceMedicament(MySqlMedicamentRepository.map(rs),
                                    rs.getString("posologie"), rs.getInt("duree_jours"), rs.getInt("quantite"));
                            ligne.setId(rs.getLong("id_ligne"));
                            o.ajouterLigne(ligne);
                        }
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des ordonnances impossible", e);
        }
    }

    private static Ordonnance map(ResultSet rs) throws SQLException {
        Ordonnance o = new Ordonnance();
        o.setId(rs.getLong("id_ordonnance"));
        o.setNumero(rs.getString("numero"));
        o.setIdConsultation(rs.getLong("id_consultation"));
        o.setIdPatient(rs.getLong("id_patient"));
        o.setIdMedecin(rs.getLong("id_medecin"));
        o.setDateEmission(rs.getDate("date_emission").toLocalDate());
        o.setRemarques(rs.getString("remarques"));
        o.setNomPatient(rs.getString("nom_patient"));
        o.setNomMedecin(rs.getString("nom_medecin"));
        return o;
    }
}
