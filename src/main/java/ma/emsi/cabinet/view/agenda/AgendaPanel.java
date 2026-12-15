package ma.emsi.cabinet.view.agenda;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import com.calendarfx.view.DayView;
import com.calendarfx.view.WeekView;
import com.calendarfx.view.DayViewBase;
import com.calendarfx.view.EntryViewBase;
import javafx.scene.Node;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.geometry.Point2D;
import java.time.LocalDateTime;
import javafx.beans.binding.Bindings;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.service.api.SessionService;
import ma.emsi.cabinet.controller.ModificationRdvController;
import ma.emsi.cabinet.controller.AgendaReferentielController;
import ma.emsi.cabinet.controller.AccueilSansRdvController;
import ma.emsi.cabinet.controller.IndisponibiliteController;
import ma.emsi.cabinet.dto.response.IndisponibiliteDTO;
import ma.emsi.cabinet.dto.response.PersonneOptionDTO;
import ma.emsi.cabinet.dto.response.RendezVousDTO;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashMap;
import java.awt.Dimension;

public class AgendaPanel extends JPanel {

    private static final String TOUS = "Tous les médecins";
    private static final String BLEU = "#087F83";
    private static final String TEXTE = "#13323B";
    private static final String GRIS = "#607681";
    private static final String CARTE = "-fx-background-color: white;"
            + "-fx-background-radius: 12; -fx-border-radius: 12;"
            + "-fx-border-color: #DCE5ED;";

    private final JFXPanel jfxPanel;
    private final RendezVousController controller;
    private final AgendaReferentielController referentiel;
    private final IndisponibiliteController indispoController;
    private final Role role;
    private final AgendaPatientBridge patientBridge;
    private final Runnable ouvrirConsultations;
    // Identifiant réel de l'utilisateur médecin, issu de la session commune.
    private final long idMedecinConnecte;
    private boolean premierFiltre = true;
    private Label marqueProfil, titreNavigation;
    private Button precedent, suivant, agendaAccueil;
    private final List<Node> historique = new ArrayList<>();
    private int positionHistorique = -1;
    private String titreFormulaire;
    private java.util.function.BooleanSupplier formulaireOccupe = () -> false;
    private List<IndisponibiliteDTO> indisponibilites = List.of();
    private ScrollPane panneauIndispo;
    private VBox listeIndispo;
    private Button indispo;
    private Label messageIndispo;
    private ComboBox<PersonneOptionDTO> choixIndispo;
    private final AccueilSansRdvController sansRdv;
    private Map<Long, String> nomsPatients = Map.of();
    private Map<Long, String> nomsMedecins = Map.of();
    private VBox fiche;
    private ListView<RendezVousDTO> listeJour;
    private Label titreJour;
    private Long idSelectionne;
    private boolean miseAJourListe;
    private boolean actionEnCours;
    private final DateTimeFormatter dateHeure = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final DateTimeFormatter heure = DateTimeFormatter.ofPattern("HH:mm");
    private final Map<String, Calendar> calendriers = new LinkedHashMap<>();
    private List<RendezVousDTO> rendezVous = List.of();
    private List<RendezVousDTO> attente = List.of();
    private ScrollPane panneauFile;
    private VBox contenuFile;
    private ComboBox<PersonneOptionDTO> filtreFile;
    private String messageFile = "";

    private CalendarView calendarView;
    private ComboBox<PersonneOptionDTO> filtreMedecin;
    private Label information;
    private Button actualiser, nouveau, fileAttente, accueil;
    private TextField rechercheRdv;
    private javafx.scene.control.CheckBox toutesDates;
    private final ModificationRdvController modification;
    private BorderPane racine;
    private ScrollPane panneauRendezVous, panneauAccueil;
    private TextField recherchePatient;
    private ListView<PersonneOptionDTO> resultatsPatients;
    private ListView<RendezVousDTO> rendezVousPatient;
    private Label resumePatient;
    private Label messageAccueil;
    private Button voirRendezVous, planifierPatient, enregistrerArriveePatient, accueilSansRdv;
    private Label aideArrivee;
    private boolean miseAJourPatients;
    private boolean chargementEnCours;
    private boolean miseAJourFiltre;

    public AgendaPanel(RendezVousController controller, AgendaReferentielController referentiel,
                       AccueilSansRdvController sansRdv, IndisponibiliteController indispoController,
                       ModificationRdvController modification, SessionService session,
                       AgendaPatientBridge patientBridge, Runnable ouvrirConsultations) {
        this.controller = controller;
        this.referentiel = referentiel;
        this.sansRdv = sansRdv;
        this.indispoController = indispoController;
        this.modification = modification;
        this.patientBridge = patientBridge;
        this.ouvrirConsultations = ouvrirConsultations;
        var utilisateur = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        this.role = utilisateur.role();
        this.idMedecinConnecte = role == Role.MEDECIN ? utilisateur.id() : 0L;
        setLayout(new BorderLayout());
        jfxPanel = new JFXPanel();
        add(jfxPanel, BorderLayout.CENTER);
        Platform.runLater(() -> { Platform.setImplicitExit(false); initialiserAgenda(); });
    }

    public void recharger() {
        Platform.runLater(() -> { if (calendarView != null && !actionEnCours) chargerRendezVous(); });
    }

    private void initialiserAgenda() {
        calendarView = new CalendarView();
        CalendarSource source = new CalendarSource("Statuts des rendez-vous");
        creerCalendrier("PLANIFIE", "Planifiés", Calendar.Style.STYLE2, source);
        creerCalendrier("CONFIRME", "Confirmés", Calendar.Style.STYLE1, source);
        creerCalendrier("ARRIVE", "Patients en attente", Calendar.Style.STYLE3, source);
        creerCalendrier("EN_COURS", "En consultation", Calendar.Style.STYLE6, source);
        creerCalendrier("TERMINE", "Terminés", Calendar.Style.STYLE4, source);
        creerCalendrier("ANNULE", "Annulés", Calendar.Style.STYLE5, source);
        creerCalendrier("ABSENT", "Absents", Calendar.Style.STYLE7, source);
        creerCalendrier("INDISPONIBLE", "Indisponibilités", Calendar.Style.STYLE5, source);
        calendarView.getCalendarSources().setAll(source);
        calendarView.setShowAddCalendarButton(false);
        calendarView.setToday(LocalDate.now());
        calendarView.setDate(LocalDate.now());
        calendarView.setTime(LocalTime.now());
        calendarView.showWeekPage();

        racine = new BorderPane();
        racine.setPadding(new Insets(14));
        racine.setStyle("-fx-background-color: #EFF5F8; -fx-font-size: 13px;"
                + "-fx-font-family: System; -fx-base: #F1F7F8;"
                + "-fx-accent: #0D9696; -fx-focus-color: #0D9696;");
        racine.setTop(creerEntete());

        // Le panneau droit reste proportionné à la largeur de la fenêtre.
        racine.rightProperty().addListener((obs, ancien, nouveauPanneau) -> {
            if (ancien instanceof Region r) r.prefWidthProperty().unbind();
            if (nouveauPanneau instanceof Region r) {
                r.setMinWidth(0);
                r.setMaxWidth(Region.USE_PREF_SIZE);
                r.prefWidthProperty().bind(Bindings.createDoubleBinding(
                        () -> Math.max(260, Math.min(370, racine.getWidth() * 0.30)),
                        racine.widthProperty()));
            }
        });
        VBox cadreAgenda = new VBox(calendarView);
        cadreAgenda.setMinWidth(0);
        calendarView.setMinWidth(0);
        cadreAgenda.setPadding(new Insets(5));
        cadreAgenda.setStyle(CARTE);
        VBox.setVgrow(calendarView, Priority.ALWAYS);
        BorderPane.setMargin(cadreAgenda, new Insets(12, 0, 0, 0));
        racine.setCenter(cadreAgenda);
        panneauRendezVous = creerPanneauLateral();
        afficherPage(panneauRendezVous);
        BorderPane.setMargin(racine.getRight(), new Insets(12, 0, 0, 12));
        calendarView.dateProperty().addListener((obs, avant, apres) -> actualiserListeJour());
        calendarView.setEntryDetailsCallback(param -> {
            if (param.getEntry().getUserObject() instanceof RendezVousDTO rdv) {
                if (chargementEnCours || actionEnCours) return true;
                idSelectionne = rdv.idRdv();
                afficherPanneauRendezVous();
                actualiserListeJour();
                afficherFiche();
                return true;
            }
            if (param.getEntry().getUserObject() instanceof IndisponibiliteDTO) {
                ouvrirIndisponibilites();
                return true;
            }
            return false;
        });

        calendarView.addEventFilter(MouseEvent.MOUSE_CLICKED, this::clicCalendrier);
        information = texte("Connexion à MySQL…", 11, GRIS, false);
        Label aide = texte("Double-clic sur un créneau (Jour / Semaine) pour planifier", 11, GRIS, false);
        aide.setWrapText(true);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox pied = new HBox(10, information, espace, aide);
        pied.setAlignment(Pos.CENTER_LEFT);
        pied.setPadding(new Insets(8, 4, 0, 4));
        racine.setBottom(pied);

        jfxPanel.setScene(new Scene(racine));
        chargerRendezVous();
    }

    private VBox creerEntete() {
        boolean med = role == Role.MEDECIN;
        marqueProfil = texte("DENTALSOFT / " + (med ? "MÉDECIN" : "SECRÉTARIAT"), 11, "#B5F1EC", true);
        Label titre = texte(med ? "Mon espace médical" : "Planning du cabinet", 26, "#FFFFFF", true);
        Label description = texte(med ? "Mon agenda, mes patients et la prise en charge" : "Accueil des patients et organisation des rendez-vous", 12, "#D5F5F3", false);
        description.setWrapText(true);
        VBox titres = new VBox(4, marqueProfil, titre, description);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        nouveau = bouton("+ Nouveau RDV", true);
        nouveau.setOnAction(e -> ouvrirNouveau());
        HBox entete = new HBox(14, titres, espace, nouveau);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(16, 22, 16, 22));
        entete.setStyle("-fx-background-color: linear-gradient(to right, #06343F, #08656A, #099A9B);"
                + "-fx-background-radius: 14;");

        filtreMedecin = new ComboBox<>();
        filtreMedecin.getItems().add(new PersonneOptionDTO(0, TOUS));
        filtreMedecin.getSelectionModel().selectFirst();
        filtreMedecin.setPrefWidth(185);
        filtreMedecin.setStyle("-fx-background-radius: 7; -fx-border-radius: 7; -fx-border-color: #D7E5E8;");
        filtreMedecin.valueProperty().addListener((obs, avant, apres) -> {
            if (!miseAJourFiltre && apres != null) afficherRendezVous();
        });
        actualiser = bouton("Actualiser", true);
        actualiser.setOnAction(e -> chargerRendezVous());
        fileAttente = bouton("File d’attente", true);
        fileAttente.setOnAction(e -> ouvrirFileAttente());
        Region espaceFiltre = new Region();
        HBox.setHgrow(espaceFiltre, Priority.ALWAYS);
        accueil = bouton("Accueil patient", false);
        accueil.setOnAction(e -> ouvrirAccueil());
        indispo = bouton("Indisponibilités", true);
        indispo.setOnAction(e -> ouvrirIndisponibilites());
        javafx.scene.layout.FlowPane outils = new javafx.scene.layout.FlowPane(8, 8,
                texte("Médecin", 12, TEXTE, true), filtreMedecin,
                actualiser, accueil, fileAttente, indispo);
        for (javafx.scene.Node n : outils.getChildren()) {
            if (n instanceof Button b) b.setMinWidth(Region.USE_PREF_SIZE);
        }
        outils.setAlignment(Pos.CENTER_LEFT);
        outils.setPadding(new Insets(10, 14, 10, 14));
        outils.setStyle(CARTE);
        precedent = bouton("←", true);
        precedent.setTooltip(new javafx.scene.control.Tooltip("Page précédente"));
        precedent.setOnAction(e -> naviguerHistorique(-1));
        suivant = bouton("→", true);
        suivant.setTooltip(new javafx.scene.control.Tooltip("Page suivante"));
        suivant.setOnAction(e -> naviguerHistorique(1));
        agendaAccueil = bouton("Agenda", true);
        agendaAccueil.setOnAction(e -> ouvrirAgendaDepuisNavigation());
        titreNavigation = texte("Agenda", 12, TEXTE, true);
        titreNavigation.setWrapText(true);
        HBox navigation = new HBox(8, precedent, suivant, agendaAccueil, titreNavigation);
        navigation.setAlignment(Pos.CENTER_LEFT);
        navigation.setPadding(new Insets(7, 12, 7, 12));
        navigation.setStyle(CARTE);
        actualiserNavigation();
        return new VBox(8, entete, navigation, outils);
    }

    // L'historique ne contient que les pages durables. Un formulaire quitté
    // n'est jamais rouvert par Suivant : il pourrait avoir déjà été enregistré.
    private String nomPage(Node page) {
        if (page == panneauAccueil) return "Accueil patient";
        if (page == panneauFile) return "Salle d’attente";
        if (page == panneauIndispo) return "Indisponibilités";
        return "Rendez-vous";
    }

    private void afficherPage(Node page) {
        titreFormulaire = null;
        formulaireOccupe = () -> false;
        if (positionHistorique < 0 || historique.get(positionHistorique) != page) {
            historique.subList(positionHistorique + 1, historique.size()).clear();
            historique.add(page);
            positionHistorique = historique.size() - 1;
        }
        montrerPage(page);
    }

    private void montrerPage(Node page) {
        racine.setRight(page);
        BorderPane.setMargin(page, new Insets(12, 0, 0, 12));
        actualiserNavigation();
    }

    private void afficherFormulaire(Node page, String titre, java.util.function.BooleanSupplier occupe) {
        titreFormulaire = titre;
        formulaireOccupe = occupe;
        montrerPage(page);
    }

    private void actualiserNavigation() {
        if (precedent == null || suivant == null || agendaAccueil == null || titreNavigation == null) return;
        boolean formulaire = titreFormulaire != null;
        boolean bloque = chargementEnCours || (actionEnCours && !formulaire);
        precedent.setDisable(bloque || (formulaire ? formulaireOccupe.getAsBoolean() : positionHistorique <= 0));
        suivant.setDisable(bloque || formulaire || positionHistorique >= historique.size() - 1);
        agendaAccueil.setDisable(bloque || (formulaire && formulaireOccupe.getAsBoolean()));
        String page = positionHistorique < 0 ? "Rendez-vous" : nomPage(historique.get(positionHistorique));
        titreNavigation.setText("Agenda  /  " + page + (formulaire ? "  /  " + titreFormulaire : ""));
    }

    private boolean confirmerSortieFormulaire() {
        if (titreFormulaire == null) return true;
        if (formulaireOccupe.getAsBoolean()) return false;
        javafx.scene.control.Alert alerte = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION,
                "Quitter ce formulaire ? Les informations non enregistrées seront perdues.",
                javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
        alerte.setTitle("DentalSoft"); alerte.setHeaderText("Quitter le formulaire");
        if (racine.getScene() != null) alerte.initOwner(racine.getScene().getWindow());
        return alerte.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) == javafx.scene.control.ButtonType.OK;
    }

    private void abandonnerFormulaire() {
        titreFormulaire = null;
        formulaireOccupe = () -> false;
        actionEnCours = false;
        verrouillerActions(false);
        if (positionHistorique >= 0) montrerPage(historique.get(positionHistorique));
        afficherFiche();
    }

    private void retourFormulaire() {
        if (confirmerSortieFormulaire()) abandonnerFormulaire();
    }

    private void naviguerHistorique(int sens) {
        if (chargementEnCours) return;
        if (titreFormulaire != null) {
            if (sens < 0) retourFormulaire();
            return;
        }
        if (actionEnCours) return;
        int cible = positionHistorique + sens;
        if (cible < 0 || cible >= historique.size()) return;
        positionHistorique = cible;
        montrerPage(historique.get(cible));
    }

    private void ouvrirAgendaDepuisNavigation() {
        if (chargementEnCours || (actionEnCours && titreFormulaire == null)) return;
        if (titreFormulaire != null) {
            if (!confirmerSortieFormulaire()) return;
            abandonnerFormulaire();
        }
        afficherPanneauRendezVous();
    }

    private Label texte(String contenu, int taille, String couleur, boolean gras) {
        Label label = new Label(contenu);
        label.setStyle("-fx-font-size: " + taille + "px; -fx-text-fill: " + couleur
                + "; -fx-font-weight: " + (gras ? "bold" : "normal") + ";");
        return label;
    }

    private Button bouton(String titre, boolean clair) {
        Button bouton = new Button(titre);
        bouton.setStyle("-fx-background-color: " + (clair ? "white" : BLEU)
                + "; -fx-text-fill: " + (clair ? BLEU : "white")
                + "; -fx-font-weight: bold; -fx-background-radius: 8;"
                + "-fx-border-radius: 8; -fx-border-color: " + (clair ? "#CFE2E5" : BLEU) + ";"
                + "-fx-padding: 8 15 8 15; -fx-cursor: hand;");
        return bouton;
    }

    private void creerCalendrier(String statut, String nom, Calendar.Style style,
                                 CalendarSource source) {
        Calendar calendrier = new Calendar(nom);
        calendrier.setStyle(style);
        calendrier.setReadOnly(true);
        calendriers.put(statut, calendrier);
        source.getCalendars().add(calendrier);
    }

    // JDBC hors du thread JavaFX ; mise à jour visuelle sur le thread JavaFX.
    private void chargerRendezVous() {
        if (chargementEnCours) return;
        chargementEnCours = true;
        verrouillerActions(true);
        information.setText("Chargement des rendez-vous…");
        Thread thread = new Thread(() -> {
            try {
                List<RendezVousDTO> liste = controller.afficherTous();
                List<RendezVousDTO> file = controller.afficherFileAttente();
                List<IndisponibiliteDTO> blocages = indispoController.lister();
                Map<Long, String> patients = new HashMap<>();
                for (PersonneOptionDTO p : referentiel.listerPatients()) patients.put(p.id(), p.nomComplet());
                Map<Long, String> medecins = new HashMap<>();
                for (PersonneOptionDTO m : referentiel.listerMedecins()) medecins.put(m.id(), m.nomComplet());
                Platform.runLater(() -> {
                    try {
                        rendezVous = List.copyOf(liste);
                        attente = List.copyOf(file);
                        indisponibilites = List.copyOf(blocages);
                        nomsPatients = Map.copyOf(patients);
                        nomsMedecins = Map.copyOf(medecins);
                        if (idMedecinConnecte > 0) marqueProfil.setText("DENTALSOFT / MÉDECIN • " + nomMedecin(idMedecinConnecte));
                        actualiserFiltre();
                        afficherRendezVous();
                        if (panneauAccueil != null) actualiserPatients();
                        if (panneauFile != null) actualiserFile();
                        if (panneauIndispo != null) actualiserIndisponibilites();
                        information.setText("Agenda synchronisé • "
                                + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                    } catch (RuntimeException e) {
                        information.setText("Impossible d’afficher les rendez-vous.");
                        e.printStackTrace();
                    } finally {
                        finChargement();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    information.setText("Échec de la synchronisation • Vérifie MySQL (données non actualisées).");
                    finChargement();
                });
                e.printStackTrace();
            }
        }, "agenda-mysql");
        thread.setDaemon(true);
        thread.start();
    }

    private void finChargement() {
        chargementEnCours = false;
        verrouillerActions(false);
        afficherFiche();
        if (panneauFile != null) actualiserFile();
    }

    private String patient(RendezVousDTO rdv) {
        return nomsPatients.getOrDefault(rdv.idPatient(), "Patient #" + rdv.idPatient());
    }

    private String medecin(RendezVousDTO rdv) {
        return nomsMedecins.getOrDefault(rdv.idMedecin(), "Médecin #" + rdv.idMedecin());
    }

    private void actualiserFiltre() {
        PersonneOptionDTO selection = filtreMedecin.getValue();
        long id = premierFiltre ? idMedecinConnecte : (selection == null ? 0 : selection.id());
        premierFiltre = false;
        miseAJourFiltre = true;
        try {
            Map<Long, String> choix = new HashMap<>(nomsMedecins);
            for (RendezVousDTO rdv : rendezVous) choix.putIfAbsent(rdv.idMedecin(), medecin(rdv));
            List<PersonneOptionDTO> options = new ArrayList<>();
            options.add(new PersonneOptionDTO(0, TOUS));
            choix.entrySet().stream().sorted(Map.Entry.comparingByValue())
                    .forEach(e -> options.add(new PersonneOptionDTO(e.getKey(), e.getValue())));
            filtreMedecin.getItems().setAll(options);
            filtreMedecin.setValue(options.stream().filter(m -> m.id() == id)
                    .findFirst().orElse(options.getFirst()));
        } finally {
            miseAJourFiltre = false;
        }
    }

    private void afficherMedecinSiNecessaire(long id) {
        PersonneOptionDTO filtre = filtreMedecin.getValue();
        if (filtre != null && filtre.id() != 0 && filtre.id() != id) {
            filtreMedecin.getItems().stream().filter(m -> m.id() == id).findFirst().ifPresent(filtreMedecin::setValue);
        }
    }

    private List<RendezVousDTO> rendezVousVisibles() {
        PersonneOptionDTO selection = filtreMedecin.getValue();
        return rendezVous.stream().filter(r -> selection == null || selection.id() == 0
                || selection.id() == r.idMedecin()).toList();
    }

    private void afficherRendezVous() {
        List<RendezVousDTO> visibles = rendezVousVisibles();
        calendriers.values().forEach(Calendar::clear);
        for (RendezVousDTO rdv : visibles) {
            String titre = patient(rdv) + " • " + (rdv.motif() == null || rdv.motif().isBlank()
                    ? "Rendez-vous" : rdv.motif());
            if (aDeplacer(rdv)) titre = "⚠ " + titre;
            Entry<RendezVousDTO> entry = new Entry<>(titre);
            entry.setId(String.valueOf(rdv.idRdv()));
            entry.setInterval(rdv.debut(), rdv.fin());
            entry.setUserObject(rdv);
            calendriers.getOrDefault(rdv.statut(), calendriers.get("PLANIFIE")).addEntry(entry);
        }
        PersonneOptionDTO selection = filtreMedecin.getValue();
        for (IndisponibiliteDTO i : indisponibilites) {
            if (selection != null && selection.id() != 0 && selection.id() != i.idMedecin()) continue;
            Entry<IndisponibiliteDTO> entree = new Entry<>("Absent • " + nomMedecin(i.idMedecin()));
            entree.setId("indispo-" + i.id());
            entree.setInterval(i.debut(), i.fin());
            entree.setUserObject(i);
            calendriers.get("INDISPONIBLE").addEntry(entree);
        }
        if (visibles.stream().noneMatch(r -> java.util.Objects.equals(idSelectionne, r.idRdv()))) {
            idSelectionne = null;
        }
        actualiserListeJour();
        afficherFiche();
    }

    private ScrollPane creerPanneauLateral() {
        titreJour = texte("Rendez-vous du jour", 16, TEXTE, true);
        listeJour = new ListView<>();
        listeJour.setPrefHeight(175);
        listeJour.setPlaceholder(texte("Aucun rendez-vous à cette date", 12, GRIS, false));
        listeJour.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(RendezVousDTO rdv, boolean vide) {
                super.updateItem(rdv, vide);
                setText(vide || rdv == null ? null : (toutesDates != null && toutesDates.isSelected() ? rdv.debut().format(dateHeure) : rdv.debut().format(heure)) + "  •  " + (aDeplacer(rdv) ? "À DÉPLACER • " : "") + patient(rdv));
            }
        });
        listeJour.getSelectionModel().selectedItemProperty().addListener((obs, ancien, rdv) -> {
            if (!miseAJourListe && rdv != null) {
                idSelectionne = rdv.idRdv();
                afficherFiche();
            }
        });
        rechercheRdv = new TextField();
        rechercheRdv.setPromptText("Patient, médecin, motif, statut ou ID…");
        toutesDates = new javafx.scene.control.CheckBox("Toutes les dates");
        rechercheRdv.textProperty().addListener((o,a,n) -> actualiserListeJour());
        toutesDates.selectedProperty().addListener((o,a,n) -> { listeJour.refresh(); actualiserListeJour(); });
        fiche = new VBox(8);
        VBox contenu = new VBox(12, titreJour,
                texte("Sélectionnez un rendez-vous dans la liste ou le calendrier.", 12, GRIS, false),
                rechercheRdv, toutesDates, listeJour, new Separator(), fiche);
        ((Label) contenu.getChildren().get(1)).setWrapText(true);
        contenu.setPadding(new Insets(14));
        ScrollPane scroll = new ScrollPane(contenu);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(310);
        scroll.setMinWidth(260);
        scroll.setStyle(CARTE);
        afficherFiche();
        return scroll;
    }

    private void actualiserListeJour() {
        if (listeJour == null) return;
        LocalDate date = calendarView.getDate();
        boolean toutes = toutesDates != null && toutesDates.isSelected();
        String q = rechercheRdv == null ? "" : normaliserRecherche(rechercheRdv.getText());
        titreJour.setText(toutes ? "Tous les rendez-vous" : "Rendez-vous • " + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        List<RendezVousDTO> jour = rendezVousVisibles().stream()
                .filter(r -> toutes || r.debut().toLocalDate().equals(date))
                .filter(r -> normaliserRecherche(patient(r) + " " + medecin(r) + " " + r.motif() + " " + r.statut() + " " + r.idRdv()).contains(q))
                .sorted(Comparator.comparing(RendezVousDTO::debut)).toList();
        miseAJourListe = true;
        try {
            listeJour.getItems().setAll(jour);
            listeJour.getSelectionModel().clearSelection();
            jour.stream().filter(r -> java.util.Objects.equals(idSelectionne, r.idRdv()))
                    .findFirst().ifPresent(r -> listeJour.getSelectionModel().select(r));
        } finally { miseAJourListe = false; }
    }

    private void afficherFiche() {
        if (fiche == null) return;
        fiche.getChildren().clear();
        fiche.getChildren().add(texte("FICHE RENDEZ-VOUS", 11, BLEU, true));
        RendezVousDTO rdv = rendezVousVisibles().stream()
                .filter(r -> java.util.Objects.equals(idSelectionne, r.idRdv())).findFirst().orElse(null);
        if (rdv == null) {
            Label vide = texte("Choisissez un rendez-vous pour consulter ses détails et ses actions.", 13, GRIS, false);
            vide.setWrapText(true);
            fiche.getChildren().add(vide);
            if (idMedecinConnecte > 0) {
                fiche.getChildren().add(new Separator());
                fiche.getChildren().add(texte("MON PROCHAIN PATIENT", 12, BLEU, true));
                RendezVousDTO enCours = rendezVous.stream().filter(r -> r.idMedecin() == idMedecinConnecte && "EN_COURS".equals(r.statut())).findFirst().orElse(null);
                RendezVousDTO prochain = enCours != null ? enCours : attente.stream().filter(r -> r.idMedecin() == idMedecinConnecte).findFirst().orElse(null);
                if (prochain != null) {
                    Label nomPatient = texte(patient(prochain), 17, TEXTE, true); nomPatient.setWrapText(true);
                    fiche.getChildren().addAll(nomPatient, texte(enCours != null ? "Consultation en cours" : "En salle d’attente", 12, GRIS, false));
                } else {
                    fiche.getChildren().add(texte("Aucun patient en attente.", 12, GRIS, false));
                }
                Button voirFile = bouton("Voir ma salle d’attente", false);
                voirFile.setMaxWidth(Double.MAX_VALUE);
                voirFile.setDisable(actionEnCours || chargementEnCours);
                voirFile.setOnAction(e -> { ouvrirFileAttente(); if (filtreFile != null) { filtreFile.getItems().stream().filter(m -> m.id() == idMedecinConnecte).findFirst().ifPresent(filtreFile::setValue); } });
                fiche.getChildren().add(voirFile);
            }
            return;
        }
        Label nom = texte(patient(rdv), 20, TEXTE, true);
        nom.setWrapText(true);
        fiche.getChildren().addAll(nom, texte("RDV #" + rdv.idRdv(), 11, GRIS, false));
        ajouterDetail("Médecin", medecin(rdv));
        ajouterDetail("Début", rdv.debut().format(dateHeure));
        ajouterDetail("Fin", rdv.fin().format(dateHeure));
        ajouterDetail("Motif", rdv.motif() == null || rdv.motif().isBlank() ? "Non renseigné" : rdv.motif());
        ajouterDetail("Statut", rdv.statut());
        if (aDeplacer(rdv)) {
            Label alerte = texte("À DÉPLACER : le médecin est indisponible sur ce créneau.", 13, "#BE3555", true);
            alerte.setWrapText(true);
            fiche.getChildren().add(alerte);
        }
        fiche.getChildren().add(new Separator());
        String statut = rdv.statut();
        boolean planifie = "PLANIFIE".equals(statut);
        boolean aVenir = planifie || "CONFIRME".equals(statut);
        ajouterAction("Confirmer", planifie, rdv, "confirmer");
        Button deplacer = bouton("Déplacer le rendez-vous", true);
        deplacer.setMaxWidth(Double.MAX_VALUE);
        deplacer.setDisable(!aVenir || chargementEnCours || actionEnCours);
        deplacer.setOnAction(e -> ouvrirDeplacement(rdv));
        fiche.getChildren().add(deplacer);
        Button modifier = bouton("Modifier le rendez-vous", true);
        modifier.setMaxWidth(Double.MAX_VALUE);
        modifier.setDisable(!aVenir || chargementEnCours || actionEnCours);
        modifier.setOnAction(e -> ouvrirFormulaireRdv(null, rdv));
        fiche.getChildren().add(modifier);
        ajouterAction("Enregistrer l’arrivée", arriveeAutorisee(rdv), rdv, "arrivee");
        ajouterAction("Annuler le rendez-vous", aVenir, rdv, "annuler");
        ajouterAction("Patient absent", aVenir && !rdv.fin().isAfter(java.time.LocalDateTime.now()), rdv, "absent");
    }

    private void ajouterDetail(String titre, String valeur) {
        Label label = texte(valeur, 13, TEXTE, true);
        label.setWrapText(true);
        fiche.getChildren().addAll(texte(titre, 11, GRIS, false), label);
    }

    private void ajouterAction(String titre, boolean autorise, RendezVousDTO rdv, String action) {
        Button b = bouton(titre, !"arrivee".equals(action));
        b.setMaxWidth(Double.MAX_VALUE);
        b.setDisable(!autorise || chargementEnCours || actionEnCours);
        b.setOnAction(e -> executerAction(rdv, action, titre));
        fiche.getChildren().add(b);
    }

    private void executerAction(RendezVousDTO rdv, String action, String titre) {
        if (actionEnCours || chargementEnCours) return;
        if ("arrivee".equals(action) && !arriveeAutorisee(rdv)) {
            afficherFiche();
            return;
        }
        actionEnCours = true;
        verrouillerActions(true);
        afficherFiche();
        SwingUtilities.invokeLater(() -> {
            int choix = JOptionPane.showConfirmDialog(this, titre + " pour ce rendez-vous ?",
                    "DentalSoft", JOptionPane.YES_NO_OPTION);
            if (choix != JOptionPane.YES_OPTION) {
                Platform.runLater(() -> { actionEnCours = false; verrouillerActions(false); afficherFiche(); });
                return;
            }
            Thread travail = new Thread(() -> {
                String message;
                try {
                    boolean ok = switch (action) {
                        case "confirmer" -> controller.confirmer(rdv.idRdv());
                        case "arrivee" -> controller.enregistrerArrivee(rdv.idRdv());
                        case "annuler" -> controller.annuler(rdv.idRdv());
                        case "absent" -> controller.marquerAbsent(rdv.idRdv());
                        default -> false;
                    };
                    message = ok ? "Modification enregistrée." : "Action refusée par les règles de gestion.";
                } catch (Exception ex) {
                    message = "Impossible d’enregistrer la modification. Vérifiez la connexion.";
                    ex.printStackTrace();
                }
                String resultat = message;
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, resultat, "DentalSoft", JOptionPane.PLAIN_MESSAGE);
                    Platform.runLater(() -> { actionEnCours = false; chargerRendezVous(); });
                });
            }, "agenda-action");
            travail.setDaemon(true);
            travail.start();
        });
    }

    private void verrouillerActions(boolean verrouille) {
        actualiser.setDisable(verrouille);
        if (indispo != null) indispo.setDisable(verrouille);
        if (panneauIndispo != null) panneauIndispo.setDisable(verrouille);
        nouveau.setDisable(verrouille);
        fileAttente.setDisable(verrouille);
        accueil.setDisable(verrouille);
        if (panneauAccueil != null) panneauAccueil.setDisable(verrouille);
        if (panneauFile != null) panneauFile.setDisable(verrouille);
        filtreMedecin.setDisable(verrouille);
        if (listeJour != null) listeJour.setDisable(verrouille);
        if (rechercheRdv != null) rechercheRdv.setDisable(verrouille);
        if (toutesDates != null) toutesDates.setDisable(verrouille);
        if (fiche != null) fiche.setDisable(verrouille);
        actualiserNavigation();
    }

    // Recherche des dossiers déjà présents dans le référentiel Patients.
    private void ouvrirAccueil() {
        if (chargementEnCours || actionEnCours) return;
        if (panneauAccueil == null) panneauAccueil = creerPanneauAccueil();
        afficherPage(panneauAccueil);
        BorderPane.setMargin(panneauAccueil, new Insets(12, 0, 0, 12));
        actualiserPatients();
        recherchePatient.requestFocus();
    }

    // Le formulaire reste dans le panneau droit. Les autres actions sont
    // suspendues jusqu’au retour ou à la fin de la création du patient.
    private void ouvrirNouveauPatient() {
        if (chargementEnCours || actionEnCours) return;
        actionEnCours = true; verrouillerActions(true);
        SwingUtilities.invokeLater(() -> {
            try {
                var patient = patientBridge.nouveauPatient(this);
                Platform.runLater(() -> {
                    if (patient.isPresent()) patientEnregistre(patient.get());
                    else retourAccueilPatient();
                });
            } catch (RuntimeException e) {
                Platform.runLater(() -> { retourAccueilPatient(); messageAccueil.setText(e.getMessage()); });
            }
        });
    }

    private void retourAccueilPatient() {
        actionEnCours = false;
        verrouillerActions(false);
        afficherFiche();
        messageAccueil.setText("");
        ouvrirAccueil();
    }

    private void patientEnregistre(PersonneOptionDTO patient) {
        // L’INSERT a réussi : afficher immédiatement le dossier créé,
        // puis recharger la liste depuis MySQL.
        Map<Long, String> patients = new HashMap<>(nomsPatients);
        patients.put(patient.id(), patient.nomComplet());
        nomsPatients = Map.copyOf(patients);
        retourAccueilPatient();
        recherchePatient.clear();
        actualiserPatients();
        resultatsPatients.getItems().stream()
                .filter(p -> p.id() == patient.id()).findFirst().ifPresent(p -> {
                    resultatsPatients.getSelectionModel().select(p);
                    resultatsPatients.scrollTo(p);
                });
        messageAccueil.setText("Patient enregistré : " + patient.nomComplet()
                + " (dossier #" + patient.id() + ")");
        chargerRendezVous();
    }

    private void afficherPanneauRendezVous() {
        afficherPage(panneauRendezVous);
    }

    private ScrollPane creerPanneauAccueil() {
        Button retour = bouton("Retour aux rendez-vous", true);
        retour.setMaxWidth(Double.MAX_VALUE);
        retour.setOnAction(e -> afficherPanneauRendezVous());
        Label titre = texte("Accueil patient", 20, TEXTE, true);
        Label aide = texte("Recherchez un dossier existant par nom ou prénom.", 12, GRIS, false);
        aide.setWrapText(true);
        recherchePatient = new TextField();
        recherchePatient.setPromptText("Nom ou prénom…");
        recherchePatient.setStyle("-fx-background-color: white; -fx-border-color: #CFE2E5;"
                + "-fx-border-radius: 7; -fx-background-radius: 7; -fx-padding: 10;");
        resultatsPatients = new ListView<>();
        resultatsPatients.setPrefHeight(170);
        resultatsPatients.setPlaceholder(texte("Aucun patient trouvé", 12, GRIS, false));
        resultatsPatients.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(PersonneOptionDTO p, boolean vide) {
                super.updateItem(p, vide);
                setText(vide || p == null ? null : p.nomComplet() + "  •  #" + p.id());
            }
        });
        resumePatient = texte("Sélectionnez un patient", 13, TEXTE, true);
        resumePatient.setWrapText(true);
        rendezVousPatient = new ListView<>();
        rendezVousPatient.setPrefHeight(210);
        rendezVousPatient.setPlaceholder(texte("Aucun rendez-vous à afficher", 12, GRIS, false));
        rendezVousPatient.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(RendezVousDTO rdv, boolean vide) {
                super.updateItem(rdv, vide);
                setText(vide || rdv == null ? null : rdv.debut().format(dateHeure)
                        + "  •  " + rdv.statut() + "\n" + medecin(rdv));
            }
        });
        voirRendezVous = bouton("Consulter le rendez-vous", false);
        voirRendezVous.setMaxWidth(Double.MAX_VALUE);
        voirRendezVous.setDisable(true);
        voirRendezVous.setOnAction(e -> consulterRendezVousPatient());
        recherchePatient.textProperty().addListener((obs, avant, apres) -> actualiserPatients());
        resultatsPatients.getSelectionModel().selectedItemProperty().addListener((obs, avant, apres) -> {
            if (!miseAJourPatients) actualiserRendezVousPatient();
        });
        enregistrerArriveePatient = bouton("Enregistrer l’arrivée", false);
        enregistrerArriveePatient.setMaxWidth(Double.MAX_VALUE);
        enregistrerArriveePatient.setDisable(true);
        enregistrerArriveePatient.setOnAction(e -> enregistrerArriveeDepuisAccueil());
        aideArrivee = texte("Sélectionnez un rendez-vous du jour.", 12, GRIS, false);
        aideArrivee.setWrapText(true);
        rendezVousPatient.getSelectionModel().selectedItemProperty().addListener((obs, avant, apres) -> {
            voirRendezVous.setDisable(apres == null);
            actualiserActionArrivee();
        });
        planifierPatient = bouton("+ Planifier un rendez-vous", false);
        planifierPatient.setMaxWidth(Double.MAX_VALUE);
        planifierPatient.setDisable(true);
        planifierPatient.setOnAction(e -> {
            PersonneOptionDTO p = resultatsPatients.getSelectionModel().getSelectedItem();
            if (p != null) ouvrirPlanificationPatient(p);
        });
        accueilSansRdv = bouton("Patient sans rendez-vous", true);
        accueilSansRdv.setMaxWidth(Double.MAX_VALUE);
        accueilSansRdv.setDisable(true);
        accueilSansRdv.setOnAction(e -> {
            PersonneOptionDTO p = resultatsPatients.getSelectionModel().getSelectedItem();
            if (p != null) ouvrirAccueilSansRdv(p);
        });
        Button nouveauPatient = bouton("+ Nouveau patient", false);
        nouveauPatient.setMaxWidth(Double.MAX_VALUE);
        nouveauPatient.setOnAction(e -> ouvrirNouveauPatient());
        messageAccueil = texte("", 12, BLEU, true);
        messageAccueil.setWrapText(true);
        messageAccueil.visibleProperty().bind(messageAccueil.textProperty().isNotEmpty());
        messageAccueil.managedProperty().bind(messageAccueil.visibleProperty());
        VBox contenu = new VBox(10, retour, new Separator(), titre, aide, recherchePatient,
                resultatsPatients, nouveauPatient, messageAccueil, new Separator(),
                resumePatient, planifierPatient, accueilSansRdv, rendezVousPatient, aideArrivee,
                enregistrerArriveePatient, voirRendezVous);
        contenu.setPadding(new Insets(14));
        ScrollPane scroll = new ScrollPane(contenu);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(335);
        scroll.setMinWidth(280);
        scroll.setStyle(CARTE);
        return scroll;
    }

    private String normaliserRecherche(String texte) {
        return java.text.Normalizer.normalize(texte, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT).trim();
    }

    private void actualiserPatients() {
        if (resultatsPatients == null) return;
        PersonneOptionDTO selection = resultatsPatients.getSelectionModel().getSelectedItem();
        String recherche = normaliserRecherche(recherchePatient.getText());
        String[] mots = recherche.split("\\s+");
        List<PersonneOptionDTO> patients = nomsPatients.entrySet().stream()
                .map(e -> new PersonneOptionDTO(e.getKey(), e.getValue()))
                .filter(p -> java.util.Arrays.stream(mots).allMatch(m ->
                        normaliserRecherche(p.nomComplet()).contains(m)))
                .sorted(Comparator.comparing(PersonneOptionDTO::nomComplet).thenComparingLong(PersonneOptionDTO::id))
                .toList();
        miseAJourPatients = true;
        try {
            resultatsPatients.getItems().setAll(patients);
            resultatsPatients.getSelectionModel().clearSelection();
            if (selection != null) patients.stream().filter(p -> p.id() == selection.id())
                    .findFirst().ifPresent(p -> {
                        resultatsPatients.getSelectionModel().select(p);
                        resultatsPatients.scrollTo(p);
                    });
        } finally { miseAJourPatients = false; }
        actualiserRendezVousPatient();
    }

    private void actualiserRendezVousPatient() {
        PersonneOptionDTO p = resultatsPatients.getSelectionModel().getSelectedItem();
        RendezVousDTO ancienneSelection = rendezVousPatient.getSelectionModel().getSelectedItem();
        rendezVousPatient.getSelectionModel().clearSelection();
        planifierPatient.setDisable(p == null);
        accueilSansRdv.setDisable(p == null);
        if (p == null) {
            resumePatient.setText("Sélectionnez un patient");
            rendezVousPatient.getItems().clear();
        } else {
            resumePatient.setText(p.nomComplet() + " — Rendez-vous");
            rendezVousPatient.getItems().setAll(rendezVous.stream()
                    .filter(r -> r.idPatient() == p.id())
                    .sorted(Comparator.comparing(RendezVousDTO::debut).reversed()).toList());
            if (ancienneSelection != null && ancienneSelection.idPatient() == p.id()) {
                rendezVousPatient.getItems().stream()
                        .filter(r -> r.idRdv() == ancienneSelection.idRdv())
                        .findFirst().ifPresent(r -> rendezVousPatient.getSelectionModel().select(r));
            }
        }
        voirRendezVous.setDisable(rendezVousPatient.getSelectionModel().getSelectedItem() == null);
        actualiserActionArrivee();
    }

    // Un patient avec RDV peut être accueilli le jour de son rendez-vous.
    private boolean arriveeAutorisee(RendezVousDTO rdv) {
        return rdv != null && !aDeplacer(rdv) && rdv.debut().toLocalDate().equals(LocalDate.now())
                && ("PLANIFIE".equals(rdv.statut()) || "CONFIRME".equals(rdv.statut()));
    }

    private void actualiserActionArrivee() {
        if (enregistrerArriveePatient == null || aideArrivee == null) return;
        RendezVousDTO rdv = rendezVousPatient.getSelectionModel().getSelectedItem();
        enregistrerArriveePatient.setDisable(!arriveeAutorisee(rdv));
        if (rdv == null) {
            aideArrivee.setText("Sélectionnez un rendez-vous du jour.");
        } else if ("ARRIVE".equals(rdv.statut())) {
            aideArrivee.setText("Ce patient est déjà dans la file d’attente.");
        } else if (!rdv.debut().toLocalDate().equals(LocalDate.now())) {
            aideArrivee.setText("L’arrivée est réservée aux rendez-vous du jour.");
        } else if (aDeplacer(rdv)) {
            aideArrivee.setText("Médecin indisponible : déplacez le rendez-vous.");
        } else if (!arriveeAutorisee(rdv)) {
            aideArrivee.setText("Arrivée impossible pour ce statut : " + rdv.statut());
        } else {
            aideArrivee.setText("Le patient est présent ? Enregistrez son arrivée.");
        }
    }

    private void enregistrerArriveeDepuisAccueil() {
        if (chargementEnCours || actionEnCours) return;
        RendezVousDTO rdv = rendezVousPatient.getSelectionModel().getSelectedItem();
        if (!arriveeAutorisee(rdv)) {
            actualiserActionArrivee();
            return;
        }
        actionEnCours = true;
        verrouillerActions(true);
        messageAccueil.setText("Enregistrement de l’arrivée…");
        javafx.concurrent.Task<Boolean> travail = new javafx.concurrent.Task<>() {
            @Override protected Boolean call() throws Exception {
                return controller.enregistrerArrivee(rdv.idRdv());
            }
        };
        travail.setOnSucceeded(e -> {
            actionEnCours = false;
            messageAccueil.setText(Boolean.TRUE.equals(travail.getValue())
                    ? "Arrivée enregistrée : le patient est dans la file d’attente."
                    : "Arrivée refusée : vérifiez le statut du rendez-vous.");
            chargerRendezVous();
        });
        travail.setOnFailed(e -> {
            actionEnCours = false;
            messageAccueil.setText("Impossible de confirmer l’arrivée. Vérifiez MySQL et actualisez.");
            if (travail.getException() != null) travail.getException().printStackTrace();
            chargerRendezVous();
        });
        Thread thread = new Thread(travail, "agenda-arrivee-patient");
        thread.setDaemon(true);
        thread.start();
    }

    // Accueil immédiat : un seul INSERT transactionnel crée le RDV déjà arrivé.
    private void ouvrirAccueilSansRdv(PersonneOptionDTO patientChoisi) {
        if (chargementEnCours || actionEnCours) return;
        actionEnCours = true;
        verrouillerActions(true);
        Button retour = bouton("Retour à l’accueil", true);
        retour.setMaxWidth(Double.MAX_VALUE);
        retour.setOnAction(e -> retourFormulaire());
        ComboBox<PersonneOptionDTO> medecin = new ComboBox<>();
        medecin.getItems().setAll(nomsMedecins.entrySet().stream()
                .map(e -> new PersonneOptionDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(PersonneOptionDTO::nomComplet)
                        .thenComparingLong(PersonneOptionDTO::id)).toList());
        medecin.setPromptText("Choisir un médecin");
        medecin.setMaxWidth(Double.MAX_VALUE);
        if (filtreMedecin.getValue() != null) medecin.getItems().stream().filter(m -> m.id() == filtreMedecin.getValue().id()).findFirst().ifPresent(medecin::setValue);
        ComboBox<Integer> duree = new ComboBox<>();
        duree.getItems().setAll(15, 30, 45, 60, 75, 90, 105, 120);
        duree.setValue(30);
        duree.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.control.TextArea motif = new javafx.scene.control.TextArea();
        motif.setPromptText("Motif de la visite");
        motif.setPrefRowCount(3);
        motif.setWrapText(true);
        Label aide = texte("Créneau immédiat à partir de l’heure d’enregistrement. "
                + "Si le médecin est occupé, choisissez un autre médecin ou planifiez un RDV.", 12, GRIS, false);
        aide.setWrapText(true);
        Label nom = texte(patientChoisi.nomComplet(), 17, TEXTE, true);
        nom.setWrapText(true);
        Label message = texte("", 12, "#BE3555", false);
        message.setWrapText(true);
        Button enregistrer = bouton("Ajouter à la file d’attente", false);
        enregistrer.setMaxWidth(Double.MAX_VALUE);
        enregistrer.setDisable(medecin.getItems().isEmpty());
        VBox contenu = new VBox(10, retour, new Separator(),
                texte("Patient sans rendez-vous", 19, TEXTE, true), nom,
                texte("Dossier #" + patientChoisi.id(), 11, GRIS, false), aide,
                new Separator(), texte("Médecin *", 13, TEXTE, true), medecin,
                texte("Durée (minutes) *", 13, TEXTE, true), duree,
                texte("Motif de la visite", 13, TEXTE, true), motif,
                texte("Statut initial : ARRIVE", 12, BLEU, true), message, enregistrer);
        contenu.setPadding(new Insets(14));
        ScrollPane formulaire = new ScrollPane(contenu);
        formulaire.setFitToWidth(true);
        formulaire.setPrefWidth(335);
        formulaire.setMinWidth(280);
        formulaire.setStyle(CARTE);
        afficherFormulaire(formulaire, "Patient sans rendez-vous", contenu::isDisable);
        contenu.disableProperty().addListener((o,a,n) -> actualiserNavigation());
        enregistrer.setOnAction(e -> {
            PersonneOptionDTO m = medecin.getValue();
            Integer minutes = duree.getValue();
            if (m == null || minutes == null) {
                message.setText("Choisissez le médecin et la durée.");
                return;
            }
            String texteMotif = motif.getText().trim();
            contenu.setDisable(true);
            message.setText("Vérification et enregistrement…");
            javafx.concurrent.Task<Long> travail = new javafx.concurrent.Task<>() {
                @Override protected Long call() throws Exception {
                    return sansRdv.accueillir(patientChoisi.id(), m.id(), minutes, texteMotif);
                }
            };
            travail.setOnSucceeded(ev -> {
                retourAccueilPatient();
                afficherMedecinSiNecessaire(m.id());
                calendarView.setDate(LocalDate.now());
                messageAccueil.setText("Arrivée enregistrée : " + patientChoisi.nomComplet()
                        + " • RDV #" + travail.getValue() + " • File d’attente.");
                chargerRendezVous();
            });
            travail.setOnFailed(ev -> {
                contenu.setDisable(false);
                Throwable ex = travail.getException();
                message.setText(ex instanceof IllegalArgumentException && ex.getMessage() != null
                        ? ex.getMessage() : "Enregistrement impossible. Actualisez avant de réessayer.");
                if (ex != null) ex.printStackTrace();
            });
            Thread thread = new Thread(travail, "agenda-accueil-sans-rdv");
            thread.setDaemon(true);
            thread.start();
        });
    }

    // Planification depuis l’accueil : le patient reste fixé par son identifiant.
    private void ouvrirPlanificationPatient(PersonneOptionDTO patientChoisi) {
        ouvrirFormulaireRdv(patientChoisi, null);
    }

    // Formulaire unique : création générale, création depuis l'accueil, modification.
    private void ouvrirFormulaireRdv(PersonneOptionDTO patientChoisi, RendezVousDTO rdv) {
        ouvrirFormulaireRdv(patientChoisi, rdv, null);
    }

    private void ouvrirFormulaireRdv(PersonneOptionDTO patientChoisi, RendezVousDTO rdv,
                                      LocalDateTime creneau) {
        if (chargementEnCours || actionEnCours) return;
        actionEnCours = true;
        verrouillerActions(true);
        boolean edition = rdv != null;
        boolean depuisAccueil = patientChoisi != null && !edition;
        Button retour = bouton("Retour / Annuler", true);
        retour.setMaxWidth(Double.MAX_VALUE);
        ComboBox<PersonneOptionDTO> choixPatient = new ComboBox<>();
        choixPatient.getItems().setAll(nomsPatients.entrySet().stream()
                .map(e -> new PersonneOptionDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(PersonneOptionDTO::nomComplet).thenComparingLong(PersonneOptionDTO::id)).toList());
        choixPatient.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(PersonneOptionDTO p, boolean vide) {
                super.updateItem(p,vide); setText(vide || p==null ? null : p.nomComplet()+" • #"+p.id());
            }
        });
        choixPatient.setPromptText("Choisir un patient");
        choixPatient.setMaxWidth(Double.MAX_VALUE);
        if (edition) choixPatient.setValue(new PersonneOptionDTO(rdv.idPatient(), patient(rdv)));
        else if (patientChoisi != null) choixPatient.setValue(patientChoisi);
        choixPatient.setDisable(edition || depuisAccueil);
        ComboBox<PersonneOptionDTO> medecin = new ComboBox<>();
        medecin.getItems().setAll(nomsMedecins.entrySet().stream()
                .map(e -> new PersonneOptionDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(PersonneOptionDTO::nomComplet).thenComparingLong(PersonneOptionDTO::id)).toList());
        medecin.setPromptText("Choisir un médecin");
        medecin.setMaxWidth(Double.MAX_VALUE);
        if (edition) medecin.getItems().stream().filter(m -> m.id()==rdv.idMedecin()).findFirst().ifPresent(medecin::setValue);
        else if (filtreMedecin.getValue() != null) medecin.getItems().stream().filter(m -> m.id()==filtreMedecin.getValue().id()).findFirst().ifPresent(medecin::setValue);
        java.time.LocalDateTime maintenant = java.time.LocalDateTime.now();
        java.time.LocalDateTime initial = maintenant.plusHours(1).withMinute(0).withSecond(0).withNano(0);
        LocalDate jour = calendarView.getDate();
        if (jour != null && jour.isAfter(maintenant.toLocalDate())) initial = jour.atTime(9,0);
        if (creneau != null && !edition) initial = creneau;
        if (edition) initial = rdv.debut();
        java.time.format.DateTimeFormatter format = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT);
        TextField debutChamp = new TextField(initial.format(format));
        TextField finChamp = new TextField((edition ? rdv.fin() : initial.plusMinutes(30)).format(format));
        javafx.scene.control.TextArea motif = new javafx.scene.control.TextArea(edition && rdv.motif()!=null ? rdv.motif() : "");
        motif.setPromptText("Motif de consultation"); motif.setPrefRowCount(3); motif.setWrapText(true);
        Label message = texte("", 12, "#BE3555", false); message.setWrapText(true);
        Button enregistrer = bouton(edition ? "Enregistrer les modifications" : "Enregistrer le rendez-vous", false);
        enregistrer.setMaxWidth(Double.MAX_VALUE);
        VBox contenu = new VBox(10, retour, new Separator(),
                texte(edition ? "Modifier le rendez-vous" : "Nouveau rendez-vous", 20, TEXTE, true),
                texte("Patient *", 13, TEXTE, true), choixPatient,
                texte("Médecin *", 13, TEXTE, true), medecin,
                texte("Début (JJ/MM/AAAA HH:mm) *", 13, TEXTE, true), debutChamp,
                texte("Fin (JJ/MM/AAAA HH:mm) *", 13, TEXTE, true), finChamp,
                texte("Motif de consultation", 13, TEXTE, true), motif,
                texte("Statut : " + (edition ? rdv.statut() : "PLANIFIE"), 12, BLEU, true), message, enregistrer);
        contenu.setPadding(new Insets(14));
        ScrollPane formulaire = new ScrollPane(contenu); formulaire.setFitToWidth(true);
        formulaire.setPrefWidth(335); formulaire.setMinWidth(260); formulaire.setStyle(CARTE);
        afficherFormulaire(formulaire, edition ? "Modifier le rendez-vous" : "Nouveau rendez-vous", contenu::isDisable);
        contenu.disableProperty().addListener((o,a,n) -> actualiserNavigation());
        retour.setOnAction(e -> retourFormulaire());
        enregistrer.setOnAction(e -> {
            PersonneOptionDTO p=choixPatient.getValue(), m=medecin.getValue();
            if (p==null || m==null) { message.setText("Sélectionnez un patient et un médecin."); return; }
            java.time.LocalDateTime d,f;
            try { d=java.time.LocalDateTime.parse(debutChamp.getText().trim(),format); f=java.time.LocalDateTime.parse(finChamp.getText().trim(),format); }
            catch (java.time.format.DateTimeParseException ex) { message.setText("Format attendu : JJ/MM/AAAA HH:mm."); return; }
            if (!f.isAfter(d) || d.isBefore(java.time.LocalDateTime.now())) { message.setText("Choisissez un début futur et une fin après le début."); return; }
            String texteMotif=motif.getText().trim();
            if (texteMotif.length()>255) { message.setText("Le motif dépasse 255 caractères."); return; }
            if (indisponibilites.stream().anyMatch(i -> i.idMedecin()==m.id() && i.chevauche(d,f))) {
                message.setText("Le médecin est indisponible sur ce créneau."); return;
            }
            contenu.setDisable(true); message.setText("Enregistrement en cours…");
            javafx.concurrent.Task<Boolean> travail = new javafx.concurrent.Task<>() {
                @Override protected Boolean call() throws Exception {
                    if (edition) return modification.modifier(rdv.idRdv(),rdv.idMedecin(),m.id(),d,f,texteMotif);
                    controller.ajouter(new RendezVousDTO(0,p.id(),m.id(),d,f,texteMotif,"PLANIFIE",null));
                    return true;
                }
            };
            travail.setOnSucceeded(ev -> {
                if (!Boolean.TRUE.equals(travail.getValue())) { contenu.setDisable(false); message.setText("Le rendez-vous a changé. Actualisez avant de réessayer."); return; }
                if (depuisAccueil) { retourAccueilPatient(); messageAccueil.setText("Rendez-vous enregistré pour " + p.nomComplet()+"."); }
                else { actionEnCours=false; afficherPanneauRendezVous(); }
                afficherMedecinSiNecessaire(m.id()); calendarView.setDate(d.toLocalDate());
                if (edition) idSelectionne=rdv.idRdv();
                chargerRendezVous();
            });
            travail.setOnFailed(ev -> {
                contenu.setDisable(false); Throwable ex=travail.getException();
                String detail=ex==null?null:ex.getMessage();
                if (detail!=null && detail.toLowerCase(java.util.Locale.ROOT).contains("créneau"))
                    message.setText(detail.contains("indisponible") ? detail : "Créneau occupé ou médecin indisponible.");
                else message.setText(ex instanceof IllegalArgumentException || ex instanceof IllegalStateException ? (detail==null?"Créneau refusé.":detail) : "Enregistrement impossible. Vérifiez MySQL.");
                if(ex!=null) ex.printStackTrace();
            });
            Thread t=new Thread(travail,"agenda-formulaire-rdv"); t.setDaemon(true); t.start();
        });
    }

    private void consulterRendezVousPatient() {
        if (chargementEnCours || actionEnCours) return;
        RendezVousDTO rdv = rendezVousPatient.getSelectionModel().getSelectedItem();
        if (rdv == null) return;
        afficherMedecinSiNecessaire(rdv.idMedecin());
        calendarView.setDate(rdv.debut().toLocalDate());
        idSelectionne = rdv.idRdv();
        afficherPanneauRendezVous();
        actualiserListeJour();
        afficherFiche();
    }

    // Intercepter uniquement les clics dans la grille horaire, sans créer
    // d'entrée locale CalendarFX. Toute écriture passe par le formulaire/DAO.
    private void clicCalendrier(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) return;
        Node cible = e.getPickResult().getIntersectedNode();
        if (cible == null) return;
        DayViewBase grille = null;
        for (Node n = cible; n != null && n != calendarView; n = n.getParent()) {
            if (n instanceof EntryViewBase) return; // détails natifs conservés
            if (n instanceof javafx.scene.control.ScrollBar || n instanceof javafx.scene.control.ButtonBase) return;
            if (grille == null && (n instanceof DayView || n instanceof WeekView)) {
                grille = (DayViewBase) n;
            }
        }
        if (grille == null || e.getClickCount() != 2) return;
        e.consume();
        if (chargementEnCours || actionEnCours) return;
        Point2D point = grille.sceneToLocal(e.getSceneX(), e.getSceneY());
        if (!grille.contains(point)) return;
        java.time.ZonedDateTime date = grille.getZonedDateTimeAt(point.getX(), point.getY());
        if (date == null) return;
        LocalDateTime debut = date.toLocalDateTime();
        debut = debut.withMinute((debut.getMinute() / 15) * 15).withSecond(0).withNano(0);
        if (!debut.isAfter(LocalDateTime.now())) {
            information.setText("Choisissez un créneau futur dans le calendrier.");
            return;
        }
        // Les conflits réels et les indisponibilités restent contrôlés à l'enregistrement.
        ouvrirFormulaireRdv(null, null, debut);
    }

    private void ouvrirNouveau() {
        ouvrirFormulaireRdv(null, null);
    }

    // Salle d’attente intégrée : l’ordre provient de la requête FIFO du DAO.
    private void ouvrirFileAttente() {
        if (chargementEnCours || actionEnCours) return;
        messageFile = "";
        if (panneauFile == null) {
            Button retour = bouton("Retour aux rendez-vous", true);
            retour.setMaxWidth(Double.MAX_VALUE);
            retour.setOnAction(e -> afficherPanneauRendezVous());
            filtreFile = new ComboBox<>();
            filtreFile.setMaxWidth(Double.MAX_VALUE);
            filtreFile.valueProperty().addListener((o, a, n) -> actualiserFile());
            contenuFile = new VBox(10);
            VBox contenu = new VBox(12, retour, new Separator(),
                    texte("Salle d’attente", 20, TEXTE, true),
                    texte("Ordre d’arrivée • FIFO", 12, GRIS, false),
                    filtreFile, contenuFile);
            contenu.setPadding(new Insets(14));
            panneauFile = new ScrollPane(contenu);
            panneauFile.setFitToWidth(true);
            panneauFile.setPrefWidth(340);
            panneauFile.setMinWidth(280);
            panneauFile.setStyle(CARTE);
        }
        afficherPage(panneauFile);
        BorderPane.setMargin(panneauFile, new Insets(12, 0, 0, 12));
        chargerRendezVous();
    }

    private void actualiserFile() {
        if (contenuFile == null) return;
        // Préserver le filtre après une synchronisation.
        PersonneOptionDTO ancien = filtreFile.getValue();
        long id = ancien == null ? idMedecinConnecte : ancien.id();
        Map<Long, String> choix = new HashMap<>(nomsMedecins);
        for (RendezVousDTO r : attente) choix.putIfAbsent(r.idMedecin(), medecin(r));
        for (RendezVousDTO r : rendezVous) {
            if ("EN_COURS".equals(r.statut())) choix.putIfAbsent(r.idMedecin(), medecin(r));
        }
        List<PersonneOptionDTO> options = new ArrayList<>();
        options.add(new PersonneOptionDTO(0, TOUS));
        choix.entrySet().stream().sorted(Map.Entry.comparingByValue())
                .forEach(e -> options.add(new PersonneOptionDTO(e.getKey(), e.getValue())));
        // Éviter de redéclencher le listener à chaque rendu.
        if (!filtreFile.getItems().equals(options)) {
            filtreFile.getItems().setAll(options);
            filtreFile.setValue(options.stream().filter(m -> m.id() == id)
                    .findFirst().orElse(options.getFirst()));
        }
        PersonneOptionDTO selection = filtreFile.getValue();
        long med = selection == null ? 0 : selection.id();
        List<RendezVousDTO> enCours = rendezVous.stream()
                .filter(r -> "EN_COURS".equals(r.statut())).toList();
        contenuFile.getChildren().clear();
        if (!messageFile.isBlank()) {
            Label msg = texte(messageFile, 12, TEXTE, true);
            msg.setWrapText(true);
            contenuFile.getChildren().add(msg);
        }
        contenuFile.getChildren().add(texte("En consultation", 14, BLEU, true));
        int consultations = 0;
        for (RendezVousDTO rdv : enCours) {
            if (med != 0 && rdv.idMedecin() != med) continue;
            consultations++;
            contenuFile.getChildren().add(carteFile(rdv, "EN COURS", "Ouvrir la consultation", true, false));
        }
        if (consultations == 0) contenuFile.getChildren().add(texte("Aucune consultation en cours", 12, GRIS, false));
        contenuFile.getChildren().add(new Separator());
        long total = attente.stream().filter(r -> med == 0 || r.idMedecin() == med).count();
        contenuFile.getChildren().add(texte("En attente : " + total, 14, BLEU, true));
        java.util.Set<Long> premiers = new java.util.HashSet<>();
        int position = 0;
        for (RendezVousDTO rdv : attente) {
            position++;
            boolean premier = premiers.add(rdv.idMedecin());
            if (med != 0 && rdv.idMedecin() != med) continue;
            boolean occupe = enCours.stream().anyMatch(r -> r.idMedecin() == rdv.idMedecin());
            contenuFile.getChildren().add(carteFile(rdv, "Position globale " + position,
                    occupe ? "Médecin occupé" : premier ? "Commencer la consultation" : "En attente de son tour",
                    premier && !occupe, true));
        }
        if (total == 0) contenuFile.getChildren().add(texte("Aucun patient en attente", 12, GRIS, false));
    }

    private VBox carteFile(RendezVousDTO rdv, String position, String action,
                            boolean autorise, boolean commencer) {
        Label nom = texte(patient(rdv), 16, TEXTE, true);
        nom.setWrapText(true);
        Label praticien = texte(medecin(rdv), 12, GRIS, false);
        praticien.setWrapText(true);
        Button b = bouton(role == Role.MEDECIN ? action : "Action réservée au médecin", false);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setWrapText(true);
        b.setDisable(role != Role.MEDECIN || !autorise || rdv.idMedecin() != idMedecinConnecte || actionEnCours || chargementEnCours);
        b.setOnAction(e -> actionFile(rdv, commencer));
        VBox carte = new VBox(6, texte(position, 11, BLEU, true), nom, praticien,
                texte("RDV #" + rdv.idRdv() + " • " + rdv.debut().format(dateHeure), 11, GRIS, false));
        if (role == Role.MEDECIN) carte.getChildren().add(b);
        carte.setPadding(new Insets(12));
        carte.setStyle(CARTE);
        return carte;
    }

    private void actionFile(RendezVousDTO rdv, boolean commencer) {
        if (role != Role.MEDECIN) return;
        if (actionEnCours || chargementEnCours || rdv.idMedecin() != idMedecinConnecte) return;
        if (!commencer) { SwingUtilities.invokeLater(ouvrirConsultations); return; }
        actionEnCours = true;
        verrouillerActions(true);
        messageFile = "Enregistrement en cours…";
        actualiserFile();
        javafx.concurrent.Task<Boolean> travail = new javafx.concurrent.Task<>() {
            @Override protected Boolean call() throws Exception {
                return controller.commencerConsultation(rdv.idRdv());
            }
        };
        travail.setOnSucceeded(e -> {
            actionEnCours = false;
            messageFile = Boolean.TRUE.equals(travail.getValue())
                    ? "Patient pris en charge. Ouvrez le module Consultations pour saisir les actes et clôturer."
                    : "Action refusée : vérifiez le statut et la disponibilité du médecin.";
            chargerRendezVous();
        });
        travail.setOnFailed(e -> {
            actionEnCours = false;
            messageFile = "Erreur MySQL : actualisez avant de réessayer.";
            if (travail.getException() != null) travail.getException().printStackTrace();
            chargerRendezVous();
        });
        Thread t = new Thread(travail, "agenda-consultation");
        t.setDaemon(true);
        t.start();
    }

    // Déplacement via le Service existant (contrôle des chevauchements).
    private void ouvrirDeplacement(RendezVousDTO rdv) {
        if (chargementEnCours || actionEnCours) return;
        actionEnCours = true;
        verrouillerActions(true);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        TextField debut = new TextField(rdv.debut().format(format));
        TextField fin = new TextField(rdv.fin().format(format));
        Label message = texte("", 12, "#BE3555", false);
        message.setWrapText(true);
        Button retour = bouton("Retour au rendez-vous", true);
        Button enregistrer = bouton("Enregistrer le déplacement", false);
        retour.setMaxWidth(Double.MAX_VALUE);
        enregistrer.setMaxWidth(Double.MAX_VALUE);
        VBox contenu = new VBox(12, retour, new Separator(),
                texte("Déplacer le rendez-vous", 18, TEXTE, true),
                texte(patient(rdv), 15, TEXTE, true), texte(medecin(rdv), 12, GRIS, false),
                texte("Nouveau début (JJ/MM/AAAA HH:mm)", 12, TEXTE, true), debut,
                texte("Nouvelle fin (JJ/MM/AAAA HH:mm)", 12, TEXTE, true), fin,
                message, enregistrer);
        contenu.setPadding(new Insets(14));
        ScrollPane formulaire = new ScrollPane(contenu);
        formulaire.setFitToWidth(true);
        formulaire.setPrefWidth(340);
        formulaire.setMinWidth(280);
        formulaire.setStyle(CARTE);
        afficherFormulaire(formulaire, "Déplacer le rendez-vous", contenu::isDisable);
        contenu.disableProperty().addListener((o,a,n) -> actualiserNavigation());
        retour.setOnAction(e -> retourFormulaire());
        enregistrer.setOnAction(e -> {
            java.time.LocalDateTime d, f;
            try {
                d = java.time.LocalDateTime.parse(debut.getText().trim(), format);
                f = java.time.LocalDateTime.parse(fin.getText().trim(), format);
            } catch (java.time.format.DateTimeParseException ex) {
                message.setText("Format attendu : JJ/MM/AAAA HH:mm.");
                return;
            }
            if (!f.isAfter(d) || d.isBefore(java.time.LocalDateTime.now())) {
                message.setText("Choisissez un début futur et une fin après le début.");
                return;
            }
            contenu.setDisable(true);
            message.setText("Vérification du créneau…");
            javafx.concurrent.Task<Boolean> travail = new javafx.concurrent.Task<>() {
                @Override protected Boolean call() throws Exception {
                    return controller.deplacer(rdv.idRdv(), d, f);
                }
            };
            travail.setOnSucceeded(ev -> {
                if (!Boolean.TRUE.equals(travail.getValue())) {
                    contenu.setDisable(false);
                    message.setText("Déplacement refusé : créneau occupé, médecin indisponible ou statut incompatible.");
                    return;
                }
                actionEnCours = false;
                afficherPanneauRendezVous();
                calendarView.setDate(d.toLocalDate());
                idSelectionne = rdv.idRdv();
                chargerRendezVous();
            });
            travail.setOnFailed(ev -> {
                contenu.setDisable(false);
                Throwable ex = travail.getException();
                message.setText(ex instanceof IllegalArgumentException && ex.getMessage() != null
                        ? ex.getMessage() : "Déplacement impossible. Vérifiez MySQL.");
            });
            Thread t = new Thread(travail, "agenda-deplacement");
            t.setDaemon(true);
            t.start();
        });
    }


    private String nomMedecin(long id) {
        return nomsMedecins.getOrDefault(id, "Médecin #" + id);
    }

    private boolean aDeplacer(RendezVousDTO r) {
        return ("PLANIFIE".equals(r.statut()) || "CONFIRME".equals(r.statut()))
                && indisponibilites.stream().anyMatch(i -> i.idMedecin() == r.idMedecin()
                    && i.chevauche(r.debut(), r.fin()));
    }

    private void ouvrirIndisponibilites() {
        if (chargementEnCours || actionEnCours) return;
        if (panneauIndispo != null) {
            afficherPage(panneauIndispo);
            actualiserIndisponibilites();
            return;
        }
        Button retour = bouton("Retour aux rendez-vous", true);
        retour.setMaxWidth(Double.MAX_VALUE);
        retour.setOnAction(e -> afficherPanneauRendezVous());
        choixIndispo = new ComboBox<>();
        choixIndispo.setMaxWidth(Double.MAX_VALUE);
        choixIndispo.setPromptText("Choisir un médecin");
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        java.time.LocalDateTime demain = LocalDate.now().plusDays(1).atTime(9,0);
        TextField debut = new TextField(demain.format(format));
        TextField fin = new TextField(demain.plusHours(3).format(format));
        TextField motif = new TextField();
        motif.setPromptText("Congé, formation, absence…");
        messageIndispo = texte("", 12, BLEU, true);
        messageIndispo.setWrapText(true);
        Button ajouter = bouton("Bloquer le créneau", false);
        ajouter.setMaxWidth(Double.MAX_VALUE);
        if (role != Role.MEDECIN) {
            choixIndispo.setDisable(true); debut.setDisable(true); fin.setDisable(true);
            motif.setDisable(true); ajouter.setDisable(true);
            messageIndispo.setText("Lecture seule : modification réservée au médecin.");
        }
        listeIndispo = new VBox(10);
        VBox contenu = new VBox(10, retour, new Separator(),
                texte("Indisponibilités", 20, TEXTE, true),
                texte("Médecin", 12, TEXTE, true), choixIndispo,
                texte("Début (JJ/MM/AAAA HH:mm)", 12, TEXTE, true), debut,
                texte("Fin (JJ/MM/AAAA HH:mm)", 12, TEXTE, true), fin,
                texte("Motif", 12, TEXTE, true), motif,
                ajouter, messageIndispo, new Separator(), listeIndispo);
        if (role != Role.MEDECIN) {
            contenu.getChildren().setAll(retour, new Separator(), texte("Indisponibilités", 20, TEXTE, true), messageIndispo, new Separator(), listeIndispo);
        }
        contenu.setPadding(new Insets(14));
        panneauIndispo = new ScrollPane(contenu);
        panneauIndispo.setFitToWidth(true);
        panneauIndispo.setPrefWidth(340);
        panneauIndispo.setMinWidth(275);
        panneauIndispo.setStyle(CARTE);
        afficherPage(panneauIndispo);
        BorderPane.setMargin(panneauIndispo, new Insets(12, 0, 0, 12));
        actualiserIndisponibilites();
        PersonneOptionDTO filtre = filtreMedecin.getValue();
        if (role == Role.MEDECIN) {
            choixIndispo.getItems().stream().filter(m -> m.id() == idMedecinConnecte).findFirst()
                    .ifPresent(choixIndispo::setValue);
            choixIndispo.setDisable(true);
        }
        ajouter.setOnAction(e -> {
            if (actionEnCours || chargementEnCours) return;
            PersonneOptionDTO m = choixIndispo.getValue();
            if (m == null) { messageIndispo.setText("Sélectionnez un médecin."); return; }
            java.time.LocalDateTime d, f;
            try {
                d = java.time.LocalDateTime.parse(debut.getText().trim(), format);
                f = java.time.LocalDateTime.parse(fin.getText().trim(), format);
            } catch (java.time.format.DateTimeParseException ex) {
                messageIndispo.setText("Format attendu : JJ/MM/AAAA HH:mm."); return;
            }
            IndisponibiliteDTO blocage = new IndisponibiliteDTO(0, m.id(), d, f, motif.getText());
            // Les rendez-vous existants restent enregistrés et sont signalés.
            executerIndisponibilite(() -> { indispoController.ajouter(blocage); return true; },
                    "Créneau bloqué. Consultez les RDV à déplacer ci-dessous.", d.toLocalDate());
        });
    }

    private void actualiserIndisponibilites() {
        if (listeIndispo == null) return;
        PersonneOptionDTO ancien = choixIndispo.getValue();
        List<PersonneOptionDTO> choix = nomsMedecins.entrySet().stream()
                .sorted(Map.Entry.comparingByValue()).map(e -> new PersonneOptionDTO(e.getKey(), e.getValue())).toList();
        choixIndispo.getItems().setAll(choix);
        if (role == Role.MEDECIN) choix.stream().filter(m -> m.id() == idMedecinConnecte).findFirst().ifPresent(choixIndispo::setValue);
        else if (ancien != null) choix.stream().filter(m -> m.id() == ancien.id()).findFirst().ifPresent(choixIndispo::setValue);
        listeIndispo.getChildren().setAll(texte("Blocages enregistrés", 15, TEXTE, true));
        if (indisponibilites.isEmpty()) listeIndispo.getChildren().add(texte("Aucune indisponibilité.", 12, GRIS, false));
        for (IndisponibiliteDTO i : indisponibilites) {
            long nb = rendezVous.stream().filter(r -> r.idMedecin() == i.idMedecin()
                    && ("PLANIFIE".equals(r.statut()) || "CONFIRME".equals(r.statut()))
                    && i.chevauche(r.debut(), r.fin())).count();
            Label detail = texte(i.debut().format(dateHeure) + " → " + i.fin().format(dateHeure), 12, GRIS, false);
            detail.setWrapText(true);
            Label raison = texte(i.motif(), 12, TEXTE, false); raison.setWrapText(true);
            Button retirer = bouton("Retirer le blocage", true); retirer.setMaxWidth(Double.MAX_VALUE);
            retirer.setDisable(role != Role.MEDECIN || i.idMedecin() != idMedecinConnecte);
            retirer.setOnAction(e -> {
                javafx.scene.control.Alert confirmation = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION,
                        "Retirer cette indisponibilité ? Les rendez-vous sont conservés.", javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
                confirmation.setTitle("DentalSoft"); confirmation.setHeaderText(null);
                if (confirmation.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) == javafx.scene.control.ButtonType.OK)
                    executerIndisponibilite(() -> indispoController.supprimer(i), "Blocage retiré.", null);
            });
            VBox carte = new VBox(7, texte(nomMedecin(i.idMedecin()), 13, TEXTE, true), detail, raison,
                    texte(nb + " RDV à déplacer", 12, nb > 0 ? "#BE3555" : GRIS, true));
            if (role == Role.MEDECIN && i.idMedecin() == idMedecinConnecte) carte.getChildren().add(retirer);
            carte.setPadding(new Insets(10)); carte.setStyle(CARTE);
            listeIndispo.getChildren().add(carte);
        }
    }

    private void executerIndisponibilite(java.util.concurrent.Callable<Boolean> operation,
                                         String succes, LocalDate date) {
        if (role != Role.MEDECIN || actionEnCours || chargementEnCours) return;
        actionEnCours = true; verrouillerActions(true);
        messageIndispo.setText("Enregistrement…");
        javafx.concurrent.Task<Boolean> travail = new javafx.concurrent.Task<>() {
            @Override protected Boolean call() throws Exception { return operation.call(); }
        };
        travail.setOnSucceeded(e -> {
            actionEnCours = false;
            messageIndispo.setText(Boolean.TRUE.equals(travail.getValue()) ? succes : "Blocage introuvable.");
            if (date != null) calendarView.setDate(date);
            chargerRendezVous();
        });
        travail.setOnFailed(e -> {
            actionEnCours = false; verrouillerActions(false);
            Throwable ex = travail.getException();
            messageIndispo.setText(ex instanceof IllegalArgumentException ? ex.getMessage() : "Erreur MySQL : vérifiez la connexion et la table.");
            if (ex != null) ex.printStackTrace();
        });
        Thread t = new Thread(travail, "agenda-indisponibilite"); t.setDaemon(true); t.start();
    }

    // Réutiliser toutes les actions Swing existantes sans contourner le Service.
}
