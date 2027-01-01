package ma.emsi.cabinet.view.patient;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import ma.emsi.cabinet.dto.request.patient.PatientGroupField;
import ma.emsi.cabinet.dto.request.patient.PatientSortField;
import ma.emsi.cabinet.dto.request.patient.SortDirection;
import ma.emsi.cabinet.dto.response.patient.PatientPageDto;
import ma.emsi.cabinet.dto.response.patient.PatientSummaryDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.patient.PatientTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.alert.Alert;
import ma.emsi.cabinet.view.palette.combos.CustomEnumComboBox;
import ma.emsi.cabinet.view.palette.table.DynamicDataTable;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/** Liste interactive et paginée des patients. */
public class PatientsView extends JPanel {

    public interface Actions {
        PatientPageDto loadPage(int page, String recherche);
        default PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                                        SortDirection direction, PatientGroupField groupField) {
            return loadPage(page, recherche);
        }
        void addPatient();
        void editPatient(long patientId);
        void deletePatient(long patientId);
        void showDetails(long patientId);
        void showMedicalRecord(long patientId);
    }

    /** Hauteur commune du champ de recherche et des listes de tri. */
    private static final int CONTROL_HEIGHT = 40;

    private final Actions actions;
    private final PatientTableModel model = new PatientTableModel();
    private final DynamicDataTable dataTable = new DynamicDataTable(model);
    private final JTextField searchField = new JTextField(24);
    private final JLabel pageLabel = new JLabel();
    private final JButton previousButton = Theme.actionButton("Précédent", Theme.Symbol.PREVIOUS, false);
    private final JButton nextButton = Theme.actionButton("Suivant", Theme.Symbol.NEXT, false);
    private final JButton editButton = Theme.actionButton("Modifier", Theme.Symbol.EDIT, false);
    private final JButton deleteButton = Theme.actionButton("Supprimer", Theme.Symbol.DELETE, false);
    private final JButton detailsButton = Theme.actionButton("Voir le profil", Theme.Symbol.DETAILS, false);
    private final JButton recordButton = Theme.actionButton("Dossier médical", Theme.Symbol.DOSSIER, false);
    private final CustomEnumComboBox<PatientSortField> sortField =
            new CustomEnumComboBox<>(PatientSortField.class, "Trier par");
    private final CustomEnumComboBox<SortDirection> sortDirection =
            new CustomEnumComboBox<>(SortDirection.class, "Ordre");
    private final CustomEnumComboBox<PatientGroupField> groupField =
            new CustomEnumComboBox<>(PatientGroupField.class, "Grouper par");
    private int page;

    public PatientsView(UtilisateurDetailsDto principal, Actions actions) {
        this.actions = actions;
        setLayout(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                22, 26, 22, 26));
        sortField.setSelectedEnum(PatientSortField.NOM);
        sortDirection.setSelectedEnum(SortDirection.ASCENDANT);
        groupField.setSelectedEnum(PatientGroupField.AUCUN);
        add(buildHeader(principal), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    public void refresh() {
        var result = actions.loadPage(page, searchField.getText(), sortField.getSelectedEnum(),
                sortDirection.getSelectedEnum(), groupField.getSelectedEnum());
        page = result.page();
        model.setPatients(result.patients());
        pageLabel.setText("Page " + (page + 1) + " / " + result.totalPages()
                + "  •  " + result.totalElements() + " patient(s)");
        previousButton.setEnabled(page > 0);
        nextButton.setEnabled(page + 1 < result.totalPages());
        updateActions();
    }

    /** Adapte la densité du tableau aux préférences d'affichage. */
    public void setComfortableDensity(boolean comfortable) {
        dataTable.setTargetVisibleRows(comfortable ? 9 : 12);
    }

    private JPanel buildHeader(UtilisateurDetailsDto principal) {
        var wrapper = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        wrapper.setOpaque(false);

        var titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        var title = new JLabel("Patients", Theme.symbol(Theme.Symbol.SEX, 26, Theme.PRIMARY), JLabel.LEADING);
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        title.setIconTextGap(10);
        var session = new JLabel("Gestion et suivi des patients  •  Espace " + roleLabel(principal));
        session.setFont(Theme.font(java.awt.Font.PLAIN, 13));
        session.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(session);
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        add.addActionListener(event -> actions.addPatient());
        var addHolder = new JPanel(new GridBagLayout());
        addHolder.setOpaque(false);
        addHolder.add(add);
        var head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(titles, BorderLayout.WEST);
        head.add(addHolder, BorderLayout.EAST);
        wrapper.add(head, BorderLayout.NORTH);

        // Barre d'outils : recherche sur la première ligne, tri et regroupement sur la seconde
        var tools = new PanneauCarte(new BorderLayout(0, Theme.SPACE_SM), 14);
        searchField.putClientProperty(ChampUI.INDICATION, "Rechercher un patient (nom, téléphone, CIN…)");
        searchField.putClientProperty(ChampUI.ICONE, Theme.symbol(Theme.Symbol.SEARCH, 17, Theme.TEXT_MUTED));
        searchField.setPreferredSize(new Dimension(320, CONTROL_HEIGHT));
        searchField.addActionListener(event -> { page = 0; refresh(); });
        var search = Theme.actionButton("Rechercher", Theme.Symbol.SEARCH, false);
        search.addActionListener(event -> { page = 0; refresh(); });
        var searchLine = new JPanel(new BorderLayout(Theme.SPACE_SM, 0));
        searchLine.setOpaque(false);
        searchLine.add(searchField, BorderLayout.CENTER);
        searchLine.add(search, BorderLayout.EAST);
        tools.add(searchLine, BorderLayout.NORTH);
        configureOption(sortField, 170);
        configureOption(sortDirection, 160);
        configureOption(groupField, 170);
        // Chaque libellé reste avec ses listes quand la ligne passe à la ligne
        var optionsLine = new JPanel(new WrapLayout(FlowLayout.LEFT, Theme.SPACE_MD, 0));
        optionsLine.setOpaque(false);
        optionsLine.setBorder(BorderFactory.createEmptyBorder(0, -Theme.SPACE_MD, 0, 0));
        optionsLine.add(optionGroup(optionLabel("Trier par"), sortField, sortDirection));
        optionsLine.add(optionGroup(optionLabel("Grouper par"), groupField));
        tools.add(optionsLine, BorderLayout.SOUTH);
        wrapper.add(tools, BorderLayout.SOUTH);
        return wrapper;
    }

    private static JPanel optionGroup(JComponent... components) {
        var group = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        group.setOpaque(false);
        group.setBorder(BorderFactory.createEmptyBorder(0, -Theme.SPACE_SM, 0, 0));
        for (var component : components) {
            group.add(component);
        }
        return group;
    }

    private static JLabel optionLabel(String text) {
        var label = new JLabel(text);
        label.setFont(Theme.font(java.awt.Font.BOLD, 13));
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    private static String roleLabel(UtilisateurDetailsDto principal) {
        if (principal.role() == null) {
            return "utilisateur";
        }
        return switch (principal.role()) {
            case MEDECIN -> "médecin";
            case SECRETAIRE -> "secrétaire";
            case ADMIN -> "administrateur";
        };
    }

    private DynamicDataTable buildTable() {
        var table = dataTable.getTable();
        dataTable.setTargetVisibleRows(10);
        Ui.largeurs(table, 40, 150, 46, 84, 104, 110, 200, 128);
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && selectedPatient() != null) {
                    actions.showDetails(selectedPatient().id());
                }
            }
        });
        return dataTable;
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        var actionsPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, Theme.SPACE_SM, 4));
        actionsPanel.setOpaque(false);
        editButton.addActionListener(event -> withSelectedPatient("Modifier", patient ->
                actions.editPatient(patient.id())));
        deleteButton.addActionListener(event -> withSelectedPatient("Supprimer", patient ->
                actions.deletePatient(patient.id())));
        detailsButton.addActionListener(event -> withSelectedPatient("Voir le profil", patient ->
                actions.showDetails(patient.id())));
        recordButton.addActionListener(event -> withSelectedPatient("Dossier médical", patient ->
                actions.showMedicalRecord(patient.id())));
        actionsPanel.add(detailsButton);
        actionsPanel.add(editButton);
        actionsPanel.add(recordButton);
        actionsPanel.add(deleteButton);

        // Pagination compacte : flèches seules, le texte reste dans l'info-bulle
        var pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_XS, 4));
        pagination.setOpaque(false);
        previousButton.setText(null);
        previousButton.setToolTipText("Page précédente");
        nextButton.setText(null);
        nextButton.setToolTipText("Page suivante");
        pageLabel.setFont(Theme.font(java.awt.Font.PLAIN, 13));
        pageLabel.setForeground(Theme.TEXT_MUTED);
        pageLabel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        previousButton.addActionListener(event -> { page--; refresh(); });
        nextButton.addActionListener(event -> { page++; refresh(); });
        pagination.add(pageLabel);
        pagination.add(previousButton);
        pagination.add(nextButton);
        footer.add(actionsPanel, BorderLayout.CENTER);
        footer.add(pagination, BorderLayout.EAST);
        return footer;
    }

    private PatientSummaryDto selectedPatient() {
        return model.getPatientAt(dataTable.selectedModelRow());
    }

    private void updateActions() {
        var enabled = selectedPatient() != null;
        editButton.setEnabled(true);
        deleteButton.setEnabled(true);
        detailsButton.setEnabled(true);
        recordButton.setEnabled(true);
        var hint = enabled ? "Action sur le patient sélectionné"
                : "Sélectionnez d'abord une ligne du tableau";
        editButton.setToolTipText(hint);
        deleteButton.setToolTipText(hint);
        detailsButton.setToolTipText(hint);
        recordButton.setToolTipText(hint);
    }

    private <E extends Enum<E>> void configureOption(CustomEnumComboBox<E> combo, int width) {
        combo.setPreferredFieldSize(width, CONTROL_HEIGHT);
        combo.addActionListener(event -> { page = 0; refresh(); });
    }

    private void withSelectedPatient(String action,
                                     java.util.function.Consumer<PatientSummaryDto> consumer) {
        var patient = selectedPatient();
        if (patient == null) {
            Alert.warning(this, "L'action « " + action
                    + " » nécessite de sélectionner d'abord une ligne du tableau.");
            return;
        }
        consumer.accept(patient);
    }
}
