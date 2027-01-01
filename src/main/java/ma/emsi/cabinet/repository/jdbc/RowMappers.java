package ma.emsi.cabinet.repository.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import ma.emsi.cabinet.model.entity.patient.Antecedent;
import ma.emsi.cabinet.model.entity.patient.DossierMedical;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.model.enums.*;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet métier.
 * Les futurs mappings Consultation, RendezVous et autres entités seront ajoutés ici.
 *
 * <p>Repris de DentalPro. Les mappers des comptes (rôles, utilisateurs, staff) ne sont pas repris :
 * les utilisateurs sont gérés par le socle du projet (MySqlUtilisateurRepository).</p>
 */
public final class RowMappers {

    private RowMappers() {
    }

    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        var patient = new Patient();
        patient.setIdPatient(resultSet.getLong("id_patient"));
        patient.setNom(resultSet.getString("nom"));
        patient.setPrenom(resultSet.getString("prenom"));

        var age = resultSet.getObject("age", Integer.class);
        patient.setAge(age);
        var naissance = resultSet.getDate("date_naissance");
        patient.setDateNaissance(naissance == null ? null : naissance.toLocalDate());

        var sexe = resultSet.getString("sexe");
        patient.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
        patient.setCin(resultSet.getString("cin"));
        patient.setTelephone(resultSet.getString("telephone"));
        patient.setEmail(resultSet.getString("email"));
        patient.setAdresse(resultSet.getString("adresse"));
        patient.setProfession(resultSet.getString("profession"));

        var groupeSanguin = resultSet.getString("groupe_sanguin");
        patient.setGroupeSanguin(groupeSanguin == null
                ? GroupeSanguin.INCONNU
                : GroupeSanguin.valueOf(groupeSanguin));
        patient.setMutuelle(resultSet.getString("mutuelle"));
        patient.setNumeroAssurance(resultSet.getString("numero_assurance"));
        patient.setContactUrgenceNom(resultSet.getString("contact_urgence_nom"));
        patient.setContactUrgenceTelephone(resultSet.getString("contact_urgence_telephone"));
        return patient;
    }

    public static Antecedent toAntecedent(ResultSet resultSet) throws SQLException {
        return Antecedent.builder()
                .idAntecedent(resultSet.getLong("id_antecedent"))
                .code(resultSet.getString("code"))
                .type(TypeAntecedent.valueOf(resultSet.getString("type")))
                .libelle(resultSet.getString("libelle"))
                .description(resultSet.getString("description"))
                .priorite(PrioriteAntecedent.valueOf(resultSet.getString("priorite")))
                .actif(resultSet.getBoolean("actif"))
                .build();
    }

    public static DossierMedical toDossierMedical(
            ResultSet resultSet,
            Patient patient
    ) throws SQLException {
        var medecinId = resultSet.getObject("id_medecin_createur", Long.class);
        Utilisateur medecin = null;
        if (medecinId != null) {               // référence vers utilisateur(id) du socle
            medecin = new Utilisateur();
            medecin.setId(medecinId);
        }

        var dossier = new DossierMedical();
        dossier.setIdDossier(resultSet.getLong("id_dossier"));
        dossier.setNumeroDossier(resultSet.getString("numero_dossier"));
        dossier.setPatientProprietaire(patient);
        dossier.setMedecinCreateur(medecin);
        dossier.setDateCreation(resultSet.getTimestamp("date_creation").toLocalDateTime());
        dossier.setDateDerniereMiseAJour(
                resultSet.getTimestamp("date_derniere_mise_a_jour").toLocalDateTime());
        return dossier;
    }
}
