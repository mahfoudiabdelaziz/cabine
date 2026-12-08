package ma.emsi.cabinet.view;

import ma.emsi.cabinet.controller.AgendaReferentielController;
import ma.emsi.cabinet.dto.PersonneOptionDTO;
import ma.emsi.cabinet.dto.RendezVousDTO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

public class RendezVousForm {

    private static final Color TURQUOISE =
            new Color(8, 127, 131);

    private static final Color PETROLE =
            new Color(6, 52, 63);

    private static final Color FOND =
            new Color(239, 245, 248);

    private static final Color BORDURE =
            new Color(210, 225, 229);

    private static final Color ERREUR =
            new Color(190, 45, 65);

    public static RendezVousDTO afficher(Component parent) {

        RendezVousDTO[] resultat = {null};

        AgendaReferentielController controller =
                new AgendaReferentielController();

        Window owner = parent instanceof Window
                ? (Window) parent
                : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                "DentalSoft - Nouveau rendez-vous",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        JPanel principal = new JPanel(
                new BorderLayout(0, 15)
        );

        principal.setBackground(FOND);
        principal.setBorder(
                new EmptyBorder(15, 15, 15, 15)
        );

        // EN-TETE

        JPanel entete = new JPanel();

        entete.setLayout(
                new BoxLayout(entete, BoxLayout.Y_AXIS)
        );

        entete.setBackground(PETROLE);
        entete.setBorder(
                new EmptyBorder(20, 20, 20, 20)
        );

        JLabel marque =
                new JLabel("DENTALSOFT / AGENDA");

        marque.setForeground(
                new Color(170, 230, 230)
        );

        JLabel titre =
                new JLabel("Nouveau rendez-vous");

        titre.setFont(
                new Font("SansSerif", Font.BOLD, 26)
        );

        titre.setForeground(Color.WHITE);

        JLabel description = new JLabel(
                "Planifier une consultation dentaire"
        );

        description.setForeground(Color.WHITE);

        entete.add(marque);
        entete.add(Box.createVerticalStrut(7));
        entete.add(titre);
        entete.add(Box.createVerticalStrut(5));
        entete.add(description);

        principal.add(entete, BorderLayout.NORTH);

        // LISTES DEROULANTES

        JComboBox<PersonneOptionDTO> patient =
                new JComboBox<>();

        JComboBox<PersonneOptionDTO> medecin =
                new JComboBox<>();

        styliserListe(patient);
        styliserListe(medecin);

        patient.setEnabled(false);
        medecin.setEnabled(false);

        // DATES

        LocalDateTime heureInitiale =
                LocalDateTime.now()
                        .plusHours(1)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

        JSpinner debut = creerDate(heureInitiale);

        JSpinner fin = creerDate(
                heureInitiale.plusMinutes(30)
        );

        // MOTIF

        JTextArea motif = new JTextArea(3, 25);

        motif.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        motif.setLineWrap(true);
        motif.setWrapStyleWord(true);

        motif.setBorder(
                new EmptyBorder(10, 10, 10, 10)
        );

        JScrollPane scrollMotif =
                new JScrollPane(motif);

        scrollMotif.setBorder(
                BorderFactory.createLineBorder(BORDURE)
        );

        // FORMULAIRE

        JPanel formulaire = new JPanel();

        formulaire.setLayout(
                new BoxLayout(formulaire, BoxLayout.Y_AXIS)
        );

        formulaire.setBackground(Color.WHITE);

        formulaire.setBorder(
                new EmptyBorder(20, 20, 20, 20)
        );

        ajouterChamp(formulaire, "Patient", patient);

        ajouterChamp(formulaire, "Médecin", medecin);

        ajouterChamp(
                formulaire,
                "Début du rendez-vous",
                debut
        );

        ajouterChamp(
                formulaire,
                "Fin du rendez-vous",
                fin
        );

        ajouterChamp(
                formulaire,
                "Motif de la consultation",
                scrollMotif
        );

        JLabel statut = new JLabel(
                "Statut initial : PLANIFIE"
        );

        statut.setForeground(TURQUOISE);

        formulaire.add(statut);

        JLabel messageErreur =
                new JLabel("Chargement des données...");

        messageErreur.setForeground(ERREUR);

        formulaire.add(
                Box.createVerticalStrut(10)
        );

        formulaire.add(messageErreur);

        principal.add(
                formulaire,
                BorderLayout.CENTER
        );

        // BOUTONS

        JButton annuler =
                creerBouton("Annuler", false);

        JButton enregistrer =
                creerBouton("Enregistrer", true);

        enregistrer.setEnabled(false);

        JPanel boutons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        boutons.setBackground(FOND);

        boutons.add(annuler);
        boutons.add(enregistrer);

        principal.add(boutons, BorderLayout.SOUTH);

        // CHARGEMENT DEPUIS MYSQL

        SwingWorker<Void, Void> chargement =
                new SwingWorker<>() {

                    private List<PersonneOptionDTO> patients;
                    private List<PersonneOptionDTO> medecins;

                    @Override
                    protected Void doInBackground()
                            throws Exception {

                        patients = controller.listerPatients();

                        medecins = controller.listerMedecins();

                        return null;
                    }

                    @Override
                    protected void done() {

                        try {

                            get();

                            for (PersonneOptionDTO p : patients) {
                                patient.addItem(p);
                            }

                            for (PersonneOptionDTO m : medecins) {
                                medecin.addItem(m);
                            }

                            patient.setSelectedIndex(-1);
                            medecin.setSelectedIndex(-1);

                            patient.setEnabled(!patients.isEmpty());
                            medecin.setEnabled(!medecins.isEmpty());

                            if (patients.isEmpty()
                                    || medecins.isEmpty()) {

                                messageErreur.setText(
                                        "Aucun patient ou médecin disponible."
                                );

                            } else {

                                messageErreur.setText(" ");
                                enregistrer.setEnabled(true);
                            }

                        } catch (Exception ex) {

                            messageErreur.setText(
                                    "Impossible de charger les données MySQL."
                            );
                        }
                    }
                };

        chargement.execute();

        // ACTION ANNULER

        annuler.addActionListener(
                e -> dialog.dispose()
        );

        // ACTION ENREGISTRER

        enregistrer.addActionListener(e -> {

            try {

                PersonneOptionDTO patientChoisi =
                        (PersonneOptionDTO)
                                patient.getSelectedItem();

                PersonneOptionDTO medecinChoisi =
                        (PersonneOptionDTO)
                                medecin.getSelectedItem();

                if (patientChoisi == null
                        || medecinChoisi == null) {

                    messageErreur.setText(
                            "Sélectionnez un patient et un médecin."
                    );

                    return;
                }

                debut.commitEdit();
                fin.commitEdit();

                LocalDateTime dateDebut =
                        convertirDate(debut);

                LocalDateTime dateFin =
                        convertirDate(fin);

                if (!dateFin.isAfter(dateDebut)) {

                    messageErreur.setText(
                            "La fin doit être après le début."
                    );

                    return;
                }

                String texteMotif =
                        motif.getText().trim();

                if (texteMotif.length() > 255) {

                    messageErreur.setText(
                            "Le motif dépasse 255 caractères."
                    );

                    return;
                }

                resultat[0] = new RendezVousDTO(
                        0,
                        patientChoisi.id(),
                        medecinChoisi.id(),
                        dateDebut,
                        dateFin,
                        texteMotif,
                        "PLANIFIE",
                        null
                );

                dialog.dispose();

            } catch (java.text.ParseException ex) {

                messageErreur.setText(
                        "Format de date invalide."
                );
            }
        });

        // AFFICHAGE

        dialog.setContentPane(principal);

        dialog.getRootPane().setDefaultButton(
                enregistrer
        );

        dialog.pack();

        dialog.setMinimumSize(
                new Dimension(520, 650)
        );

        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return resultat[0];
    }

    // STYLE DES LISTES DEROULANTES

    private static void styliserListe(
            JComboBox<PersonneOptionDTO> liste) {

        liste.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        liste.setBackground(Color.WHITE);

        liste.setPreferredSize(
                new Dimension(400, 42)
        );

        liste.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 42)
        );

        liste.setBorder(
                BorderFactory.createLineBorder(BORDURE)
        );
    }

    // SELECTEUR DE DATE

    private static JSpinner creerDate(
            LocalDateTime valeur) {

        Date date = Date.from(
                valeur.atZone(
                        ZoneId.systemDefault()
                ).toInstant()
        );

        SpinnerDateModel modele =
                new SpinnerDateModel(
                        date,
                        null,
                        null,
                        java.util.Calendar.MINUTE
                );

        JSpinner spinner = new JSpinner(modele);

        JSpinner.DateEditor editeur =
                new JSpinner.DateEditor(
                        spinner,
                        "dd/MM/yyyy HH:mm"
                );

        editeur.getFormat().setLenient(false);

        spinner.setEditor(editeur);

        spinner.setBorder(
                BorderFactory.createLineBorder(BORDURE)
        );

        spinner.setPreferredSize(
                new Dimension(400, 42)
        );

        spinner.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 42)
        );

        return spinner;
    }

    // CONVERSION DES DATES

    private static LocalDateTime convertirDate(
            JSpinner spinner) {

        Date date = (Date) spinner.getValue();

        return LocalDateTime.ofInstant(
                date.toInstant(),
                ZoneId.systemDefault()
        );
    }

    // AJOUTER UN CHAMP

    private static void ajouterChamp(
            JPanel panel,
            String titre,
            JComponent champ) {

        JLabel label = new JLabel(titre);

        label.setForeground(PETROLE);

        label.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );

        label.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        champ.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        panel.add(label);

        panel.add(
                Box.createVerticalStrut(6)
        );

        panel.add(champ);

        panel.add(
                Box.createVerticalStrut(16)
        );
    }

    // STYLE DES BOUTONS

    private static JButton creerBouton(
            String texte,
            boolean principal) {

        JButton bouton = new JButton(texte);

        bouton.setUI(new BasicButtonUI());

        bouton.setFont(
                new Font("SansSerif", Font.BOLD, 14)
        );

        bouton.setBackground(
                principal ? TURQUOISE : Color.WHITE
        );

        bouton.setForeground(
                principal ? Color.WHITE : TURQUOISE
        );

        bouton.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDURE),
                        new EmptyBorder(12, 22, 12, 22)
                )
        );

        bouton.setOpaque(true);

        bouton.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        return bouton;
    }
}