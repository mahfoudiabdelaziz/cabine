# Livraison Agenda — Souhaila

## Etat de livraison

Le coeur métier (24 classes Java) est publié dans feature/rdv-souhaila, commit b9efdca5885ff9978191a7d03eac10503ee97692. Compilation Maven locale Java 21 réussie (60 sources) après adaptation à la table `patients`. Le module Patient est encore sur sa branche séparée lors de la préparation.

L'interface originale V12 a été développée et testée dans GestionRendezVous. Le professeur a autorisé JavaFX pour l'Agenda selon Souhaila. Les fichiers sous `reference-v12/` sont des sources de référence, **pas des classes prêtes à compiler avec le coeur collectif**. Ils restent volontairement hors de `src/main/java` pour ne pas casser le build ni introduire de doublons. Le projet collectif conserve ses fichiers communs inchangés.

## Fichiers transmis

- `reference-v12/` : interface Agenda CalendarFX et formulaires originaux, types complémentaires de référence. Ne pas copier en bloc dans src. Le formulaire NouveauPatientPanel est ancien : ne pas utiliser son insertion directe.
- `apres-fusion/AgendaPatientBridge.java` : raccordement préparé au module Patient officiel. A installer et relier seulement une fois Patient disponible dans develop.
- `schema_agenda_sections.sql` : proposition SQL à valider et intégrer au schéma commun, après création de patients ; ne pas exécuter tel quel. Aucun jeu de données patient inclus.
- `application_agenda_A_AJOUTER.properties` : déclarations des composants à ajouter à la configuration commune, aucun secret.

## Points à traiter par Abdelaziz (intégrateur), en coordination avec Souhaila

1. Valider et ajouter les dépendances Maven utilisées par V12 : org.openjfx javafx-controls, javafx-fxml et javafx-swing (23.0.2) ; com.calendarfx:view (12.1.0). Corriger la consigne Swing uniquement dans le pom si l'autorisation est confirmée. Tester sur les OS de l'équipe.
2. Intégrer les déclarations des composants Agenda dans la configuration commune ; récupérer les controllers via ApplicationContext. Ne pas créer de connexion individuelle ni utiliser le sélecteur de profil de test V12.
3. Adapter les imports DTO vers dto.response et les identifiants int vers long (y compris collections et filtres). Injecter les controllers existants au lieu des constructeurs sans paramètres. Utiliser la session authentifiée et Role pour remplacer AgendaRole ; appeler RendezVousController pour les actions de prise en charge (ancien PriseEnChargeAgendaController non repris). Relier ModificationRdvController et IndisponibiliteController aux signatures du coeur livré.
4. Réutiliser le formulaire Patient officiel via AgendaPatientBridge (sur le thread Swing) pour la création et son dossier médical. Ne pas recréer la table patients. Raccorder l'interface et le menu d'Aya ; conserver le calendrier JFXPanel et les fonctionnalités V12. Respecter les threads Swing et JavaFX.
5. Valider les clés étrangères et l'ordre du SQL, notamment la correspondance utilisateur/medecin ; utiliser une base de test, pas une base contenant des données à conserver. Tester MySQL, les chevauchements, l'indisponibilité, les statuts, l'accueil avec/sans RDV, la file FIFO, les permissions et la liaison Consultations. Vérifier la compilation et le lancement complet.

## Limites

Le build local du coeur est confirmé, mais le portage de l'interface V12 vers le coeur collectif, son lancement, les tests MySQL et la fusion ne sont pas terminés. PR de revue / brouillon conseillée jusqu'à validation. Ne pas fusionner ce dossier comme s'il constituait une application Agenda intégrée prête à exécuter. Aucun mot de passe, aucune clé SSH, aucune configuration de connexion individuelle, aucune donnée patient n'est livré.
