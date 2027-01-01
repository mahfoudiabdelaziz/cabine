package ma.emsi.cabinet.view.consultation;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;

import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.dentaire.ChoixDentDialog;
import ma.emsi.cabinet.view.model.consultation.ConsultationTables;
import ma.emsi.cabinet.view.model.consultation.LignesTableModel;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Onglet « Consultations » : historique du patient à gauche, consultation ouverte à droite.
 *
 * <p>Trois états pour le formulaire :</p>
 * <ul>
 *   <li>NOUVELLE : rien n'est encore en base ; les actes ajoutés sont vérifiés par le service puis gardés
 *       à l'écran, et tout est enregistré en une seule transaction au clic sur « Enregistrer ».</li>
 *   <li>BROUILLON (du médecin connecté) : chaque acte ajouté ou retiré est enregistré tout de suite.</li>
 *   <li>LECTURE : consultation clôturée, ou ouverte par un confrère : rien n'est modifiable.</li>
 * </ul>
 */
class DossierConsultationsView extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final RdvOptionDto SANS_RDV = null;

    private enum Etat { AUCUNE, NOUVELLE, BROUILLON, LECTURE }

    private final transient ConsultationController controller;

    // --- gauche : historique
    private final LignesTableModel<ConsultationSummaryDto> modeleHistorique = ConsultationTables.historique();
    private final JTable tableHistorique = new JTable(modeleHistorique);
    private final JButton nouvelle = new JButton("+ Nouvelle consultation");

    // --- droite : consultation
    private final JLabel titre = new JLabel(" ");
    private final JLabel badge = new JLabel(" ");
    private final JSpinner date = new JSpinner(new SpinnerDateModel());
    private final DefaultComboBoxModel<RdvOptionDto> modeleRdv = new DefaultComboBoxModel<>();
    private final JComboBox<RdvOptionDto> rdv = new JComboBox<>(modeleRdv);
    private final JLabel infoRdv = new JLabel(" ");
    private long versionFormulaire;
    private final JTextArea observation = new JTextArea(3, 40);
    private final JScrollPane defilementObservation = new JScrollPane(observation);
    private final LignesTableModel<InterventionDto> modeleLignes = ConsultationTables.interventions();
    private final JTable tableLignes = new JTable(modeleLignes);
    private final JButton retirer = new JButton("Retirer la ligne");
    private final JLabel total = new JLabel("Total : 0,00 DH");
    private final DefaultComboBoxModel<ActeDto> modeleActes = new DefaultComboBoxModel<>();
    private final JComboBox<ActeDto> acte = new JComboBox<>(modeleActes);
    private final JTextField dent = new JTextField(4);
    private final JButton choisirDent = new JButton("Choisir sur le schéma");
    private final transient SchemaDentaireController schemaDentaire;     // null : pas de schéma dentaire
    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 32, 1));
    private final JTextField prix = new JTextField(7);
    private final JButton ajouter = new JButton("Ajouter l'acte");
    private final JButton enregistrer = Ui.bouton("Enregistrer");
    private final JButton cloturer = new JButton("Clôturer la consultation");
    private final JLabel message = Ui.message();
    private final transient Erreurs erreurs;

    private DossierOptionDto dossier;
    private ConsultationDetailsDto courante;                  // null en état NOUVELLE / AUCUNE
    private final transient List<InterventionRequest> lignesNouvelles = new ArrayList<>();
    private Etat etat = Etat.AUCUNE;
    private boolean chargementHistorique;
    private boolean diviseurPlace;                     // évite d'ouvrir une ligne pendant un rechargement

    DossierConsultationsView(ConsultationController controller, JComponent champPatient,
                             SchemaDentaireController schemaDentaire) {
        this.controller = controller;
        this.schemaDentaire = schemaDentaire;
        this.erreurs = new Erreurs(message)
                .champ("dossier", champPatient).champ("date", date).champ("rdv", rdv)
                .champ("observation", defilementObservation).champ("acte", acte).champ("dent", dent)
                .champ("quantite", quantite).champ("prix", prix);
        setLayout(new BorderLayout());
        setOpaque(false);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, construireHistorique(),
                Ui.defilant(construireFormulaire()));
        split.setResizeWeight(0.42);
        // 42 % historique / 58 % consultation, calculé quand l'écran s'affiche (la fenêtre a alors sa vraie taille)
        split.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && split.isShowing()
                    && !diviseurPlace) {
                diviseurPlace = true;
                javax.swing.SwingUtilities.invokeLater(() -> split.setDividerLocation(0.42));
            }
        });
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
        appliquerEtat(Etat.AUCUNE);
    }

    // ================================================================= construction

    private JPanel construireHistorique() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        p.add(sousTitre("Historique du patient"), BorderLayout.NORTH);
        tableHistorique.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableHistorique.setFillsViewportHeight(true);
        tableHistorique.setRowHeight(32);
        tableHistorique.setFont(tableHistorique.getFont().deriveFont(13f));
        ConsultationTables.largeurs(tableHistorique, 94, 132, 104, 82);
        Ui.aDroite(tableHistorique, 2);
        tableHistorique.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !chargementHistorique && tableHistorique.getSelectedRow() >= 0) {
                ouvrir(modeleHistorique.getLigne(tableHistorique.getSelectedRow()).id());
            }
        });
        p.add(new JScrollPane(tableHistorique), BorderLayout.CENTER);
        nouvelle.addActionListener(e -> nouvelleConsultation(null));
        p.add(nouvelle, BorderLayout.SOUTH);
        return p;
    }

    private JPanel construireFormulaire() {
        // haut : en-tête + champs ; centre : table des actes (prend la place restante) ; bas : saisie et boutons
        JPanel formulaire = new JPanel(new BorderLayout(0, 6));
        formulaire.setOpaque(false);
        formulaire.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 0));
        JPanel p = colonne();

        JPanel entete = ligneGauche();
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 15f));
        titre.setForeground(Ui.MENU);
        badge.setOpaque(true);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));
        badge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        entete.add(titre);
        entete.add(Box.createHorizontalStrut(10));
        entete.add(badge);
        p.add(entete);

        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        champs.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 0, 5, 10);
        g.anchor = GridBagConstraints.WEST;
        date.setEditor(new JSpinner.DateEditor(date, "dd/MM/yyyy HH:mm"));
        rdv.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> liste, Object valeur,
                    int index, boolean choisi, boolean focus) {
                Object texte = valeur == null ? "Sans rendez-vous"
                        : valeur instanceof RdvOptionDto r && r.debut() == null ? "Rendez-vous n° " + r.id() : valeur;
                return super.getListCellRendererComponent(liste, texte, index, choisi, focus);
            }
        });
        rdv.setPrototypeDisplayValue(new RdvOptionDto(0L, LocalDateTime.of(2026, 12, 30, 10, 30), "ARRIVE"));
        infoRdv.setForeground(Color.GRAY);
        JPanel ligneRdv = ligneGauche();
        ligneRdv.add(rdv);
        ligneRdv.add(Box.createHorizontalStrut(8));
        ligneRdv.add(infoRdv);
        defilementObservation.setMinimumSize(new java.awt.Dimension(200, 70));
        observation.setLineWrap(true);
        observation.setWrapStyleWord(true);
        champ(champs, g, 0, "Date et heure *", date, GridBagConstraints.NONE);
        champ(champs, g, 1, "Rendez-vous", ligneRdv, GridBagConstraints.HORIZONTAL);
        champ(champs, g, 2, "Observation", defilementObservation, GridBagConstraints.HORIZONTAL);
        p.add(champs);
        p.add(Box.createVerticalStrut(8));
        p.add(sousTitre("Actes réalisés (interventions)"));
        formulaire.add(p, BorderLayout.NORTH);
        tableLignes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableLignes.setFillsViewportHeight(true);
        tableLignes.setRowHeight(32);
        ConsultationTables.largeurs(tableLignes, 240, 64, 50, 112, 112);
        Ui.aDroite(tableLignes, 3, 4);
        tableLignes.getSelectionModel().addListSelectionListener(e -> majBoutons());
        JScrollPane defilementLignes = new JScrollPane(tableLignes);
        defilementLignes.setPreferredSize(new java.awt.Dimension(300, 130));
        formulaire.add(defilementLignes, BorderLayout.CENTER);
        p = colonne();

        JPanel sousTable = new JPanel(new BorderLayout());
        sousTable.setOpaque(false);
        sousTable.setAlignmentX(LEFT_ALIGNMENT);
        sousTable.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        total.setFont(total.getFont().deriveFont(Font.BOLD, 15f));
        total.setForeground(Ui.MENU);
        sousTable.add(retirer, BorderLayout.WEST);
        sousTable.add(total, BorderLayout.EAST);
        p.add(sousTable);

        JPanel saisie = ligneGauche();
        dent.setToolTipText("Numéro FDI, ex : 36 (vide pour un acte global)");
        prix.setToolTipText("Laisser vide pour appliquer le tarif du catalogue");
        acte.setPrototypeDisplayValue(new ActeDto(0L, "Traitement de canal (molaire)", null, new BigDecimal("1200.00"), false, true));
        acte.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> liste, Object valeur,
                    int index, boolean choisi, boolean focus) {
                Object texte = valeur instanceof ActeDto a ? a.libelle() + "  (" + ConsultationTables.montant(a.prixBase()) + ")" : valeur;
                return super.getListCellRendererComponent(liste, texte, index, choisi, focus);
            }
        });
        acte.addActionListener(e -> proposerTarif());
        saisie.add(new JLabel("Acte"));
        saisie.add(acte);
        p.add(Box.createVerticalStrut(6));
        p.add(saisie);
        saisie = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 4));      // passe à la ligne sur un petit écran
        saisie.setOpaque(false);
        saisie.setAlignmentX(LEFT_ALIGNMENT);
        saisie.add(new JLabel("Dent"));
        saisie.add(dent);
        if (schemaDentaire != null) {               // la dent se choisit d'un clic dans le schéma du patient
            choisirDent.setToolTipText("Ouvrir le schéma dentaire du patient et cliquer sur la dent");
            choisirDent.addActionListener(e -> choisirDentSurLeSchema());
            saisie.add(choisirDent);
        }
        saisie.add(new JLabel("Qté"));
        saisie.add(quantite);
        saisie.add(new JLabel("Prix"));
        saisie.add(prix);
        saisie.add(ajouter);
        p.add(Box.createVerticalStrut(6));
        p.add(saisie);

        p.add(Box.createVerticalStrut(12));
        JPanel actions = ligneGauche();
        cloturer.setBackground(Ui.ERREUR);
        cloturer.setForeground(Color.WHITE);
        cloturer.setFocusPainted(false);
        actions.add(enregistrer);
        actions.add(cloturer);
        p.add(actions);
        message.setAlignmentX(LEFT_ALIGNMENT);
        p.add(Box.createVerticalStrut(6));
        p.add(message);
        p.add(Box.createVerticalStrut(6));
        formulaire.add(p, BorderLayout.SOUTH);

        retirer.addActionListener(e -> retirerLigne());
        ajouter.addActionListener(e -> ajouterLigne());
        enregistrer.addActionListener(e -> enregistrer());
        cloturer.addActionListener(e -> cloturer());
        return formulaire;
    }

    // ================================================================= chargement

    /** Actes actifs de la liste déroulante (au démarrage et après une modification du catalogue). */
    void rechargerActes() {
        erreurs.executer(null, controller::actesActifs, actes -> {
            Object choisi = acte.getSelectedItem();
            modeleActes.removeAllElements();
            modeleActes.addAll(actes);
            if (choisi != null && actes.contains(choisi)) {
                acte.setSelectedItem(choisi);
            } else if (!actes.isEmpty()) {
                acte.setSelectedIndex(0);
            }
        });
    }

    /** Vrai si une nouvelle consultation contient une saisie qui serait perdue. */
    boolean saisieNonEnregistree() {
        if (etat == Etat.BROUILLON && courante != null) {
            return !observation.getText().equals(java.util.Objects.toString(courante.observation(), ""))
                    || !lireDate().equals(courante.dateConsultation().withSecond(0).withNano(0));
        }
        return etat == Etat.NOUVELLE && (!lignesNouvelles.isEmpty() || !observation.getText().isBlank());
    }

    /** Demande confirmation avant de perdre une saisie ; vrai si on peut continuer. */
    boolean confirmerAbandon() {
        return !saisieNonEnregistree() || JOptionPane.showConfirmDialog(this,
                "Des modifications ne sont pas enregistrées. Abandonner la saisie ?",
                "Saisie en cours", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    void changerDossier(DossierOptionDto nouveau) {
        versionFormulaire++;
        dossier = nouveau;
        appliquerEtat(Etat.AUCUNE);
        modeleHistorique.remplacer(List.of());
        if (dossier != null) {
            rechargerHistorique(null);
        }
    }

    private void rechargerHistorique(Long aSelectionner) {
        Long dossierId = dossier.id();
        erreurs.executerEnFond(() -> controller.historique(dossierId), lignes -> {
            if (dossier == null || !dossier.id().equals(dossierId)) return;
            chargementHistorique = true;
            modeleHistorique.remplacer(lignes);
            if (aSelectionner != null) {
                for (int i = 0; i < lignes.size(); i++) {
                    if (lignes.get(i).id().equals(aSelectionner)) {
                        tableHistorique.setRowSelectionInterval(i, i);
                    }
                }
            }
            chargementHistorique = false;
            if (lignes.isEmpty() && etat == Etat.AUCUNE) {
                titre.setText("Aucune consultation pour ce patient");
            }
        });
    }

    private void ouvrir(Long id) {
        if (!confirmerAbandon()) {
            return;
        }
        long version = ++versionFormulaire;
        erreurs.executer(null, () -> controller.ouvrir(id), d -> {
            if (version == versionFormulaire) afficher(d);
        });
    }

    boolean affichePassage(long idRdv) {
        return rdv.getSelectedItem() instanceof RdvOptionDto r && r.id() != null && r.id() == idRdv
                && (etat == Etat.NOUVELLE || etat == Etat.BROUILLON);
    }

    void ouvrirPassage(long idRdv, Long consultationId) {
        if (consultationId == null) nouvelleConsultation(idRdv);
        else ouvrir(consultationId);
    }

    private void nouvelleConsultation(Long cible) {
        if (dossier == null) {
            erreurs.erreurSaisie("dossier", "Choisissez d'abord un patient");
            return;
        }
        if (!confirmerAbandon()) {
            return;
        }
        tableHistorique.clearSelection();
        courante = null;
        lignesNouvelles.clear();
        modeleLignes.remplacer(List.of());
        ecrireDate(LocalDateTime.now());
        observation.setText("");
        titre.setText("Nouvelle consultation  -  " + ConsultationTables.medecin(controller.medecinConnecte()));
        appliquerEtat(Etat.NOUVELLE);
        majTotal();
        Long dossierId = dossier.id();
        modeleRdv.removeAllElements();
        long version = ++versionFormulaire;
        if (cible == null) modeleRdv.addElement(SANS_RDV);
        else {
            rdv.setEnabled(false);
            enregistrer.setEnabled(false);
            infoRdv.setText("Vérification du rendez-vous…");
        }
        erreurs.executer(null, () -> controller.rdvDisponibles(dossierId), rdvs -> {
            if (version != versionFormulaire || etat != Etat.NOUVELLE) return;
            if (cible != null) {
                RdvOptionDto trouve = rdvs.stream().filter(r -> cible.equals(r.id())
                        && "EN_COURS".equals(r.statut())).findFirst().orElse(null);
                if (trouve == null) {
                    infoRdv.setText("Actualisez la salle d’attente pour retrouver cette consultation.");
                    return;
                }
                modeleRdv.addElement(trouve);
                rdv.setSelectedItem(trouve);
                enregistrer.setEnabled(true);
                infoRdv.setText("Patient pris en charge");
                observation.requestFocusInWindow();
                return;
            }
            modeleRdv.addAll(rdvs);
            infoRdv.setText(rdvs.isEmpty() ? "aucun patient arrivé pour vous"
                    : rdvs.size() + " rendez-vous en attente");
            observation.requestFocusInWindow();
        });
    }

    private void afficher(ConsultationDetailsDto d) {
        courante = d;
        lignesNouvelles.clear();
        ecrireDate(d.dateConsultation());
        observation.setText(d.observation() == null ? "" : d.observation());
        modeleRdv.removeAllElements();
        modeleRdv.addElement(d.rdvId() == null ? SANS_RDV : new RdvOptionDto(d.rdvId(), null, null));
        infoRdv.setText(" ");
        modeleLignes.remplacer(d.interventions());
        titre.setText("Consultation n° " + d.id() + "  -  " + ConsultationTables.medecin(d.medecin()));
        boolean mienne = d.medecinId() != null && d.medecinId() == controller.idMedecinConnecte();
        appliquerEtat(d.modifiable() && mienne ? Etat.BROUILLON : Etat.LECTURE);
        if (d.modifiable() && !mienne) {
            erreurs.succes(" ");
            message.setForeground(Color.GRAY);
            message.setText("Consultation d'un confrère : lecture seule.");
        }
        majTotal();
    }

    // ================================================================= actions

    private void ajouterLigne() {
        ActeDto a = (ActeDto) acte.getSelectedItem();
        BigDecimal p;
        try {
            String texte = prix.getText().trim().replace(',', '.').replace(" ", "");
            p = texte.isEmpty() ? null : new BigDecimal(texte);
        } catch (NumberFormatException ex) {
            erreurs.erreurSaisie("prix", "Le prix doit être un nombre (ex : 450 ou 450,50), ou vide pour le tarif");
            return;
        }
        InterventionRequest ligne = controller.ligne(a == null ? null : a.id(), dent.getText(),
                (Integer) quantite.getValue(), p);
        if (etat == Etat.NOUVELLE) {
            erreurs.executer(ajouter, () -> controller.verifierLigne(ligne), verifiee -> {
                lignesNouvelles.add(ligne);
                modeleLignes.ajouter(verifiee);
                viderSaisieLigne();
                majTotal();
            });
        } else if (etat == Etat.BROUILLON) {
            Long id = courante.id();
            erreurs.executer(ajouter, () -> controller.ajouterLigne(id, ligne), d -> {
                afficher(d);
                viderSaisieLigne();
                rechargerHistorique(d.id());
            });
        }
    }

    private void retirerLigne() {
        int index = tableLignes.getSelectedRow();
        if (index < 0) {
            return;
        }
        if (etat == Etat.NOUVELLE) {
            lignesNouvelles.remove(index);
            modeleLignes.retirer(index);
            majTotal();
        } else if (etat == Etat.BROUILLON) {
            Long id = courante.id();
            Long ligne = modeleLignes.getLigne(index).id();
            erreurs.executer(retirer, () -> controller.retirerLigne(id, ligne), d -> {
                afficher(d);
                rechargerHistorique(d.id());
            });
        }
    }

    private void enregistrer() {
        LocalDateTime d = lireDate();
        String obs = observation.getText();
        if (etat == Etat.NOUVELLE) {
            Long dossierId = dossier.id();
            RdvOptionDto r = (RdvOptionDto) rdv.getSelectedItem();
            Long rdvId = r == null ? null : r.id();
            List<InterventionRequest> lignes = List.copyOf(lignesNouvelles);
            erreurs.executer(enregistrer, () -> controller.creer(dossierId, rdvId, d, obs, lignes), cree -> {
                afficher(cree);
                erreurs.succes("Consultation enregistrée (en cours). Clôturez-la quand les actes sont complets.");
                rechargerHistorique(cree.id());
            });
        } else if (etat == Etat.BROUILLON) {
            Long id = courante.id();
            erreurs.executer(enregistrer, () -> controller.modifier(id, d, obs), modifiee -> {
                afficher(modifiee);
                erreurs.succes("Consultation enregistrée.");
                rechargerHistorique(id);
            });
        }
    }

    private void cloturer() {
        if (etat != Etat.BROUILLON) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Une consultation clôturée ne peut plus être modifiée (elle servira à la facture).\nClôturer ?",
                "Clôturer la consultation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        Long id = courante.id();
        LocalDateTime d = lireDate();
        String obs = observation.getText();
        erreurs.executer(cloturer, () -> controller.enregistrerEtCloturer(id, d, obs), cloturee -> {
            afficher(cloturee);
            erreurs.succes("Consultation clôturée : " + ConsultationTables.montant(cloturee.total()) + ".");
            rechargerHistorique(id);
        });
    }

    /** Ouvre le schéma dentaire du patient ; la dent cliquée remplit le champ « Dent » de l'acte. */
    private void choisirDentSurLeSchema() {
        if (dossier == null || schemaDentaire == null) {
            return;
        }
        new ChoixDentDialog(javax.swing.SwingUtilities.getWindowAncestor(this), schemaDentaire, dossier.id(),
                numero -> dent.setText(String.valueOf(numero))).setVisible(true);
    }

    // ================================================================= état de l'écran

    private void appliquerEtat(Etat nouvelEtat) {
        etat = nouvelEtat;
        boolean saisie = etat == Etat.NOUVELLE || etat == Etat.BROUILLON;
        date.setEnabled(saisie);
        observation.setEditable(saisie);
        observation.setBackground(saisie ? Color.WHITE : Ui.FOND);
        rdv.setEnabled(etat == Etat.NOUVELLE);
        choisirDent.setEnabled(saisie);
        for (JComponent c : List.of(acte, dent, quantite, prix, ajouter, enregistrer)) {
            c.setEnabled(saisie);
        }
        nouvelle.setEnabled(dossier != null);
        if (etat == Etat.AUCUNE) {
            courante = null;
            lignesNouvelles.clear();
            modeleLignes.remplacer(List.of());
            observation.setText("");
            modeleRdv.removeAllElements();
            infoRdv.setText(" ");
            titre.setText(dossier == null ? "Choisissez un patient" : "Ouvrez une consultation ou créez-en une");
            majTotal();
        }
        majBadge();
        majBoutons();
        erreurs.effacer();
    }

    private void majBoutons() {
        boolean saisie = etat == Etat.NOUVELLE || etat == Etat.BROUILLON;
        retirer.setEnabled(saisie && tableLignes.getSelectedRow() >= 0);
        cloturer.setEnabled(etat == Etat.BROUILLON);
        cloturer.setToolTipText(etat == Etat.NOUVELLE ? "Enregistrez d'abord la consultation" : null);
    }

    private void majBadge() {
        switch (etat) {
            case NOUVELLE -> badge("NON ENREGISTRÉE", new Color(0xE0, 0xE7, 0xEF), new Color(0x33, 0x41, 0x55));
            case BROUILLON -> badge("EN COURS", new Color(0xFE, 0xF3, 0xC7), new Color(0x92, 0x40, 0x0E));
            case LECTURE -> {
                if (courante != null && courante.statut() == StatutConsultation.VALIDEE) {
                    badge("CLÔTURÉE", new Color(0xDC, 0xFC, 0xE7), Ui.SUCCES);
                } else {
                    badge("EN COURS", new Color(0xFE, 0xF3, 0xC7), new Color(0x92, 0x40, 0x0E));
                }
            }
            default -> {
                badge.setText(" ");
                badge.setOpaque(false);
            }
        }
    }

    private void badge(String texte, Color fond, Color encre) {
        badge.setText(texte);
        badge.setOpaque(true);
        badge.setBackground(fond);
        badge.setForeground(encre);
    }

    private void majTotal() {
        BigDecimal somme = modeleLignes.getLignes().stream()
                .map(InterventionDto::sousTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        total.setText("Total : " + ConsultationTables.montant(somme));
    }

    /** Affiche le tarif du catalogue comme indication dans le champ prix (vide = tarif appliqué). */
    private void proposerTarif() {
        ActeDto a = (ActeDto) acte.getSelectedItem();
        prix.setText("");
        prix.setToolTipText(a == null ? null : "Vide = tarif du catalogue (" + ConsultationTables.montant(a.prixBase()) + ")");
        dent.setToolTipText(a != null && a.localise() ? "Obligatoire pour cet acte : numéro FDI, ex : 36"
                : "Facultatif : numéro FDI, ex : 36");
    }

    private void viderSaisieLigne() {
        dent.setText("");
        quantite.setValue(1);
        prix.setText("");
    }

    private LocalDateTime lireDate() {
        return ((Date) date.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime().withSecond(0).withNano(0);
    }

    private void ecrireDate(LocalDateTime valeur) {
        date.setValue(Date.from(valeur.atZone(ZoneId.systemDefault()).toInstant()));
    }

    // ================================================================= mise en page

    private static JLabel sousTitre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        l.setForeground(Ui.MENU);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JPanel ligneGauche() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        return p;
    }

    private static void champ(JPanel p, GridBagConstraints g, int y, String texte, JComponent champ, int remplissage) {
        g.gridx = 0;
        g.gridy = y;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        g.anchor = y == 2 ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        p.add(new JLabel(texte), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = remplissage;
        p.add(champ, g);
    }
}
