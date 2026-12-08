package ma.emsi.cabinet.view;

import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.dto.RendezVousDTO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.regex.Pattern;

public class RendezVousPanel extends JPanel {
    private static final Color PETROLE = new Color(0x06343F);
    private static final Color TURQUOISE = new Color(0x087F83);
    private static final Color FOND = new Color(0xEFF5F8);
    private static final Color TEXTE = new Color(0x173640);
    private static final Color BORDURE = new Color(0xDCE8EA);
    private final RendezVousController controller = new RendezVousController();
    private final JTable table;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField recherche = new JTextField(24);
    private final JLabel information = new JLabel(" ");
    private final DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    public RendezVousPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(FOND);
        setBorder(new EmptyBorder(16, 16, 16, 16));
        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        JPanel entete = new JPanel(new BorderLayout(16, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, PETROLE, getWidth(), 0, TURQUOISE));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        entete.setOpaque(false);
        entete.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        titres.add(label("DENTALSOFT / AGENDA", 11, Font.BOLD, new Color(0xBDEBE7)));
        titres.add(Box.createVerticalStrut(5));
        titres.add(label("Gestion des rendez-vous", 25, Font.BOLD, Color.WHITE));
        titres.add(Box.createVerticalStrut(3));
        titres.add(label("Organiser les rendez-vous et suivre les patients", 13, Font.PLAIN, new Color(0xD8F5F3)));
        entete.add(titres, BorderLayout.CENTER);
        haut.add(entete, BorderLayout.NORTH);

        JPanel outils = carte(new BorderLayout(12, 0));
        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtre.setOpaque(false);
        filtre.add(label("Rechercher", 13, Font.BOLD, PETROLE));
        recherche.setFont(new Font("SansSerif", Font.PLAIN, 13));
        recherche.setToolTipText("ID, patient, médecin, date, motif ou statut");
        filtre.add(recherche);
        outils.add(filtre, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(bouton("Actualiser", false, this::chargerRendezVous));
        actions.add(bouton("+ Ajouter", true, this::ajouterRendezVous));
        outils.add(actions, BorderLayout.EAST);
        haut.add(outils, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        String[] colonnes = {"ID", "Patient", "Médecin", "Début", "Fin", "Motif", "Statut"};
        model = new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
            @Override public Class<?> getColumnClass(int column) { return column < 3 ? Integer.class : String.class; }
        };
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        styliserTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(1).setPreferredWidth(75);
        table.getColumnModel().getColumn(2).setPreferredWidth(75);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(225);
        table.getColumnModel().getColumn(6).setPreferredWidth(115);
        table.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                String s = String.valueOf(value);
                l.setHorizontalAlignment(CENTER);
                l.setFont(new Font("SansSerif", Font.BOLD, 12));
                l.setBorder(new EmptyBorder(3, 8, 3, 8));
                if (!selected) {
                    Color[] couleurs = couleursStatut(s);
                    l.setForeground(couleurs[0]);
                    l.setBackground(couleurs[1]);
                }
                return l;
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        JPanel centre = carte(new BorderLayout(0, 8));
        centre.add(label("Liste des rendez-vous", 15, Font.BOLD, PETROLE), BorderLayout.NORTH);
        centre.add(scroll, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });

        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setOpaque(false);
        JPanel groupes = new JPanel(new GridLayout(2, 1, 0, 5));
        groupes.setOpaque(false);
        groupes.add(groupe("Rendez-vous", bouton("Confirmer", false, this::confirmerRendezVous),
                bouton("Déplacer", false, this::deplacerRendezVous),
                bouton("Annuler", false, this::annulerRendezVous)));
        groupes.add(groupe("Prise en charge", bouton("Enregistrer arrivée", false, this::enregistrerArrivee),
                bouton("File d'attente", false, this::afficherFileAttente),
                bouton("Commencer consultation", true, this::commencerConsultation),
                bouton("Terminer consultation", true, this::terminerConsultation),
                bouton("Patient absent", false, this::marquerAbsent)));
        bas.add(groupes, BorderLayout.CENTER);
        information.setForeground(new Color(0x607681));
        information.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bas.add(information, BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);
        chargerRendezVous();
    }

    private static JPanel carte(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDURE), new EmptyBorder(10, 12, 10, 12)));
        return p;
    }
    private static JLabel label(String texte, int taille, int style, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("SansSerif", style, taille));
        l.setForeground(couleur);
        return l;
    }
    private JPanel groupe(String titre, JButton... boutons) {
        JPanel p = carte(new FlowLayout(FlowLayout.LEFT, 8, 2));
        p.add(label(titre + "  ", 13, Font.BOLD, PETROLE));
        for (JButton b : boutons) p.add(b);
        return p;
    }
    private JButton bouton(String texte, boolean primaire, Runnable action) {
        JButton b = new JButton(texte) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color couleur = primaire ? TURQUOISE : Color.WHITE;
                if (getModel().isPressed()) couleur = primaire ? PETROLE : new Color(0xDDEEEE);
                else if (getModel().isRollover()) couleur = primaire ? new Color(0x086A6D) : new Color(0xE5F3F3);
                g2.setColor(couleur);
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 12, 12);
                g2.setColor(isFocusOwner() ? PETROLE : primaire ? TURQUOISE : BORDURE);
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setForeground(primaire ? Color.WHITE : TURQUOISE);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 13, 9, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setRolloverEnabled(true);
        b.addActionListener(e -> action.run());
        return b;
    }
    private static void styliserTable(JTable t) {
        t.setRowHeight(34);
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.setForeground(TEXTE);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(new Color(0xCDEBEA));
        t.setSelectionForeground(PETROLE);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDURE);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                l.setBackground(new Color(0xE3F1F2)); l.setForeground(PETROLE);
                l.setFont(new Font("SansSerif", Font.BOLD, 12));
                l.setBorder(new EmptyBorder(10, 8, 10, 8));
                return l;
            }
        });
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, col);
                l.setBorder(new EmptyBorder(3, 8, 3, 8));
                if (!selected) { l.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF5F9FA)); l.setForeground(TEXTE); }
                return l;
            }
        });
    }
    private static Color[] couleursStatut(String statut) {
        return switch (statut) {
            case "PLANIFIE" -> new Color[]{new Color(0x185A9D), new Color(0xE0F2FE)};
            case "CONFIRME" -> new Color[]{new Color(0x16704A), new Color(0xDCFCE7)};
            case "ARRIVE" -> new Color[]{new Color(0x925A08), new Color(0xFEF3C7)};
            case "EN_COURS" -> new Color[]{new Color(0x087F83), new Color(0xCCFBF1)};
            case "TERMINE" -> new Color[]{new Color(0x7545AB), new Color(0xEDE9FE)};
            case "ANNULE" -> new Color[]{new Color(0xBE3555), new Color(0xFCE7EF)};
            case "ABSENT" -> new Color[]{new Color(0x975321), new Color(0xFFEDD5)};
            default -> new Color[]{TEXTE, FOND};
        };
    }
    private void filtrer() {
        String texte = recherche.getText().trim();
        sorter.setRowFilter(texte.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + Pattern.quote(texte)));
        information.setText("Rendez-vous affichés : " + table.getRowCount() + " / " + model.getRowCount());
    }
    private void chargerRendezVous() {
        try {
            List<RendezVousDTO> liste = controller.afficherTous();
            model.setRowCount(0);
            for (RendezVousDTO rdv : liste) model.addRow(new Object[]{rdv.idRdv(), rdv.idPatient(), rdv.idMedecin(), rdv.debut().format(format), rdv.fin().format(format), rdv.motif(), rdv.statut()});
            filtrer();
        } catch (Exception e) { afficherErreur(e.getMessage()); }
    }
    private int getIdSelectionne() {
        int ligne = table.getSelectedRow();
        if (ligne == -1) { afficherErreur("Veuillez sélectionner un rendez-vous."); return -1; }
        return ((Number) model.getValueAt(table.convertRowIndexToModel(ligne), 0)).intValue();
    }
    private void ajouterRendezVous() {
        try {
            RendezVousDTO dto = RendezVousForm.afficher(this);
            if (dto == null) return;
            controller.ajouter(dto);
            afficherSucces("Rendez-vous ajouté avec succès."); chargerRendezVous();
        } catch (NumberFormatException e) { afficherErreur("Veuillez saisir des identifiants valides."); }
        catch (DateTimeParseException e) { afficherErreur("Format de date invalide : jj/MM/aaaa HH:mm"); }
        catch (Exception e) { afficherErreur(e.getMessage()); }
    }
    @FunctionalInterface private interface ActionRdv { boolean executer(int id) throws Exception; }
    private void modifier(ActionRdv action, String question, String succes, String erreur) {
        int id = getIdSelectionne();
        if (id == -1) return;
        if (question != null && JOptionPane.showConfirmDialog(this, question, "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { if (action.executer(id)) { afficherSucces(succes); chargerRendezVous(); } else afficherErreur(erreur); }
        catch (Exception e) { afficherErreur(e.getMessage()); }
    }
    private void confirmerRendezVous() { modifier(controller::confirmer, null, "Rendez-vous confirmé.", "Impossible de confirmer ce rendez-vous."); }
    private void annulerRendezVous() { modifier(controller::annuler, "Voulez-vous annuler ce rendez-vous ?", "Rendez-vous annulé.", "Impossible d'annuler ce rendez-vous."); }
    private void enregistrerArrivee() { modifier(controller::enregistrerArrivee, null, "Arrivée enregistrée avec succès.", "Impossible d'enregistrer cette arrivée."); }
    private void commencerConsultation() { modifier(controller::commencerConsultation, null, "Consultation commencée.", "Impossible de commencer cette consultation. Vérifiez l'arrivée du patient et la disponibilité du médecin."); }
    private void marquerAbsent() { modifier(controller::marquerAbsent, "Confirmer l'absence du patient ?", "Patient marqué absent.", "Le rendez-vous doit être planifié ou confirmé et son créneau terminé."); }
    private void terminerConsultation() { modifier(controller::terminerConsultation, "Voulez-vous terminer cette consultation ?", "Consultation terminée avec succès.", "Le rendez-vous doit être EN_COURS."); }
    private void deplacerRendezVous() {
        int id = getIdSelectionne(); if (id == -1) return;
        int ligne = table.convertRowIndexToModel(table.getSelectedRow());
        JTextField debut = new JTextField(model.getValueAt(ligne, 3).toString());
        JTextField fin = new JTextField(model.getValueAt(ligne, 4).toString());
        JPanel p = new JPanel(new GridLayout(2, 2, 5, 5));
        p.add(new JLabel("Nouveau début :")); p.add(debut); p.add(new JLabel("Nouvelle fin :")); p.add(fin);
        if (JOptionPane.showConfirmDialog(this, p, "Déplacer le rendez-vous", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            if (controller.deplacer(id, LocalDateTime.parse(debut.getText().trim(), format), LocalDateTime.parse(fin.getText().trim(), format))) { afficherSucces("Rendez-vous déplacé."); chargerRendezVous(); }
            else afficherErreur("Impossible de déplacer ce rendez-vous.");
        } catch (DateTimeParseException e) { afficherErreur("Format attendu : jj/MM/aaaa HH:mm"); }
        catch (Exception e) { afficherErreur(e.getMessage()); }
    }
    private void afficherFileAttente() {
        try {
            List<RendezVousDTO> liste = controller.afficherFileAttente();
            if (liste.isEmpty()) { afficherSucces("La file d'attente est vide."); return; }
            DefaultTableModel m = new DefaultTableModel(new String[]{"Position", "ID RDV", "Patient", "Médecin", "Statut"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            int position = 1;
            for (RendezVousDTO rdv : liste) m.addRow(new Object[]{position++, rdv.idRdv(), rdv.idPatient(), rdv.idMedecin(), rdv.statut()});
            JTable t = new JTable(m); styliserTable(t);
            JScrollPane scroll = new JScrollPane(t); scroll.setPreferredSize(new Dimension(650, 250));
            JOptionPane.showMessageDialog(this, scroll, "File d'attente des patients", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) { afficherErreur(e.getMessage()); }
    }
    private void afficherSucces(String message) { JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE); }
    private void afficherErreur(String message) { JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE); }
}
