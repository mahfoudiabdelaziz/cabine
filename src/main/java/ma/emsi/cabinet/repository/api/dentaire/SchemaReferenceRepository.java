package ma.emsi.cabinet.repository.api.dentaire;

import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.dentaire.ActeSurDent;
import ma.emsi.cabinet.model.entity.dentaire.PatientDentaire;

/** Lecture des autres modules : patients (module Patient) et actes par dent (module Consultations). */
public interface SchemaReferenceRepository {

    Optional<PatientDentaire> findPatient(long idPatient);

    List<PatientDentaire> rechercherPatients(String texte, int limite);

    /** Actes localisés sur une dent (intervention.dent renseignée), du plus récent au plus ancien. */
    List<ActeSurDent> actesDuPatient(long idPatient);
}
