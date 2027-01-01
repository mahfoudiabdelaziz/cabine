package ma.emsi.cabinet.view.patient;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.LongFunction;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.view.model.patient.RendezVousPatientTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.table.DynamicDataTable;
import ma.emsi.cabinet.view.theme.Pastille;

/** Espace de travail complet du dossier médical d'un patient. */
public class MedicalRecordPanel extends JPanel {

    private final RendezVousPatientTableModel rendezVous = new RendezVousPatientTableModel();
    private final JLabel totalRdv = new JLabel("…", JLabel.CENTER);
    private final JLabel etatRdv = new JLabel();
    private final JLabel etatConsultations = new JLabel();
    private final Action actualiser;

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit,
                              LongFunction<List<RendezVousPatientDto>> charger) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        // Chaque dossier a son propre modèle et capture l'identifiant du patient, pas celui du dossier.
        long idPatient = patient.id();
        actualiser = new AbstractAction("Actualiser", Theme.symbol(Theme.Symbol.REFRESH, 15, Theme.PRIMARY)) {
            @Override public void actionPerformed(ActionEvent event) {
                chargerRendezVous(idPatient, charger);
            }
        };
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));
        add(buildHeader(patient, back, edit), BorderLayout.NORTH);
        add(buildPatientProfile(patient), BorderLayout.WEST);
        add(buildMedicalTabs(), BorderLayout.CENTER);
        add(buildStatistics(), BorderLayout.SOUTH);
        chargerRendezVous(idPatient, charger);
    }

    private JPanel buildHeader(PatientDetailsDto patient, Runnable back, Runnable edit) {
        var dossier = patient.dossierMedical();
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE); header.setBorder(Theme.cardBorder());
        var backButton = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        backButton.addActionListener(event -> back.run());
        header.add(backButton, BorderLayout.WEST);

        var titles = new JPanel(new GridLayout(0, 1)); titles.setOpaque(false);
        var title = new JLabel("Dossier médical — " + patient.nomComplet(),
                Theme.symbol(Theme.Symbol.DOSSIER, 27, Theme.ACCENT), JLabel.LEADING);
        title.setFont(Theme.font(java.awt.Font.BOLD, 26)); title.setForeground(Theme.TEXT);
        var metadata = new JLabel("N° " + value(dossier == null ? null : dossier.numero())
                + "   •   Créé le " + Theme.formatDateTime(dossier == null ? null : dossier.dateCreation())
                + "   •   Dernière mise à jour "
                + Theme.formatDateTime(dossier == null ? null : dossier.dateDerniereMiseAJour()));
        metadata.setFont(Theme.font(java.awt.Font.PLAIN, 13)); metadata.setForeground(Theme.TEXT_MUTED);
        titles.add(title); titles.add(metadata); header.add(titles, BorderLayout.CENTER);

        if (edit != null && dossier != null) {
            var editButton = Theme.actionButton("Modifier le dossier", Theme.Symbol.EDIT, true);
            editButton.addActionListener(event -> edit.run()); header.add(editButton, BorderLayout.EAST);
        }
        return header;
    }

    private JPanel buildPatientProfile(PatientDetailsDto patient) {
        var profile = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        profile.setBackground(Theme.SURFACE); profile.setPreferredSize(new Dimension(275, 0));
        profile.setBorder(Theme.cardBorder());
        var heading = new JLabel("Patient propriétaire",
                Theme.symbol(Theme.Symbol.PATIENT, 20, Theme.ACCENT), JLabel.LEADING);
        heading.setFont(Theme.font(java.awt.Font.BOLD, 18)); profile.add(heading, BorderLayout.NORTH);

        var fields = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM)); fields.setOpaque(false);
        profileLine(fields, "Identité", patient.nomComplet(), Theme.Symbol.PATIENT);
        profileLine(fields, "CIN", patient.cin(), Theme.Symbol.ID_CARD);
        profileLine(fields, "Téléphone", patient.telephone(), Theme.Symbol.PHONE);
        profileLine(fields, "Email", patient.email(), Theme.Symbol.EMAIL);
        profileLine(fields, "Groupe sanguin", patient.groupeSanguin(), Theme.Symbol.BLOOD);
        profileLine(fields, "Mutuelle", patient.mutuelle(), Theme.Symbol.INSURANCE);
        profile.add(fields, BorderLayout.CENTER);

        var risks = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS)); risks.setOpaque(false);
        var riskTitle = new JLabel("Antécédents importants",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.ERROR), JLabel.LEADING);
        riskTitle.setFont(Theme.font(java.awt.Font.BOLD, 14)); risks.add(riskTitle);
        if (patient.antecedents().isEmpty()) {
            risks.add(new JLabel("Aucun antécédent déclaré"));
        } else {
            patient.antecedents().forEach(item -> {
                var label = new JLabel("• [" + item.priorite() + "] " + item.libelle());
                label.setFont(Theme.font(java.awt.Font.PLAIN, 12));
                label.setForeground(item.priorite().name().equals("CRITIQUE") ? Theme.ERROR : Theme.TEXT);
                risks.add(label);
            });
        }
        profile.add(risks, BorderLayout.SOUTH);
        return profile;
    }

    private JTabbedPane buildMedicalTabs() {
        var tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(Theme.font(java.awt.Font.BOLD, 14));
        tabs.setBackground(Theme.SURFACE); tabs.setForeground(Theme.TEXT);
        tabs.addTab("Rendez-vous", Theme.symbol(Theme.Symbol.APPOINTMENT, 17, Theme.PRIMARY),
                ongletRendezVous(etatRdv));
        tabs.addTab("Consultations", Theme.symbol(Theme.Symbol.CONSULTATION, 17, Theme.PRIMARY),
                ongletRendezVous(etatConsultations));
        addTab(tabs, "Ordonnances", Theme.Symbol.PRESCRIPTION,
                "Les prescriptions et ordonnances apparaîtront ici.");
        addTab(tabs, "Certificats", Theme.Symbol.CERTIFICATE,
                "Les certificats médicaux apparaîtront ici.");
        addTab(tabs, "Situation financière", Theme.Symbol.FINANCE,
                "Les règlements, factures et soldes apparaîtront ici.");
        return tabs;
    }

    private JPanel ongletRendezVous(JLabel etat) {
        var panneau = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        panneau.setBackground(Theme.SURFACE);
        panneau.setBorder(BorderFactory.createEmptyBorder(12, 10, 10, 10));
        var barre = new JPanel(new BorderLayout(8, 0));
        barre.setOpaque(false);
        etat.setFont(Theme.font(Font.BOLD, 13));
        barre.add(etat, BorderLayout.CENTER);
        barre.add(new JButton(actualiser), BorderLayout.EAST);
        panneau.add(barre, BorderLayout.NORTH);

        var grille = new DynamicDataTable(rendezVous);
        JTable table = grille.getTable();
        int[] largeurs = {110, 122, 151, 115, 100};
        int largeurTableau = java.util.Arrays.stream(largeurs).sum();
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        table.getColumnModel().getColumn(0).setMinWidth(largeurs[0]);
        table.getColumnModel().getColumn(1).setMinWidth(largeurs[1]);
        // Sur petit écran, permettre le défilement horizontal.
        var viewport = grille.getScrollPane().getViewport();
        viewport.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) {
                table.setAutoResizeMode(viewport.getWidth() < largeurTableau
                        ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS);
            }
        });
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object valeur,
                    boolean selection, boolean focus, int ligne, int colonne) {
                putClientProperty("html.disable", Boolean.TRUE);
                super.getTableCellRendererComponent(t, valeur, selection, focus, ligne, colonne);
                setToolTipText(" " + getText());
                return this;
            }
        });
        table.getColumnModel().getColumn(4).setCellRenderer((t, val, sel, focus, row, col) ->
                Pastille.statut((String) val));
        panneau.add(grille, BorderLayout.CENTER);
        return panneau;
    }

    private void etatRendezVous(String texte, Color couleur) {
        for (var label : List.of(etatRdv, etatConsultations)) {
            label.setText(texte);
            label.setToolTipText(texte);
            label.setForeground(couleur);
        }
    }

    private void chargerRendezVous(long idPatient, LongFunction<List<RendezVousPatientDto>> charger) {
        if (!actualiser.isEnabled()) return;
        actualiser.setEnabled(false);
        totalRdv.setText("…");
        rendezVous.remplacer(List.of());
        etatRendezVous("Chargement des rendez-vous…", Theme.TEXT_MUTED);
        new SwingWorker<List<RendezVousPatientDto>, Void>() {
            @Override protected List<RendezVousPatientDto> doInBackground() {
                return charger.apply(idPatient);
            }

            @Override protected void done() {
                try {
                    rendezVous.remplacer(get());
                    int nombre = rendezVous.getRowCount();
                    totalRdv.setText(Integer.toString(nombre));
                    etatRendezVous(nombre == 0 ? "Aucun rendez-vous pour ce patient."
                            : "Rendez-vous du patient (" + nombre + ")", Theme.TEXT);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    totalRdv.setText("—");
                    etatRendezVous("Chargement interrompu.", Theme.ERROR);
                } catch (ExecutionException e) {
                    totalRdv.setText("—");
                    etatRendezVous("Rendez-vous indisponibles. Réessayez.", Theme.ERROR);
                } finally {
                    actualiser.setEnabled(true);
                }
            }
        }.execute();
    }

    private void addTab(JTabbedPane tabs, String title, Theme.Symbol symbol, String emptyMessage) {
        var empty = new JPanel(new GridLayout(0, 1)); empty.setBackground(Theme.SURFACE);
        var message = new JLabel(emptyMessage, Theme.symbol(symbol, 42, Theme.ACCENT), JLabel.CENTER);
        message.setFont(Theme.font(java.awt.Font.PLAIN, 16));
        message.setForeground(Theme.TEXT_MUTED); message.setHorizontalTextPosition(JLabel.CENTER);
        message.setVerticalTextPosition(JLabel.BOTTOM); message.setIconTextGap(Theme.SPACE_MD);
        empty.add(message);
        tabs.addTab(title, Theme.symbol(symbol, 17, Theme.PRIMARY), empty);
    }

    private JPanel buildStatistics() {
        var footer = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        footer.add(stat(totalRdv, "Rendez-vous", Theme.Symbol.APPOINTMENT));
        footer.add(stat("0", "Consultations", Theme.Symbol.CONSULTATION));
        footer.add(stat("0", "Ordonnances", Theme.Symbol.PRESCRIPTION));
        footer.add(stat("0", "Certificats", Theme.Symbol.CERTIFICATE));
        footer.add(stat("0,00 DH", "Solde", Theme.Symbol.FINANCE));
        return footer;
    }

    private JPanel stat(String value, String label, Theme.Symbol symbol) {
        return stat(new JLabel(value, JLabel.CENTER), label, symbol);
    }

    private JPanel stat(JLabel number, String label, Theme.Symbol symbol) {
        var card = new JPanel(new GridLayout(0, 1)); card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(145, 62));
        card.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        number.setIcon(Theme.symbol(symbol, 15, Theme.ACCENT));
        number.setFont(Theme.font(java.awt.Font.BOLD, 17)); number.setForeground(Theme.PRIMARY);
        var caption = new JLabel(label, JLabel.CENTER); caption.setForeground(Theme.TEXT_MUTED);
        caption.setFont(Theme.font(java.awt.Font.PLAIN, 11)); card.add(number); card.add(caption);
        return card;
    }

    private void profileLine(JPanel panel, String label, Object content, Theme.Symbol symbol) {
        var line = new JLabel("<html><b>" + label + "</b><br>" + value(content) + "</html>",
                Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEADING);
        line.setFont(Theme.font(java.awt.Font.PLAIN, 13)); line.setIconTextGap(Theme.SPACE_SM);
        panel.add(line);
    }

    private String value(Object value) {
        return value == null || value.toString().isBlank() ? "Non renseigné" : value.toString();
    }
}
