package ma.emsi.cabinet.repository.mysql.consultation;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.model.entity.consultation.Intervention;
import ma.emsi.cabinet.model.enums.StatutConsultation;

/**
 * ORM manuel du module Consultations : transforme une ligne du ResultSet en objet Java.
 * Gardé dans le package du module (et non dans le RowMappers commun) pour que chaque module
 * modifie ses propres fichiers : moins de conflits Git entre les branches.
 */
final class ConsultationRowMappers {

    private ConsultationRowMappers() {
    }

    static Acte acte(ResultSet rs) throws SQLException {
        return new Acte(rs.getLong("id"), rs.getString("libelle"), rs.getString("categorie"),
                rs.getBigDecimal("prix_base"), rs.getBoolean("localise"), rs.getBoolean("actif"));
    }

    static Consultation consultation(ResultSet rs) throws SQLException {
        Consultation c = new Consultation();
        c.setId(rs.getLong("id"));
        c.setDossierId(rs.getLong("dossier_id"));
        c.setMedecinId(rs.getLong("medecin_id"));
        long rdv = rs.getLong("rdv_id");
        c.setRdvId(rs.wasNull() ? null : rdv);
        c.setDateConsultation(dateHeure(rs.getTimestamp("date_consultation")));
        c.setObservation(rs.getString("observation"));
        c.setStatut(StatutConsultation.valueOf(rs.getString("statut")));
        c.setDateValidation(dateHeure(rs.getTimestamp("date_validation")));
        return c;
    }

    static Intervention intervention(ResultSet rs) throws SQLException {
        return new Intervention(rs.getLong("id"), rs.getLong("consultation_id"), rs.getLong("acte_id"),
                rs.getString("libelle_acte_snapshot"), rs.getString("dent"),
                rs.getInt("quantite"), rs.getBigDecimal("prix_unitaire"));
    }

    static LocalDateTime dateHeure(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }

    static Timestamp timestamp(LocalDateTime dt) {
        return dt == null ? null : Timestamp.valueOf(dt);
    }
}
