package ma.emsi.cabinet.view;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ma.emsi.cabinet.controller.AgendaReferentielController;
import ma.emsi.cabinet.dto.NouveauPatientDTO;
import ma.emsi.cabinet.dto.PersonneOptionDTO;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Objects;
import java.util.function.Consumer;

/** Formulaire local, à relier au module Patients lors de l'intégration. */
public class NouveauPatientPanel extends ScrollPane {

    private static final String PETROLE = "#06343F";
    private static final String TURQUOISE = "#087F83";
    private static final String GRIS = "#607681";
    private static final String CHAMP = "-fx-background-color: white;"
            + "-fx-border-color: #CFE2E5; -fx-border-radius: 7;"
            + "-fx-background-radius: 7; -fx-padding: 8;";
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter
            .ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final AgendaReferentielController controller;
    private final Consumer<PersonneOptionDTO> apresEnregistrement;
    private final Runnable retourAccueil;
    private final ReadOnlyBooleanWrapper enregistrementEnCours =
            new ReadOnlyBooleanWrapper(false);

    private final TextField nom = champ("Nom du patient");
    private final TextField prenom = champ("Prénom du patient");
    private final TextField naissance = champ("JJ/MM/AAAA");
    private final Label age = label("Âge : —", 13, TURQUOISE, true);
    private final RadioButton feminin = new RadioButton("Féminin");
    private final RadioButton masculin = new RadioButton("Masculin");
    private final ToggleGroup sexe = new ToggleGroup();
    private final TextField telephone = champ("06 XX XX XX XX");
    private final TextArea adresse = new TextArea();
    private final Label message = label("", 12, "#BE3555", false);
    private final Button enregistrer = bouton("Enregistrer le patient", true);
    private final Button retour = bouton("Retour à l'accueil", false);

    public NouveauPatientPanel(AgendaReferentielController controller,
                               Consumer<PersonneOptionDTO> apresEnregistrement,
                               Runnable retourAccueil) {
        this.controller = Objects.requireNonNull(controller);
        this.apresEnregistrement = Objects.requireNonNull(apresEnregistrement);
        this.retourAccueil = Objects.requireNonNull(retourAccueil);
        construireInterface();
    }

    private void construireInterface() {
        setFitToWidth(true);
        setPrefWidth(335);
        setMinWidth(280);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setStyle("-fx-background-color: white; -fx-background-radius: 12;"
                + "-fx-border-color: #DCE5ED; -fx-border-radius: 12;");

        feminin.setToggleGroup(sexe);
        feminin.setUserData("FEMININ");
        masculin.setToggleGroup(sexe);
        masculin.setUserData("MASCULIN");
        HBox choixSexe = new HBox(14, feminin, masculin);
        choixSexe.setStyle("-fx-padding: 6 0 6 0;");

        adresse.setPromptText("Adresse du patient (facultatif)");
        adresse.setPrefRowCount(2);
        adresse.setWrapText(true);
        adresse.setMaxWidth(Double.MAX_VALUE);
        adresse.setStyle(CHAMP);

        naissance.textProperty().addListener((obs, ancien, nouveau) -> actualiserAge());
        message.setWrapText(true);
        message.visibleProperty().bind(message.textProperty().isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());

        VBox contenu = new VBox(10,
                retour,
                new Separator(),
                label("Nouveau patient", 20, PETROLE, true),
                label("Création du dossier patient", 12, GRIS, false),
                label("Informations personnelles", 14, TURQUOISE, true),
                ligne("Nom *", nom),
                ligne("Prénom *", prenom),
                ligne("Date de naissance *", naissance),
                age,
                ligne("Sexe *", choixSexe),
                new Separator(),
                label("Coordonnées", 14, TURQUOISE, true),
                ligne("Téléphone *", telephone),
                ligne("Adresse", adresse),
                label("* Champs obligatoires", 11, GRIS, false),
                message,
                enregistrer);
        contenu.setPadding(new Insets(14));
        contenu.setStyle("-fx-background-color: white;");
        setContent(contenu);

        // Évite les doubles clics et les modifications pendant l'INSERT.
        for (Node n : new Node[]{nom, prenom, naissance, feminin, masculin,
                telephone, adresse, enregistrer, retour}) {
            n.disableProperty().bind(enregistrementEnCours);
        }
        retour.setOnAction(e -> retourAccueil.run());
        enregistrer.setOnAction(e -> enregistrerPatient());
    }

    private void actualiserAge() {
        try {
            LocalDate date = LocalDate.parse(naissance.getText().trim(), FORMAT_DATE);
            if (date.isAfter(LocalDate.now()) || date.getYear() < 1) {
                age.setText("Âge : date invalide");
                return;
            }
            age.setText("Âge : " + Period.between(date, LocalDate.now()).getYears() + " ans");
        } catch (DateTimeParseException ex) {
            age.setText("Âge : —");
        }
    }

    private void enregistrerPatient() {
        if (enregistrementEnCours.get()) return;
        message.setText("");
        LocalDate date;
        try {
            date = LocalDate.parse(naissance.getText().trim(), FORMAT_DATE);
            if (date.getYear() < 1) throw new DateTimeParseException("Date invalide", naissance.getText(), 0);
        } catch (DateTimeParseException ex) {
            message.setText("Saisissez une date de naissance valide : JJ/MM/AAAA.");
            naissance.requestFocus();
            return;
        }

        Toggle choix = sexe.getSelectedToggle();
        NouveauPatientDTO dto = new NouveauPatientDTO(
                nom.getText().trim(), prenom.getText().trim(), date,
                choix == null ? null : (String) choix.getUserData(),
                telephone.getText().trim(), adresse.getText().trim());

        // JDBC s'exécute hors du thread graphique JavaFX.
        Task<Integer> tache = new Task<>() {
            @Override protected Integer call() throws Exception {
                return controller.ajouterPatient(dto);
            }
        };
        enregistrementEnCours.set(true);
        enregistrer.setText("Enregistrement en cours…");
        tache.setOnSucceeded(e -> {
            enregistrementEnCours.set(false);
            enregistrer.setText("Patient enregistré");
            // Le formulaire ne doit pas insérer une seconde fois le même dossier.
            enregistrer.disableProperty().unbind();
            enregistrer.setDisable(true);
            message.setStyle("-fx-text-fill: " + TURQUOISE + "; -fx-font-size: 12px;");
            message.setText("Patient enregistré avec succès.");
            apresEnregistrement.accept(new PersonneOptionDTO(tache.getValue(), dto.nomComplet()));
        });
        tache.setOnFailed(e -> {
            enregistrementEnCours.set(false);
            enregistrer.setText("Enregistrer le patient");
            Throwable erreur = tache.getException();
            message.setText(erreur instanceof IllegalArgumentException
                    ? erreur.getMessage()
                    : "Enregistrement non confirmé. Vérifiez le dossier et la connexion MySQL avant de réessayer.");
        });
        Thread thread = new Thread(tache, "creation-patient");
        thread.setDaemon(true);
        thread.start();
    }

    public ReadOnlyBooleanProperty enregistrementEnCoursProperty() {
        return enregistrementEnCours.getReadOnlyProperty();
    }

    private static VBox ligne(String titre, Node champ) {
        return new VBox(5, label(titre, 12, PETROLE, true), champ);
    }

    private static Label label(String texte, int taille, String couleur, boolean gras) {
        Label label = new Label(texte);
        label.setStyle("-fx-text-fill: " + couleur + "; -fx-font-size: " + taille + "px;"
                + (gras ? "-fx-font-weight: bold;" : ""));
        label.setWrapText(true);
        return label;
    }

    private static TextField champ(String indication) {
        TextField champ = new TextField();
        champ.setPromptText(indication);
        champ.setMaxWidth(Double.MAX_VALUE);
        champ.setStyle(CHAMP);
        return champ;
    }

    private static Button bouton(String texte, boolean principal) {
        Button bouton = new Button(texte);
        bouton.setMaxWidth(Double.MAX_VALUE);
        bouton.setWrapText(true);
        bouton.setStyle("-fx-background-color: " + (principal ? TURQUOISE : "white") + ";"
                + "-fx-text-fill: " + (principal ? "white" : TURQUOISE) + ";"
                + "-fx-font-weight: bold; -fx-border-color: #CFE2E5;"
                + "-fx-background-radius: 7; -fx-border-radius: 7; -fx-padding: 10;"
                + "-fx-cursor: hand;");
        return bouton;
    }
}
