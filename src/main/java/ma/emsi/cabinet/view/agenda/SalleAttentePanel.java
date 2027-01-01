package ma.emsi.cabinet.view.agenda;

import static ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat.*;
import static ma.emsi.cabinet.view.theme.Charte.*;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.*;
import ma.emsi.cabinet.controller.AgendaReferentielController;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Passage;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.view.model.agenda.SalleAttenteTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.Pictos;
import ma.emsi.cabinet.view.langue.Traducteur;

/** Une seule salle par session. Les accès JDBC sont effectués hors du thread Swing. */
public final class SalleAttentePanel extends JPanel {
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy");   // + langue choisie
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final RendezVousController controleur;
    private final AgendaReferentielController referentiel;
    private final long medecin;
    private final Consumer<Passage> consulter;
    private final IntConsumer majCompteur;
    private final JButton accueil = Theme.actionButton("Accueil patient", Symbol.ADD, true);
    private final JButton actualiser = Theme.actionButton("Actualiser", Symbol.REFRESH, false);
    private final JButton aVerifier = Theme.actionButton("À vérifier", Symbol.CLOCK, false);
    private final JButton action = Theme.actionButton("Prendre le suivant", Symbol.CONSULTATION, true);
    private final JComboBox<PersonneOptionDTO> filtre = new JComboBox<>();
    private final JLabel sousTitre = label("Chargement de la salle…", 14, false, TEXTE_DOUX);
    private final JLabel titreListe = label("Patients en attente", 18, true, TEXTE);
    private final JLabel aide = label(" ", 13, false, TEXTE_DOUX);
    private final JLabel message = label(" ", 13, false, TEXTE_DOUX);
    private final JLabel cible = label(" ", 15, true, TEXTE);
    private final JLabel detail = label(" ", 13, false, TEXTE_MOYEN);
    private final JLabel vide = label("Lecture de la file…", 15, false, TEXTE_DOUX);
    private final EnumMap<Etat, Indicateur> indicateurs = new EnumMap<>(Etat.class);
    private final SalleAttenteTableModel modele = new SalleAttenteTableModel();
    private final TableSalle table = new TableSalle(modele);
    private final JScrollPane defilement = new JScrollPane(table);
    private final CardLayout affichage = new CardLayout();
    private final JPanel contenu = transparent(affichage);
    private final Timer synchronisation = new Timer(30_000, e -> recharger());
    private final Timer horloge = new Timer(1_000, e -> actualiserHeure());
    private SalleAttenteDto salle;
    private Etat etat = ATTENTE;
    private long reception;
    private boolean remplissage, lecture, operation, relire, echec;
    private int generation;
    private String notification;
    private boolean avertissement;

    public SalleAttentePanel(RendezVousController controleur, AgendaReferentielController referentiel,
            UtilisateurDetailsDto utilisateur, Runnable ouvrirAccueil, Consumer<Passage> consulter,
            IntConsumer majCompteur) {
        super(new BorderLayout(0, 14));
        this.controleur = controleur;
        this.referentiel = referentiel;
        this.medecin = utilisateur.role() == Role.MEDECIN ? utilisateur.id() : 0;
        this.consulter = consulter;
        this.majCompteur = majCompteur;
        setBackground(FOND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 14, 24));
        accueil.addActionListener(e -> ouvrirAccueil.run());
        actualiser.addActionListener(e -> recharger());
        aVerifier.addActionListener(e -> changerEtat(etat == A_VERIFIER ? ATTENTE : A_VERIFIER));
        filtre.addActionListener(e -> { if (!remplissage) changerEtat(etat); });
        action.addActionListener(e -> agir());
        action.setEnabled(false);
        add(entete(utilisateur), BorderLayout.NORTH);
        add(liste(), BorderLayout.CENTER);
        add(pied(), BorderLayout.SOUTH);
    }

    private JPanel entete(UtilisateurDetailsDto utilisateur) {
        JPanel p = transparent(new BorderLayout(0, 16));
        JPanel haut = transparent(new BorderLayout(8, 0));
        JPanel titre = transparent(new GridLayout(0, 1, 0, 1));
        titre.add(label("Salle d’attente", 26, true, TEXTE));
        titre.add(sousTitre);
        haut.add(titre);
        JPanel commandes = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 7));
        commandes.add(actualiser);
        commandes.add(accueil);
        haut.add(commandes, BorderLayout.EAST);
        p.add(haut, BorderLayout.NORTH);
        JPanel chiffres = transparent(new GridLayout(1, 3, 14, 0));
        indicateurs.put(ATTENTE, new Indicateur(ATTENTE, "En attente", Symbol.CLOCK, PRIMAIRE, PRIMAIRE_DOUX));
        indicateurs.put(EN_COURS, new Indicateur(EN_COURS, "En consultation", Symbol.CONSULTATION, BLEU, BLEU_DOUX));
        indicateurs.put(TERMINE, new Indicateur(TERMINE, "Terminés aujourd’hui", Symbol.USER_CHECK, VERT, VERT_DOUX));
        indicateurs.values().forEach(chiffres::add);
        p.add(chiffres);
        if (medecin != 0) {
            filtre.addItem(new PersonneOptionDTO(medecin, utilisateur.nomComplet()));
            filtre.setEnabled(false);
        }
        return p;
    }

    private JPanel liste() {
        var p = new PanneauCarte(new BorderLayout(0, 14), 16);
        JPanel barre = transparent(new BorderLayout(10, 0));
        JPanel textes = transparent(new GridLayout(2, 1, 0, 1));
        textes.add(titreListe);
        textes.add(aide);
        barre.add(textes);
        JPanel filtres = transparent(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        filtre.setPreferredSize(new Dimension(194, 38));
        filtre.getAccessibleContext().setAccessibleName("Filtrer par médecin");
        if (medecin == 0) filtres.add(filtre);
        filtres.add(aVerifier);
        barre.add(filtres, BorderLayout.EAST);
        p.add(barre, BorderLayout.NORTH);
        defilement.setBorder(null);
        defilement.getViewport().setBackground(SURFACE);
        contenu.add(defilement, "lignes");
        vide.setIcon(Pictos.badge(Theme.symbol(Symbol.CLOCK, 24, PRIMAIRE), PRIMAIRE_DOUX, 50));
        vide.setHorizontalAlignment(SwingConstants.CENTER);
        vide.setVerticalTextPosition(SwingConstants.BOTTOM);
        vide.setHorizontalTextPosition(SwingConstants.CENTER);
        vide.setIconTextGap(14);
        contenu.add(vide, "vide");
        affichage.show(contenu, "vide");
        p.add(contenu);
        return p;
    }

    private JPanel pied() {
        JPanel p = transparent(new BorderLayout(0, 8));
        if (medecin != 0) {
            JPanel prochain = new PanneauCarte(new BorderLayout(10, 0), 14).fond(PRIMAIRE_DOUX);
            JPanel textes = transparent(new GridLayout(2, 1, 0, 3));
            textes.add(cible);
            textes.add(detail);
            prochain.add(textes);
            prochain.add(action, BorderLayout.EAST);
            p.add(prochain);
        }
        JPanel etatSync = transparent(new BorderLayout(10, 0));
        etatSync.add(message);
        etatSync.add(label("Actualisation toutes les 30 s", 12, false, TEXTE_DOUX), BorderLayout.EAST);
        p.add(etatSync, BorderLayout.SOUTH);
        return p;
    }

    @Override public void addNotify() {
        super.addNotify();
        synchronisation.start();
        horloge.start();
        SwingUtilities.invokeLater(this::recharger);
    }

    @Override public void removeNotify() {
        generation++;
        synchronisation.stop();
        horloge.stop();
        lecture = operation = relire = false;
        super.removeNotify();
    }

    private record Lecture(SalleAttenteDto salle, List<PersonneOptionDTO> medecins, int nombre) {}

    /** Hors de la page, seul le compteur du menu est demandé à MySQL. */
    public void recharger() {
        if (!isDisplayable()) return;
        if (lecture || operation) { relire = true; return; }
        boolean visible = isShowing();
        int version = generation;
        lecture = true;
        actualiser.setEnabled(false);
        action.setEnabled(false);
        new SwingWorker<Lecture, Void>() {
            @Override protected Lecture doInBackground() {
                if (!visible) return new Lecture(null, List.of(), controleur.compterEnAttente());
                var donnees = controleur.lireSalle();
                var choix = medecin == 0 ? referentiel.listerMedecins() : List.<PersonneOptionDTO>of();
                return new Lecture(donnees, choix, donnees.liste(ATTENTE, medecin).size());
            }
            @Override protected void done() {
                if (version != generation) return;
                lecture = false;
                actualiser.setEnabled(true);
                try {
                    Lecture resultat = get();
                    majCompteur.accept(resultat.nombre());
                    if (resultat.salle() != null) {
                        echec = false;
                        salle = resultat.salle();
                        reception = System.nanoTime();
                        remplirFiltre(resultat.medecins());
                        dessiner();
                        message.setForeground(notification == null ? TEXTE_DOUX : avertissement ? ROUGE : PRIMAIRE);
                        message.setText(notification == null
                                ? "Dernière mise à jour à " + HEURE.format(salle.heureServeur()) : notification);
                        notification = null;
                    }
                } catch (Exception ex) {
                    echec = true;
                    majCompteur.accept(-1);
                    action.setEnabled(false);
                    message.setForeground(ROUGE);
                    message.setText("Données non actualisées. Vérifiez la connexion puis cliquez sur Actualiser.");
                    if (salle == null) {
                        sousTitre.setText("Connexion indisponible");
                        vide.setText("La salle d’attente n’a pas pu être chargée.");
                    }
                }
                if (relire) { relire = false; recharger(); }
            }
        }.execute();
    }

    private void remplirFiltre(List<PersonneOptionDTO> medecins) {
        if (medecin != 0) return;
        long selection = filtreActif();
        var choix = new LinkedHashMap<Long, PersonneOptionDTO>();
        choix.put(0L, new PersonneOptionDTO(0, "Tous les médecins"));
        for (var m : medecins) choix.put(m.id(), m);
        for (var p : salle.passages()) choix.putIfAbsent(p.idMedecin(), new PersonneOptionDTO(p.idMedecin(), p.medecin()));
        var options = choix.values().toArray(PersonneOptionDTO[]::new);
        boolean identique = options.length == filtre.getItemCount();
        for (int i = 0; identique && i < options.length; i++) identique = options[i].equals(filtre.getItemAt(i));
        if (identique) return;
        remplissage = true;
        try {
            filtre.setModel(new DefaultComboBoxModel<>(options));
            filtre.setSelectedItem(choix.getOrDefault(selection, choix.get(0L)));
        } finally { remplissage = false; }
    }

    private long filtreActif() {
        if (medecin != 0) return medecin;
        return filtre.getSelectedItem() instanceof PersonneOptionDTO option ? option.id() : 0;
    }

    private void changerEtat(Etat nouvelEtat) {
        etat = nouvelEtat;
        defilement.getViewport().setViewPosition(new Point());
        dessiner();
    }

    private void dessiner() {
        if (salle == null) return;
        long id = filtreActif();
        indicateurs.forEach((type, carte) -> carte.actualiser(salle.liste(type, id).size(), etat == type));
        int precedents = salle.liste(A_VERIFIER, id).size();
        aVerifier.setText(etat == A_VERIFIER ? "Retour à la file" : "À vérifier (" + precedents + ")");
        aVerifier.setVisible(precedents > 0 || etat == A_VERIFIER);
        var lignes = salle.liste(etat, id);
        sousTitre.setText(JOUR.withLocale(Traducteur.langue().locale()).format(salle.heureServeur()) + "  •  "
                + (medecin == 0 ? "Accueil du cabinet" : ((PersonneOptionDTO) filtre.getSelectedItem()).nomComplet()));
        titreListe.setText(switch (etat) {
            case ATTENTE -> "Patients en attente";
            case EN_COURS -> "Consultations en cours";
            case TERMINE -> "Passages terminés";
            case A_VERIFIER -> "Arrivées à vérifier";
        });
        aide.setText(switch (etat) {
            case ATTENTE -> "Ordre d’arrivée par médecin";
            case EN_COURS -> "Les consultations non clôturées restent visibles.";
            case TERMINE -> "Consultations terminées aujourd’hui";
            case A_VERIFIER -> "Arrivées hors de la file du jour, en lecture seule";
        });
        vide.setText(switch (etat) {
            case ATTENTE -> "Aucun patient en attente pour le moment.";
            case EN_COURS -> "Aucune consultation en cours.";
            case TERMINE -> "Aucune consultation terminée aujourd’hui.";
            case A_VERIFIER -> "Aucune arrivée à vérifier.";
        });
        modele.remplacer(etat, lignes, salle.heureServeur());
        table.afficherEtat(etat);
        affichage.show(contenu, lignes.isEmpty() ? "vide" : "lignes");
        actualiserAction();
    }

    private void actualiserHeure() {
        if (!isShowing() || salle == null || echec) return;
        LocalDateTime heure = salle.heureServeur().plusNanos(System.nanoTime() - reception);
        if (!heure.toLocalDate().equals(salle.heureServeur().toLocalDate())) {
            if (!lecture && !operation) recharger();
        } else if (etat == ATTENTE) modele.actualiserHeure(heure);
    }

    private void actualiserAction() {
        if (medecin == 0 || salle == null) return;
        var enCours = salle.liste(EN_COURS, medecin);
        boolean occupe = !enCours.isEmpty();
        Passage p = occupe ? enCours.get(0) : salle.suivant(medecin);
        action.setText(occupe ? "Ouvrir la consultation" : "Prendre le suivant");
        action.setEnabled(!echec && !lecture && !operation && p != null && p.dossierId() != null);
        if (p == null) {
            cible.setText("Aucun patient à appeler");
            detail.setText("La prochaine arrivée apparaîtra ici.");
        } else {
            cible.setText((occupe ? "En consultation" : "Prochain patient") + "   •   " + p.patient());
            detail.setText(p.dossierId() == null ? "Créez le dossier médical dans Patients pour continuer."
                    : "RDV n° " + p.idRdv() + (p.arrivee() == null ? "" : "   •   Arrivée le "
                            + p.arrivee().format(DateTimeFormatter.ofPattern("dd/MM à HH:mm"))));
        }
    }

    private void agir() {
        if (medecin == 0 || salle == null || echec || lecture || operation) return;
        var enCours = salle.liste(EN_COURS, medecin);
        if (!enCours.isEmpty()) { consulter.accept(enCours.get(0)); return; }
        Passage p = salle.suivant(medecin);
        if (p == null || p.dossierId() == null) return;
        operation = true;
        action.setEnabled(false);
        actualiser.setEnabled(false);
        if (JOptionPane.showConfirmDialog(this, "Commencer la consultation de " + p.patient()
                + " (RDV n° " + p.idRdv() + ") ?", "Prise en charge",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) {
            operation = false;
            relire = false;
            recharger();
            return;
        }
        int version = generation;
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() { return controleur.commencerConsultation(p.idRdv()); }
            @Override protected void done() {
                if (version != generation) return;
                operation = false;
                relire = false;
                try {
                    avertissement = !get();
                    if (!avertissement) {
                        etat = EN_COURS;
                        notification = "Prise en charge enregistrée. Ouvrez la consultation pour saisir les actes.";
                    } else notification = "Prise en charge refusée. Vérifiez l’ordre, vos disponibilités et la file.";
                } catch (Exception ex) {
                    avertissement = true;
                    notification = "Prise en charge non confirmée. Vérifiez la file avant de réessayer.";
                }
                recharger();
            }
        }.execute();
    }

    private final class Indicateur extends JToggleButton {
        private final JLabel nombre = label("—", 25, true, TEXTE);
        private final String nom;

        Indicateur(Etat type, String nom, Symbol icone, Color couleur, Color fond) {
            this.nom = nom;
            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            add(new JLabel(Pictos.badge(Theme.symbol(icone, 21, couleur), fond, 44)), BorderLayout.WEST);
            JPanel texte = transparent(new BorderLayout(0, 1));
            texte.add(label(nom, 14, true, TEXTE_MOYEN), BorderLayout.NORTH);
            texte.add(nombre);
            add(texte);
            addActionListener(e -> changerEtat(type));
            setToolTipText("Afficher la liste • " + nom);
        }

        void actualiser(int n, boolean actif) {
            setSelected(actif);
            nombre.setText(String.valueOf(n));
            getAccessibleContext().setAccessibleName(nom + " " + n);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? SURVOL : SURFACE);
            g2.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 26, 26);
            boolean actif = isSelected() || hasFocus();
            g2.setColor(actif ? PRIMAIRE : BORDURE);
            g2.setStroke(new BasicStroke(actif ? 2 : 1));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 26, 26);
            g2.dispose();
        }
    }

    private static JLabel label(String texte, int taille, boolean fort, Color couleur) {
        var l = new JLabel(texte);
        l.setForeground(couleur);
        l.setFont(police(fort ? Font.BOLD : Font.PLAIN, taille));
        return l;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }
}
