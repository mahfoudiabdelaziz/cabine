package ma.emsi.cabinet.view.consultation;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.dentaire.SchemaDentaireVue;
import ma.emsi.cabinet.view.model.consultation.ConsultationTables;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Passage;

/**
 * Écran « Consultations » (module de Marouan), ouvert par MainFrame pour le rôle MEDECIN uniquement
 * (secret médical ; les services revérifient le rôle). Onglets : Consultations, Schéma dentaire du patient
 * (module d'Abdelaziz, intégré à la consultation), Catalogue des actes.
 */
public class ConsultationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient ConsultationController controller;
    private final DefaultComboBoxModel<DossierOptionDto> modeleDossiers = new DefaultComboBoxModel<>();
    private final JComboBox<DossierOptionDto> patient = new JComboBox<>(modeleDossiers);
    private final JLabel message = Ui.message();
    private final transient Erreurs erreurs = new Erreurs(message);
    private final DossierConsultationsView consultations;
    private final JTabbedPane onglets = new JTabbedPane();
    private long versionChargement;
    private final CatalogueActesView catalogue;
    private final SchemaDentaireVue schema;           // null si le module Schéma dentaire n'est pas installé
    private DossierOptionDto dossierAffiche;
    private boolean remplissage;                  // vrai pendant le rechargement de la liste des patients

    public ConsultationPanel(ConsultationController controller) {
        this(controller, null);
    }

    /** @param schemaDentaire contrôleur du schéma dentaire, ou null pour un écran sans schéma */
    public ConsultationPanel(ConsultationController controller, SchemaDentaireController schemaDentaire) {
        this.controller = controller;
        this.consultations = new DossierConsultationsView(controller, patient, schemaDentaire);
        this.schema = schemaDentaire == null ? null
                : new SchemaDentaireVue(schemaDentaire, "Schéma dentaire du patient  •  cliquez sur une dent pour l'ouvrir en 3D");
        this.catalogue = new CatalogueActesView(controller, consultations::rechargerActes);
        setLayout(new BorderLayout(0, 10));
        setBackground(Ui.FOND);
        Ui.marge(this, 20);

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(Ui.titre("Consultations et actes"), BorderLayout.WEST);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        JLabel medecin = new JLabel(ConsultationTables.medecin(controller.medecinConnecte()));
        medecin.setForeground(Ui.PRIMAIRE);
        medecin.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        droite.add(medecin);
        droite.add(new JLabel("Patient :"));
        patient.setPrototypeDisplayValue(new DossierOptionDto(0L, "DM-00000000", "Nom Prénom du patient long"));
        patient.addActionListener(e -> patientChoisi());
        droite.add(patient);
        entete.add(droite, BorderLayout.EAST);
        message.setForeground(Color.GRAY);
        entete.add(message, BorderLayout.SOUTH);
        add(entete, BorderLayout.NORTH);

        onglets.addTab("Consultations", consultations);
        if (schema != null) {
            onglets.addTab("Schéma dentaire", schema);
        }
        onglets.addTab("Catalogue des actes", catalogue);
        onglets.addChangeListener(e -> {
            if (onglets.getSelectedComponent() == catalogue) {
                catalogue.recharger();
            } else if (schema != null && onglets.getSelectedComponent() == schema) {
                schema.afficherDossier(dossierAffiche == null ? null : dossierAffiche.id());   // actes à jour
            }
        });
        add(onglets, BorderLayout.CENTER);
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        chargerDossiers(null);
    }

    /** Raccourci du médecin. Le module Consultations reste responsable des actes et de la clôture. */
    public void ouvrirDepuisSalle(Passage passage) {
        onglets.setSelectedComponent(consultations);
        if (consultations.affichePassage(passage.idRdv())) return;
        chargerDossiers(passage);
    }

    private void chargerDossiers(Passage passage) {
        long version = ++versionChargement;
        if (passage == null && consultations.saisieNonEnregistree()) return;
        consultations.rechargerActes();
        erreurs.executer(null, controller::dossiers, dossiers -> {
            if (version != versionChargement) return;
            Long cible = passage != null ? passage.dossierId() : dossierAffiche == null ? null : dossierAffiche.id();
            DossierOptionDto choisi = dossiers.stream().filter(d -> d.id().equals(cible)).findFirst().orElse(null);
            if (passage != null && choisi == null) {
                message.setText("Dossier introuvable. Vérifiez la fiche dans Patients.");
                return;
            }
            if (!consultations.confirmerAbandon()) return;
            remplissage = true;
            modeleDossiers.removeAllElements();
            modeleDossiers.addAll(dossiers);
            patient.setSelectedItem(choisi);
            remplissage = false;
            dossierAffiche = choisi;
            if (schema != null) {
                schema.afficherDossier(choisi == null ? null : choisi.id());
            }
            if (choisi == null) {
                consultations.changerDossier(null);
                message.setText(dossiers.isEmpty() ? "Aucun dossier patient : créez-le dans l'écran Patients."
                        : "Choisissez un patient pour voir son historique.");
            } else {
                message.setText(" ");
                consultations.changerDossier(choisi);
                if (passage != null) consultations.ouvrirPassage(passage.idRdv(), passage.consultationId());
            }
        });
    }

    private void patientChoisi() {
        if (remplissage) {
            return;
        }
        DossierOptionDto choisi = (DossierOptionDto) patient.getSelectedItem();
        if (choisi == null || choisi.equals(dossierAffiche)) {
            return;
        }
        if (!consultations.confirmerAbandon()) {
            remplissage = true;
            patient.setSelectedItem(dossierAffiche);       // on reste sur le patient en cours
            remplissage = false;
            return;
        }
        versionChargement++;
        dossierAffiche = choisi;
        message.setText(" ");
        consultations.changerDossier(choisi);
        if (schema != null) {
            schema.afficherDossier(choisi.id());
        }
    }
}
