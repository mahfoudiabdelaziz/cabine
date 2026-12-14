package ma.emsi.cabinet.repository.mysql.facturation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable.ActeFacturable;
import ma.emsi.cabinet.repository.api.facturation.ConsultationFacturableRepository;

/**
 * Lit les consultations du module de Marouan : {@code consultation} (statut, médecin), reliée au patient par
 * {@code dossiers_medicaux}, et ses actes dans {@code intervention} (libellé copié, quantité, prix unitaire).
 * À activer dans application.properties après l'intégration de ce module.
 */
public class MySqlConsultationFacturableRepository implements ConsultationFacturableRepository {

    private static final String SELECT = """
            SELECT c.id, c.date_consultation, c.statut, d.id_patient,
                   CONCAT_WS(' ', p.prenom, p.nom) AS nom_patient, u.nom_complet AS nom_medecin
            FROM consultation c
            JOIN dossiers_medicaux d ON d.id_dossier = c.dossier_id
            JOIN patients p ON p.id_patient = d.id_patient
            JOIN utilisateur u ON u.id = c.medecin_id
            """;

    private static final String ACTES = """
            SELECT libelle_acte_snapshot, quantite, prix_unitaire
            FROM intervention WHERE consultation_id = ? ORDER BY id
            """;

    private final DbConnection db;

    public MySqlConsultationFacturableRepository(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<ConsultationFacturable> findById(long idConsultation) {
        return chercher(SELECT + " WHERE c.id = ?", idConsultation).stream().findFirst();
    }

    @Override
    public List<ConsultationFacturable> findCloturees() {
        return chercher(SELECT + " WHERE c.statut = ? ORDER BY c.date_consultation DESC LIMIT 200", null);
    }

    private List<ConsultationFacturable> chercher(String sql, Long idConsultation) {
        try (Connection c = db.getConnection()) {
            List<long[]> cles = new ArrayList<>();
            List<Object[]> entetes = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                if (idConsultation != null) {
                    ps.setLong(1, idConsultation);
                } else {
                    ps.setString(1, ConsultationFacturable.STATUT_CLOTUREE);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        cles.add(new long[] {rs.getLong("id"), rs.getLong("id_patient")});
                        entetes.add(new Object[] {rs.getString("nom_patient"), rs.getString("nom_medecin"),
                                rs.getTimestamp("date_consultation").toLocalDateTime(), rs.getString("statut")});
                    }
                }
            }
            List<ConsultationFacturable> liste = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(ACTES)) {
                for (int i = 0; i < cles.size(); i++) {
                    ps.setLong(1, cles.get(i)[0]);
                    List<ActeFacturable> actes = new ArrayList<>();
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            actes.add(new ActeFacturable(rs.getString("libelle_acte_snapshot"), rs.getInt("quantite"),
                                    rs.getBigDecimal("prix_unitaire")));
                        }
                    }
                    Object[] e = entetes.get(i);
                    liste.add(new ConsultationFacturable(cles.get(i)[0], cles.get(i)[1], (String) e[0], (String) e[1],
                            (java.time.LocalDateTime) e[2], (String) e[3], List.copyOf(actes)));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des consultations à facturer impossible", e);
        }
    }
}
