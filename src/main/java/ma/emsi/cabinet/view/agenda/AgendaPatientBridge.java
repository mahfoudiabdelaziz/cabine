package ma.emsi.cabinet.view.agenda;

import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.view.patient.PatientFormPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Dialog;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;

/** Réutilise le module Patient officiel, sans seconde inscription SQL. */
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

    /** Appeler depuis l'EDT Swing. Le patient créé peut être présélectionné dans le RDV. */
    public Optional<PersonneOptionDTO> nouveauPatient(Component parent) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Ouvrir le formulaire depuis le thread Swing.");
        }
        var utilisateur = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        Long medecinId = utilisateur.role() == Role.MEDECIN ? utilisateur.id() : null;
        var resultat = new AtomicReference<PatientDetailsDto>();
        var dialog = new JDialog(parent == null ? null : SwingUtilities.getWindowAncestor(parent),
                "Nouveau patient", Dialog.ModalityType.APPLICATION_MODAL);
        try {
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setContentPane(PatientFormPanel.create(medecinId,
                    patients.getAntecedentsDisponibles(), patients::validerCreation,
                    request -> {
                        // Le service officiel crée le patient et son dossier dans une transaction.
                        resultat.set(patients.save(request));
                        dialog.dispose();
                    }, patients::saveAntecedent, dialog::dispose));
            dialog.setPreferredSize(new Dimension(1000, 720));
            dialog.pack();
            dialog.setLocationRelativeTo(parent);
            dialog.setVisible(true);
        } finally {
            dialog.dispose();
        }
        return Optional.ofNullable(resultat.get())
                .map(p -> new PersonneOptionDTO(p.id(), p.nomComplet()));
    }
}
