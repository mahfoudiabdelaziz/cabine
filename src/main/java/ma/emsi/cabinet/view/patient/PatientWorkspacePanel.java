package ma.emsi.cabinet.view.patient;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.List;
import javax.swing.JPanel;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.dto.request.patient.PatientGroupField;
import ma.emsi.cabinet.dto.request.patient.PatientSortField;
import ma.emsi.cabinet.dto.request.patient.SortDirection;
import ma.emsi.cabinet.dto.response.patient.AntecedentDto;
import ma.emsi.cabinet.dto.response.patient.PatientPageDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.alert.Alert;
import ma.emsi.cabinet.view.palette.layout.ContextSidebar;
import ma.emsi.cabinet.controller.patient.SuiviPatientController;

/**
 * Espace « Patients » affiché dans la fenêtre principale du projet ({@code MainFrame}).
 *
 * <p>Adapté de {@code PatientWorkspaceFrame} de DentalPro. Dans DentalPro, le module Patient ouvrait
 * sa propre fenêtre avec son en-tête, son menu, sa déconnexion et son minuteur de session. Ici, ces
 * éléments appartiennent déjà au socle (MainFrame, LoginController, SessionService) : il ne reste que
 * la navigation propre au module (liste, formulaire, détails, dossier médical, antécédents) et le
 * panneau d'actions rapides à droite.</p>
 */
public class PatientWorkspacePanel extends JPanel implements PatientsView.Actions {

    private static final long serialVersionUID = 1L;
    private static final String PATIENTS = "PATIENTS";

    private final transient PatientController controller;
    private final transient RendezVousController rendezVous;
    private final transient SuiviPatientController suivi;
    private final transient UtilisateurDetailsDto utilisateur;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;

    public PatientWorkspacePanel(PatientController controller, UtilisateurDetailsDto utilisateur,
                                 RendezVousController rendezVous, SuiviPatientController suivi) {
        super(new BorderLayout());
        this.controller = controller;
        this.rendezVous = rendezVous;
        this.suivi = suivi;
        this.utilisateur = utilisateur;
        setBackground(Theme.BACKGROUND);
        patientsView = new PatientsView(utilisateur, this);
        content.setBackground(Theme.BACKGROUND);
        content.add(patientsView, PATIENTS);
        add(content, BorderLayout.CENTER);
        add(contextSidebar, BorderLayout.EAST);
        configurePatientContext();
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran : revient à la liste et la recharge. */
    public void recharger() {
        try {
            showPatients();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible de charger la liste des patients."));
        }
    }

    @Override public PatientPageDto loadPage(int page, String search) {
        return controller.loadPage(page, search);
    }

    @Override public PatientPageDto loadPage(int page, String search, PatientSortField sortField,
                                              SortDirection direction, PatientGroupField groupField) {
        return controller.loadPage(page, search, sortField, direction, groupField);
    }

    @Override public void addPatient() {
        try {
            // Un médecin qui crée la fiche devient le médecin créateur du dossier ; une secrétaire non.
            var doctorId = utilisateur.role() == Role.MEDECIN ? utilisateur.id() : null;
            var form = PatientFormPanel.create(
                    doctorId,
                    controller.getAntecedentsDisponibles(),
                    controller::validerCreation,
                    request -> {
                        var created = controller.save(request);
                        notifyPatientChange("Création", created.nomComplet());
                        showPatients();
                    },
                    controller::saveAntecedent,
                    this::showPatients);
            showPage("PATIENT_FORM", form);
            masquerActions();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception,
                    "Impossible d’ouvrir le formulaire d’ajout du patient."));
        }
    }

    @Override public void editPatient(long patientId) {
        try {
            var form = PatientFormPanel.edit(
                    controller.findById(patientId),
                    controller.getAntecedentsDisponibles(),
                    controller::validerModification,
                    request -> {
                        var updated = controller.update(request);
                        notifyPatientChange("Modification", updated.nomComplet());
                        showPatients();
                    },
                    controller::saveAntecedent,
                    this::showPatients);
            showPage("PATIENT_FORM", form);
            masquerActions();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d’ouvrir la fiche du patient."));
        }
    }

    @Override public void deletePatient(long patientId) {
        if (!Alert.confirm(this, "Supprimer définitivement ce patient et son dossier ?")) {
            return;
        }
        try {
            var patient = controller.findById(patientId);
            controller.delete(patientId);
            notifyPatientChange("Suppression", patient.nomComplet());
            patientsView.refresh();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Suppression impossible."));
        }
    }

    @Override public void showDetails(long patientId) {
        try {
            showPage("DETAILS", new PatientDetailsPanel(controller.findById(patientId),
                    this::showPatients, () -> showMedicalRecord(patientId), () -> editPatient(patientId)));
            masquerActions();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d’afficher le patient."));
        }
    }

    @Override public void showMedicalRecord(long patientId) {
        try {
            var patient = controller.findById(patientId);
            var dossier = new MedicalRecordPanel(patient, this::showPatients,
                    () -> editMedicalRecord(patientId), rendezVous::afficherParPatient, suivi::suivi);
            // CardLayout conserve les anciennes vues dans le conteneur si on réutilise le même nom.
            for (var page : content.getComponents()) {
                if (page instanceof MedicalRecordPanel) content.remove(page);
            }
            showPage("RECORD", dossier);
            masquerActions();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d’afficher le dossier médical."));
        }
    }

    private void editMedicalRecord(long patientId) {
        var dossier = controller.getDossierMedical(patientId);
        DossierMedicalFormDialog.show(this, dossier, request -> {
            controller.updateDossierMedical(request);
            showMedicalRecord(patientId);
        });
    }

    private void notifyPatientChange(String action, String patientName) {
        Alert.info(this, action + " enregistrée pour le patient « " + patientName + " ».");
    }

    private void showPatients() {
        patientsView.refresh();
        cards.show(content, PATIENTS);
        configurePatientContext();
    }

    private void showAntecedents() {
        var view = new AntecedentsView(new AntecedentsView.Actions() {
            @Override public List<AntecedentDto> load() {
                return controller.getAllAntecedents();
            }
            @Override public void add() {
                AntecedentFormDialog.show(PatientWorkspacePanel.this, null,
                        item -> { controller.saveAntecedent(item); showAntecedents(); });
            }
            @Override public void edit(AntecedentDto item) {
                AntecedentFormDialog.show(PatientWorkspacePanel.this, item,
                        updated -> { controller.updateAntecedent(updated); showAntecedents(); });
            }
            @Override public void delete(AntecedentDto item) {
                if (Alert.confirm(PatientWorkspacePanel.this,
                        "Supprimer l'antécédent « " + item.libelle() + " » ?")) {
                    controller.deleteAntecedent(item.id());
                    showAntecedents();
                }
            }
            @Override public void back() {
                showPatients();
            }
        });
        showPage("ANTECEDENTS", view);
        masquerActions();
    }

    private void configurePatientContext() {
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        var antecedents = Theme.actionButton("Antécédents", Theme.Symbol.ANTECEDENT, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        refresh.addActionListener(e -> patientsView.refresh());
        contextSidebar.setActions(add, antecedents, refresh);
        contextSidebar.setVisible(true);
    }

    /** Fiche, dossier, antécédents : le bouton « retour » est déjà dans la page, qui prend toute la largeur. */
    private void masquerActions() {
        contextSidebar.setVisible(false);
    }

    private void showPage(String name, JPanel panel) {
        content.add(panel, name);
        cards.show(content, name);
        content.revalidate();
        content.repaint();
    }

    private static String errorMessage(Throwable error, String fallback) {
        var current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}
