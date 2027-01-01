package ma.emsi.cabinet.view.agenda;

import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import java.util.List;
import java.util.Objects;

/** Accès en lecture seule aux dossiers du module Patients. */
public final class AgendaPatientBridge {
    private final PatientController patients;
    private final SessionService session;

    public AgendaPatientBridge(PatientController patients, SessionService session) {
        this.patients = Objects.requireNonNull(patients);
        this.session = Objects.requireNonNull(session);
    }

    public List<PersonneOptionDTO> rechercher(String nom) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        return patients.findByNomLike(nom == null ? "" : nom.trim()).stream()
                .map(p -> new PersonneOptionDTO(p.id(), p.nomComplet())).toList();
    }
}
