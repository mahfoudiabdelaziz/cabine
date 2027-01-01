package ma.emsi.cabinet.repository.mysql.consultation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvInfoDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.repository.api.consultation.ConsultationLookupRepo;
import ma.emsi.cabinet.repository.jdbc.JdbcUtil;
import ma.emsi.cabinet.repository.mysql.FileAttenteJdbc;

/**
 * Lecture des tables des autres modules, avec leurs vrais noms :
 * <ul>
 *   <li>socle (Abdelaziz) : utilisateur(id, nom_complet, role, actif)</li>
 *   <li>Patients : patients(id_patient, nom, prenom), dossiers_medicaux(id_dossier, numero_dossier, id_patient)</li>
 *   <li>Rendez-vous (Souhaila) : rendez_vous(id_rdv, id_patient, id_medecin, debut, statut)</li>
 * </ul>
 * Le seul UPDATE fait ici est le changement de statut du RDV, prévu par le cycle de vie commun
 * (ARRIVE -> EN_COURS -> TERMINE).
 */
public class ConsultationLookupRepoImpl implements ConsultationLookupRepo {

    private final Connection connection;

    public ConsultationLookupRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<DossierOptionDto> findDossiers() {
        String sql = """
                SELECT d.id_dossier, d.numero_dossier, TRIM(CONCAT(p.nom, ' ', COALESCE(p.prenom, ''))) AS patient
                FROM dossiers_medicaux d JOIN patients p ON p.id_patient = d.id_patient
                ORDER BY p.nom, p.prenom
                """;
        List<DossierOptionDto> liste = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new DossierOptionDto(rs.getLong("id_dossier"), rs.getString("numero_dossier"),
                        rs.getString("patient")));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des dossiers patients impossible", e);
        }
    }

    @Override
    public boolean dossierExists(Long dossierId) {
        return compter("SELECT COUNT(*) FROM dossiers_medicaux WHERE id_dossier = ?", dossierId) > 0;
    }

    @Override
    public boolean isMedecinActif(Long utilisateurId) {
        return compter("SELECT COUNT(*) FROM utilisateur WHERE id = ? AND role = 'MEDECIN' AND actif = TRUE",
                utilisateurId) > 0;
    }

    @Override
    public Map<Long, String> nomsMedecins() {
        Map<Long, String> noms = new HashMap<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection,
                "SELECT id, nom_complet FROM utilisateur WHERE role = 'MEDECIN'", false);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                noms.put(rs.getLong("id"), rs.getString("nom_complet"));
            }
            return noms;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des médecins impossible", e);
        }
    }

    @Override
    public List<RdvOptionDto> findRdvDisponibles(Long dossierId, Long medecinId) {
        String sql = """
                SELECT r.id_rdv, r.debut, r.statut
                FROM rendez_vous r JOIN dossiers_medicaux d ON d.id_patient = r.id_patient
                WHERE d.id_dossier = ? AND r.id_medecin = ?
                  AND (r.statut='EN_COURS' OR (r.statut='ARRIVE' AND r.heure_arrivee BETWEEN CURRENT_DATE() AND NOW()))
                  AND NOT EXISTS (SELECT 1 FROM consultation c WHERE c.rdv_id = r.id_rdv)
                ORDER BY r.debut
                """;
        List<RdvOptionDto> liste = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, dossierId, medecinId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new RdvOptionDto(rs.getLong("id_rdv"),
                        ConsultationRowMappers.dateHeure(rs.getTimestamp("debut")), rs.getString("statut")));
            }
            return liste;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture des rendez-vous impossible", e);
        }
    }

    @Override
    public RdvInfoDto findRdvPourMiseAJour(Long rdvId) {
        // Même ordre de verrouillage que dans la salle, y compris depuis « Nouvelle consultation ».
        Long medecin = medecinDuRdv(rdvId);
        if (medecin == null) return null;
        try {
            if (!FileAttenteJdbc.verrouillerMedecin(connection, medecin)) return null;
        } catch (SQLException e) {
            throw new RepositoryException("Vérification du médecin impossible", e);
        }
        // FOR UPDATE : deux postes ne peuvent pas lier le même RDV au même instant
        String sql = """
                SELECT r.id_rdv, d.id_dossier, r.id_medecin, r.statut
                FROM rendez_vous r LEFT JOIN dossiers_medicaux d ON d.id_patient = r.id_patient
                WHERE r.id_rdv = ? AND r.id_medecin = ? FOR UPDATE
                """;
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, rdvId, medecin);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            long dossier = rs.getLong("id_dossier");
            Long dossierId = rs.wasNull() ? null : dossier;
            return new RdvInfoDto(rs.getLong("id_rdv"), dossierId, rs.getLong("id_medecin"), rs.getString("statut"));
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du rendez-vous impossible", e);
        }
    }

    private Long medecinDuRdv(Long rdvId) {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection,
                "SELECT id_medecin FROM rendez_vous WHERE id_rdv = ?", false, rdvId);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : null;
        } catch (SQLException e) {
            throw new RepositoryException("Lecture du médecin impossible", e);
        }
    }

    @Override
    public boolean changerStatutRdv(Long rdvId, String statutAttendu, String nouveauStatut) {
        if ("ARRIVE".equals(statutAttendu) && "EN_COURS".equals(nouveauStatut)) {
            Long medecin = medecinDuRdv(rdvId);
            try {
                return medecin != null && FileAttenteJdbc.demarrer(connection, medecin, rdvId);
            } catch (SQLException e) {
                throw new RepositoryException("Prise en charge impossible", e);
            }
        }
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection,
                "UPDATE rendez_vous SET statut = ? WHERE id_rdv = ? AND statut = ?", false,
                nouveauStatut, rdvId, statutAttendu)) {
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Mise à jour du rendez-vous impossible", e);
        }
    }

    private long compter(String sql, Object... parametres) {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RepositoryException("Requête de vérification impossible", e);
        }
    }
}
