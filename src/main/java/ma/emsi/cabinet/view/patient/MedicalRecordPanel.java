package ma.emsi.cabinet.view.patient;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.LongFunction;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.view.model.patient.RendezVousPatientTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.table.DynamicDataTable;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Certificat;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Consultation;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Facture;
import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto.Ordonnance;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.facturation.Montants;
import ma.emsi.cabinet.view.model.consultation.ConsultationTables;
import ma.emsi.cabinet.view.model.consultation.LignesTableModel;
import ma.emsi.cabinet.view.langue.Traducteur;

/** Espace de travail complet du dossier médical d'un patient. */
public class MedicalRecordPanel extends JPanel {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final RendezVousPatientTableModel rendezVous = new RendezVousPatientTableModel();
    private final JLabel totalRdv = new JLabel("…", JLabel.CENTER);
    private final JLabel etatRdv = new JLabel();
    private final Action actualiser;
    private final JLabel totalConsultations = new JLabel("…", JLabel.CENTER);
    private final JLabel totalOrdonnances = new JLabel("…", JLabel.CENTER);
    private final JLabel totalCertificats = new JLabel("…", JLabel.CENTER);
    private final JLabel resteDu = new JLabel("…", JLabel.CENTER);
    private final Section<Consultation> consultations = new Section<>(" consultation(s)",
            "Aucune consultation pour ce patient.", new LignesTableModel<Consultation>()
            .colonne("Date", String.class, c -> c.date().format(JOUR))
            .colonne("Médecin", String.class, c -> ConsultationTables.medecin(c.medecin()))
            .colonne("Actes", String.class, c -> c.actes() == null ? "—" : c.actes())
            .colonne("Total", String.class, c -> Montants.formater(c.total()))
            .colonne("Statut", String.class, c -> c.cloturee() ? "Clôturée" : "En cours"), 90, 130, 240, 100, 90);
    private final Section<Ordonnance> ordonnances = new Section<>(" ordonnance(s)",
            "Aucune ordonnance pour ce patient.", new LignesTableModel<Ordonnance>()
            .colonne("Date", String.class, o -> o.date().format(JOUR))
            .colonne("N°", String.class, Ordonnance::numero)
            .colonne("Médecin", String.class, o -> ConsultationTables.medecin(o.medecin()))
            .colonne("Médicaments", String.class, Ordonnance::medicaments), 90, 160, 130, 260);
    private final Section<Certificat> certificats = new Section<>(" certificat(s)",
            "Aucun certificat pour ce patient.", new LignesTableModel<Certificat>()
            .colonne("Date", String.class, c -> c.date().format(JOUR))
            .colonne("N°", String.class, Certificat::numero)
            .colonne("Type", String.class, Certificat::type)
            .colonne("Médecin", String.class, c -> ConsultationTables.medecin(c.medecin()))
            .colonne("Statut", String.class, c -> c.annule() ? "Annulé" : "Valide"), 90, 160, 200, 130, 70);
    private final Section<Facture> factures = new Section<>(" facture(s)",
            "Aucune facture pour ce patient.", new LignesTableModel<Facture>()
            .colonne("Date", String.class, f -> f.date().format(JOUR))
            .colonne("N°", String.class, Facture::numero)
            .colonne("Total", String.class, f -> Montants.formater(f.total()))
            .colonne("Payé", String.class, f -> Montants.formater(f.paye()))
            .colonne("Reste dû", String.class, f -> Montants.formater(f.reste()))
            .colonne("Statut", String.class, Facture::statut), 90, 160, 95, 95, 95, 140);

    /** Onglet rempli par un autre module : une phrase d'état et, s'il y a des lignes, leur tableau. */
    private static final class Section<T> extends JPanel {

        private final String compte;
        private final String vide;
        private final transient LignesTableModel<T> modele;
        private final JLabel etat = new JLabel("Chargement…");
        private final DynamicDataTable grille;

        Section(String compte, String vide, LignesTableModel<T> modele, int... largeurs) {
            super(new BorderLayout(0, Theme.SPACE_SM));
            this.compte = compte;
            this.vide = vide;
            this.modele = modele;
            setBackground(Theme.SURFACE);
            setBorder(BorderFactory.createEmptyBorder(12, 10, 10, 10));
            etat.setFont(Theme.font(Font.BOLD, 13));
            etat.setForeground(Theme.TEXT_MUTED);
            add(etat, BorderLayout.NORTH);
            grille = new DynamicDataTable(modele);
            grille.setVisible(false);
            Ui.largeurs(grille.getTable(), largeurs);
            grille.getTable().setDefaultRenderer(String.class, new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable t, Object valeur,
                        boolean selection, boolean focus, int ligne, int colonne) {
                    super.getTableCellRendererComponent(t, valeur, selection, focus, ligne, colonne);
                    setToolTipText(getText());                   // liste d'actes ou de médicaments plus longue que la colonne
                    return this;
                }
            });
            add(grille, BorderLayout.CENTER);
        }

        /** @param montants colonnes à aligner à droite */
        Section<T> aDroite(int... montants) {
            Ui.aDroite(grille.getTable(), montants);
            return this;
        }

        void afficher(List<T> lignes) {
            modele.remplacer(lignes);
            grille.setVisible(!lignes.isEmpty());
            etat.setText(lignes.isEmpty() ? vide : lignes.size() + compte);
            etat.setForeground(lignes.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT);
        }

        void message(String texte, Color couleur) {
            modele.remplacer(List.of());
            grille.setVisible(false);
            etat.setText(texte);
            etat.setForeground(couleur);
        }
    }

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit,
                              LongFunction<List<RendezVousPatientDto>> charger, LongFunction<SuiviPatientDto> suivi) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        // Chaque dossier a son propre modèle et capture l'identifiant du patient, pas celui du dossier.
        long idPatient = patient.id();
        actualiser = new AbstractAction("Actualiser", Theme.symbol(Theme.Symbol.REFRESH, 15, Theme.PRIMARY)) {
            @Override public void actionPerformed(ActionEvent event) {
                chargerRendezVous(idPatient, charger);
                chargerSuivi(idPatient, suivi);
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
        chargerSuivi(idPatient, suivi);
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
        profileLine(fields, "Groupe sanguin",
                patient.groupeSanguin() == null ? null : patient.groupeSanguin().libelle(), Theme.Symbol.BLOOD);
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
                var label = new JLabel("• " + item.libelle() + " — " + Traducteur.t(item.priorite().libelle()));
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
                consultations.aDroite(3));
        tabs.addTab("Ordonnances", Theme.symbol(Theme.Symbol.PRESCRIPTION, 17, Theme.PRIMARY), ordonnances);
        tabs.addTab("Certificats", Theme.symbol(Theme.Symbol.CERTIFICATE, 17, Theme.PRIMARY), certificats);
        tabs.addTab("Situation financière", Theme.symbol(Theme.Symbol.FINANCE, 17, Theme.PRIMARY),
                factures.aDroite(2, 3, 4));
        return tabs;
    }

    private void chargerSuivi(long idPatient, LongFunction<SuiviPatientDto> suivi) {
        new SwingWorker<SuiviPatientDto, Void>() {
            @Override protected SuiviPatientDto doInBackground() {
                return suivi.apply(idPatient);
            }

            @Override protected void done() {
                try {
                    afficherSuivi(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    for (var section : List.of(consultations, ordonnances, certificats, factures)) {
                        section.message("Données indisponibles. Réessayez.", Theme.ERROR);
                    }
                    for (var total : List.of(totalConsultations, totalOrdonnances, totalCertificats, resteDu)) {
                        total.setText("—");
                    }
                }
            }
        }.execute();
    }

    private void afficherSuivi(SuiviPatientDto s) {
        if (s.soinsVisibles()) {
            consultations.afficher(s.consultations());
            ordonnances.afficher(s.ordonnances());
            certificats.afficher(s.certificats());
            totalConsultations.setText(Integer.toString(s.consultations().size()));
            totalOrdonnances.setText(Integer.toString(s.ordonnances().size()));
            totalCertificats.setText(Integer.toString(s.certificats().size()));
        } else {
            for (var section : List.of(consultations, ordonnances, certificats)) {
                section.message("Réservé au médecin (secret médical).", Theme.TEXT_MUTED);
            }
            for (var total : List.of(totalConsultations, totalOrdonnances, totalCertificats)) {
                total.setText("—");
            }
        }
        factures.afficher(s.factures());
        resteDu.setText(Montants.formater(s.resteDu()));
        resteDu.setForeground(s.resteDu().signum() > 0 ? Theme.ERROR : Theme.PRIMARY);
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
        etatRdv.setText(texte);
        etatRdv.setToolTipText(texte);
        etatRdv.setForeground(couleur);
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

    private JPanel buildStatistics() {
        var footer = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        footer.add(stat(totalRdv, "Rendez-vous", Theme.Symbol.APPOINTMENT));
        footer.add(stat(totalConsultations, "Consultations", Theme.Symbol.CONSULTATION));
        footer.add(stat(totalOrdonnances, "Ordonnances", Theme.Symbol.PRESCRIPTION));
        footer.add(stat(totalCertificats, "Certificats", Theme.Symbol.CERTIFICATE));
        footer.add(stat(resteDu, "Reste dû", Theme.Symbol.FINANCE));
        return footer;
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
