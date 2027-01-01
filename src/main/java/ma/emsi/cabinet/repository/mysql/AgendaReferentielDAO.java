package ma.emsi.cabinet.repository.mysql;

import ma.emsi.cabinet.repository.api.IAgendaReferentielRepository;

import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.config.DbConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AgendaReferentielDAO
        implements IAgendaReferentielRepository {
    private final DbConnection db;
    public AgendaReferentielDAO(DbConnection db) { this.db = db; }


    // Contrat du module Patient DentalPro : patients(id_patient BIGINT).
    // LISTER LES PATIENTS

    @Override
    public List<PersonneOptionDTO> listerPatients() {
        try {
            List<PersonneOptionDTO> patients =
                    new ArrayList<>();

            String sql = """
                    SELECT id_patient, TRIM(CONCAT_WS(' ', NULLIF(TRIM(prenom), ''), nom)) AS nom_complet
                    FROM patients
                    ORDER BY nom, prenom
                    """;

            try (Connection cn = db.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    patients.add(new PersonneOptionDTO(
                            rs.getLong("id_patient"),
                            rs.getString("nom_complet")
                    ));
                }
            }

            return patients;
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

    // LISTER LES MEDECINS ACTIFS

    @Override
    public List<PersonneOptionDTO> listerMedecins() {
        try {
            List<PersonneOptionDTO> medecins =
                    new ArrayList<>();

            String sql = """
                    SELECT id AS id_medecin, nom_complet
                    FROM utilisateur
                    WHERE actif = 1 AND role = 'MEDECIN'
                    ORDER BY nom_complet
                    """;

            try (Connection cn = db.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    medecins.add(new PersonneOptionDTO(
                            rs.getLong("id_medecin"),
                            rs.getString("nom_complet")
                    ));
                }
            }

            return medecins;
        } catch (SQLException e) {
            throw new ma.emsi.cabinet.exception.RepositoryException("Erreur d’accès aux données Agenda.", e);
        }
    }

}
