package ma.emsi.cabinet.repository.mysql.dentaire;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDentPatient;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.EtatFacePatient;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.repository.api.dentaire.SchemaDentaireRepository;

/** JDBC des tables dents_patient et faces_dent (Abdelaziz). Écriture en « upsert » : une ligne par dent ou par face. */
public class MySqlSchemaDentaireRepository implements SchemaDentaireRepository {

    private static final String DENTS = """
            SELECT d.id_patient, d.dent, d.etat, d.remarque, d.maj_le, d.id_medecin, u.nom_complet
            FROM dents_patient d JOIN utilisateur u ON u.id = d.id_medecin
            WHERE d.id_patient = ? ORDER BY d.dent
            """;
    private static final String FACES = """
            SELECT f.id_patient, f.dent, f.face, f.etat, f.remarque, f.constate_le, f.id_medecin, u.nom_complet
            FROM faces_dent f JOIN utilisateur u ON u.id = f.id_medecin
            WHERE f.id_patient = ? ORDER BY f.dent, f.face
            """;
    private static final String ENREGISTRER_DENT = """
            INSERT INTO dents_patient (id_patient, dent, etat, remarque, maj_le, id_medecin) VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE etat = VALUES(etat), remarque = VALUES(remarque), maj_le = VALUES(maj_le),
                                    id_medecin = VALUES(id_medecin)
            """;
    private static final String ENREGISTRER_FACE = """
            INSERT INTO faces_dent (id_patient, dent, face, etat, remarque, constate_le, id_medecin)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE etat = VALUES(etat), remarque = VALUES(remarque),
                                    constate_le = VALUES(constate_le), id_medecin = VALUES(id_medecin)
            """;

    private final DbConnection db;

    public MySqlSchemaDentaireRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public List<EtatDentPatient> etatsDents(long idPatient) {
        List<EtatDentPatient> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(DENTS)) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new EtatDentPatient(rs.getLong(1), rs.getInt(2), EtatDent.valueOf(rs.getString(3)),
                            rs.getString(4), rs.getTimestamp(5).toLocalDateTime(), rs.getLong(6), rs.getString(7)));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture de l'état des dents impossible", e);
        }
    }

    @Override
    public List<EtatFacePatient> etatsFaces(long idPatient) {
        List<EtatFacePatient> liste = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(FACES)) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new EtatFacePatient(rs.getLong(1), rs.getInt(2), Face.valueOf(rs.getString(3)),
                            EtatFace.valueOf(rs.getString(4)), rs.getString(5), rs.getTimestamp(6).toLocalDateTime(),
                            rs.getLong(7), rs.getString(8)));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des faces des dents impossible", e);
        }
    }

    @Override
    public void enregistrerEtatDent(EtatDentPatient e) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(ENREGISTRER_DENT)) {
            ps.setLong(1, e.idPatient());
            ps.setInt(2, e.dent());
            ps.setString(3, e.etat().name());
            ps.setString(4, e.remarque());
            ps.setTimestamp(5, Timestamp.valueOf(e.majLe()));
            ps.setLong(6, e.idMedecin());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("Enregistrement de l'état de la dent impossible", ex);
        }
    }

    @Override
    public void enregistrerEtatFace(EtatFacePatient e) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(ENREGISTRER_FACE)) {
            ps.setLong(1, e.idPatient());
            ps.setInt(2, e.dent());
            ps.setString(3, e.face().name());
            ps.setString(4, e.etat().name());
            ps.setString(5, e.remarque());
            ps.setTimestamp(6, Timestamp.valueOf(e.constateLe()));
            ps.setLong(7, e.idMedecin());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("Enregistrement de la face impossible", ex);
        }
    }

    @Override
    public int effacerFaces(long idPatient, int dent) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM faces_dent WHERE id_patient = ? AND dent = ?")) {
            ps.setLong(1, idPatient);
            ps.setInt(2, dent);
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw new RepositoryException("Effacement des faces de la dent impossible", ex);
        }
    }
}
