# DentalSoft : gestion de cabinet dentaire

Projet de groupe EMSI (4IIR, Java avancée) : application de bureau **Java Swing + JDBC + MySQL**, selon l'architecture
demandée par le professeur (Domain, DTO, Repository, Service, Controller, View, configuration avec `ApplicationContext`
et `application.properties`).

L'application suit le parcours d'un patient, du premier rendez-vous jusqu'au paiement, avec trois sessions :
**administrateur** (cabinet et comptes), **secrétaire** (patients, agenda, salle d'attente, factures, caisse) et
**médecin** (consultation, actes, ordonnances, certificats).

Chaque membre a écrit **son module lui-même**, avec **son propre compte GitHub**, dans sa branche, puis par une Pull
Request vers `develop`. L'historique Git montre ainsi qui a écrit quoi.

L'ancienne application `cabine_dont` sert seulement de référence (écrans, règles) : on n'en copie pas le code.

## Équipe et modules

| Membre | Module | Branche |
|---|---|---|
| Abdelaziz Mahfoudi | Socle : configuration, IoC, connexion MySQL, utilisateurs, authentification ; thème de l'interface ; intégration | `feature/abdelaziz-socle`, `feature/abdelaziz-ui`, `feature/abdelaziz-login`, `feature/abdelaziz-version-finale` |
| Aya Benbouchaib | Tableau de bord et charges | `feature/aya-dasboard` |
| Hamza Ettini | Ordonnances et médicaments | `feature/hamza-ordonnances` |
| Souhaila Essafi | Agenda, salle d'attente, indisponibilités des médecins | `feature/rdv-souhaila` |
| Marouan Soumi | Consultations et actes | `feature/marouan-consultations` |
| Zakaria Chahir Idrissi | Factures et paiements | `feature/zakaria-facturation` |
| (professeur) | Patients, dossiers médicaux, antécédents : module Patient de DentalPro, intégré par Abdelaziz | `feature/abdelaziz-patient` |

Modules ajoutés par Abdelaziz dans la version finale :

| Module | Contenu |
|---|---|
| Cabinet | Création et configuration par l'administrateur : coordonnées, ICE, jours et heures d'ouverture, durée d'un rendez-vous. L'agenda refuse un créneau en dehors des horaires ; les documents imprimés portent cet en-tête |
| Notifications | Une cloche annonce en direct dans l'autre session : patient arrivé, patient appelé, situation financière mise à jour, paiement reçu |
| Caisse | Encaissements du jour, totaux par mode de paiement, total du mois ; dépenses et solde pour le médecin |
| Dossier médical | Consultations, ordonnances, certificats et factures du patient réunis dans sa fiche ; la secrétaire ne voit que la partie financière (secret médical) |
| Certificats | Rédaction, aperçu, impression, annulation |
| Schéma dentaire | 32 dents FDI, 5 faces par dent, vue 3D (JavaFX), choix de la dent d'un acte |
| Rappels | Rappel de rendez-vous par WhatsApp ou SMS, canal choisi par la secrétaire |
| Stock | Lots, péremptions, alertes, entrées et sorties |
| Langues | Français, anglais, arabe (écran de droite à gauche) |

## Versions (les mêmes pour tous)

| Outil | Version |
|---|---|
| Java (JDK) | 21 |
| Interface | Swing (inclus dans le JDK) ; JavaFX 23.0.2 et CalendarFX 12.1.0 pour l'agenda et la vue 3D |
| MySQL | 8.4 (Docker) |
| Bibliothèques | `mysql-connector-j` 8.4.0, `jbcrypt` 0.4, JUnit 5.11 |

Dans IntelliJ : *File → Project Structure* → **SDK = 21** et **Language level = 21**.
Ne modifiez pas `pom.xml` sans en parler dans le groupe.

## Lancer le projet

1. Base de données (Docker Desktop lancé) : `docker compose up -d`
   (`src/main/resources/db/schema.sql` est chargé au premier démarrage).
   Après une modification de `schema.sql` : `docker compose down -v` puis `docker compose up -d`.
   Si Docker répond *container name "/dentalsoft-mysql" is already in use* : `docker rm -f dentalsoft-mysql`, puis recommencer.
2. Copier `application.properties.example` en `application.properties` (à la racine du projet). Ce fichier n'est jamais
   poussé sur Git.
3. Lancer `ma.emsi.cabinet.Main` dans IntelliJ, ou `mvn compile exec:java`.
4. Tests : `mvn test`.

Comptes de démonstration (base de développement uniquement) : `admin` / `Admin@2026`,
`dr.alami` et `dr.bennani` / `Medecin@2026`, `sara` / `Secret@2026`.

### Passer d'une ancienne version à celle-ci

La base et la configuration ont changé. Une seule fois, à la racine du projet :

```bash
docker rm -f dentalsoft-mysql          # supprime l'ancien conteneur (l'ancienne base reste dans son volume)
docker compose up -d                   # crée la nouvelle base avec toutes les tables
cp application.properties.example application.properties      # Windows : copy
```

Au démarrage, l'application compare la base avec `schema.sql` et prévient si elle est trop ancienne.

## Scénario de démonstration

Au premier lancement, le cabinet n'existe pas encore : c'est l'administrateur qui le crée.

1. **Administrateur** (`admin`) : *Cabinet* → saisir les coordonnées et les horaires → *Créer le cabinet* ; puis
   *Utilisateurs* → créer un compte médecin et un compte secrétaire.
2. **Secrétaire** : *Patients* → *Nouveau patient* ; *Agenda* → *+ Nouveau RDV* (un créneau occupé, indisponible ou hors
   horaires est refusé) ; *Accueil patient* → choisir le patient et son rendez-vous du jour → *Enregistrer l'arrivée*.
3. **Médecin** : la cloche annonce l'arrivée ; *Salle d'attente* → *Prendre le suivant* → *Ouvrir la consultation* ;
   ajouter les actes → *Enregistrer* → *Clôturer la consultation*.
4. **Secrétaire** : la cloche annonce la situation financière mise à jour → *Ouvrir* → *Générer la facture* →
   *Aperçu / PDF* (imprimer ou enregistrer) → *Encaisser un paiement* → *Caisse*.

Le test `parcours/ParcoursPatientMySqlTest` joue ce scénario complet sur la vraie base. Pour montrer les notifications
en direct, lancer l'application deux fois : une fenêtre pour la secrétaire, une pour le médecin.

## Architecture

```
src/main/java/ma/emsi/cabinet/
├── Main.java            lit application.properties, crée l'ApplicationContext, ouvre la connexion
├── config/              ApplicationContext (IoC par Reflection), DbConnection, TransactionManager
├── model/entity/        entités (Domain), un sous-package par module (utilisateur, patient, certificat…)
├── dto/request/         ...CreateRequest, ...UpdateRequest
├── dto/response/        ...DetailsDto (jamais de mot de passe)
├── repository/api/      CrudRepository<T> + une interface par entité
├── repository/mysql/    implémentations JDBC (PreparedStatement, try-with-resources)
├── service/api|impl/    cas d'utilisation : validation, droits (SessionService.exigerRole), transactions
├── controller/          reçoit les actions des écrans, construit les DTO, appelle les services
├── view/                Swing : MainFrame, un dossier par module (view/utilisateur = LoginFrame…), view/model = modèles de table
│   └── theme/           thème de l'application : Charte (couleurs, police), dessin des boutons, champs, tableaux…
├── util/                Validation, TelephoneMaroc, MontantEnLettres, PdfImages ; util/utilisateur = PasswordEncoder (BCrypt)
└── exception/           CabinetException, ValidationException, AuthException, AccessDeniedException...
```

Une couche n'appelle que celle du dessous : une vue ne fait jamais de SQL, un contrôleur ne connaît que les services, seul le
repository écrit du SQL.

**ApplicationContext** : `application.properties` liste les classes (`dao.xxx`, `service.xxx`, `controller.xxx`,
`component.xxx`). Au démarrage, chaque classe est chargée avec `Class.forName`, son constructeur public est lu par Reflection,
ses dépendances sont créées d'abord puis injectées par `newInstance(...)` (une instance par classe). Changer une
implémentation = changer une ligne du fichier, sans recompiler.

**Décorateur** : les notifications n'ont pas modifié le code des autres modules. `RendezVousServiceNotifiant`,
`ConsultationServiceNotifiant` et `PaiementServiceNotifiant` implémentent la même interface que le service d'origine, le
reçoivent dans leur constructeur, l'appellent, puis ajoutent l'annonce. Il suffit de les déclarer à la place du service
dans `application.properties`.

## Ajouter son module

1. Tables dans **sa section** de `schema.sql`, données de démonstration à la fin du fichier.
2. Entités dans `model/entity`, DTO dans `dto/request` et `dto/response`.
3. Repository : interface dans `repository/api`, implémentation JDBC dans `repository/mysql` (constructeur avec `DbConnection`).
4. Service : interface dans `service/api`, implémentation dans `service/impl` (validation, droits, transactions).
5. Contrôleur dans `controller`, écran Swing (`JPanel`) dans `view/<module>`.
6. Déclarer ses classes dans **sa section** de `application.properties.example`, et son écran dans
   `MainFrame.enregistrerModules()` (un exemple commenté est prévu pour chacun).
7. Tests JUnit du service avec de faux repositories (voir `src/test/java/.../support`).

**Apparence** : le thème (`view/theme`, Swing pur, installé par `Main`) s'applique tout seul aux composants standard.
Dans un écran, prendre les couleurs dans `Charte` (pas de `new Color(...)` en dur), `Ui.bouton(...)` pour l'action
principale, `Ui.boutonSecondaire(...)` pour les autres, `PanneauCarte` pour un bloc blanc arrondi, et
`champ.putClientProperty(ChampUI.INDICATION, "texte d'aide")` pour un texte grisé dans un champ vide.
`Ui.largeurs(table, ...)` règle les colonnes, `Ui.aDroite(table, ...)` aligne les montants, `Ui.defilant(...)` fait défiler
un formulaire quand l'écran est petit et `Ui.ajuster(dialogue, largeur, hauteur)` donne sa taille à une boîte de dialogue
(l'application est prévue à partir de 1280 × 720). Un document à imprimer hérite de `view/impression/ApercuDocumentDialog`.

Modèle à suivre : le module Utilisateurs (`UtilisateurController` → `UtilisateurService` → `UtilisateurRepository` →
`MySqlUtilisateurRepository`).

**Module M1 : authentification et gestion des utilisateurs** — chaque couche a son dossier `utilisateur` :

| Couche | Dossier | Classes |
|---|---|---|
| Entités | `model/entity/utilisateur` | `Utilisateur`, `Role` (ADMIN, MEDECIN, SECRETAIRE) |
| DTO | `dto/request/utilisateur`, `dto/response/utilisateur`, `dto/mapper/utilisateur` | `LoginRequest`, `UtilisateurCreateRequest`, `UtilisateurUpdateRequest`, `UtilisateurDetailsDto` (sans mot de passe), `UtilisateurMapper` |
| Repository | `repository/api/utilisateur`, `repository/mysql/utilisateur` | `UtilisateurRepository`, `MySqlUtilisateurRepository` (table `utilisateur`) |
| Service | `service/api/utilisateur`, `service/impl/utilisateur` | `AuthService` (connexion), `SessionService` (utilisateur connecté, `exigerRole`), `UtilisateurService` (comptes) |
| Contrôleur | `controller/utilisateur` | `LoginController`, `UtilisateurController` |
| Écrans | `view/utilisateur`, `view/model/utilisateur` | `LoginFrame` (connexion), `UtilisateurPanel` (comptes, admin), `UtilisateurTableModel` |
| Sécurité | `util/utilisateur` | `PasswordEncoder`, `BCryptPasswordEncoder` (mots de passe hachés BCrypt) |
| Tests | `src/test/.../{service,repository,util}/utilisateur` | `AuthServiceImplTest`, `UtilisateurServiceImplTest`, `MySqlUtilisateurRepositoryTest`, `BCryptPasswordEncoderTest` |

Partagé avec tous les modules : `exception/AuthException` et `AccessDeniedException` (avec les autres exceptions), et les
faux objets de test `support/Sessions`, `support/InMemoryUtilisateurRepository`, `support/FakePasswordEncoder`.

**Langues (français, anglais, arabe)** : le code et les écrans s'écrivent en français, comme avant. La langue se
choisit en haut à droite (et sur l'écran de connexion) ; elle est mémorisée sur le poste. Les textes des écrans
(libellés, boutons, titres, tableaux, listes, messages) sont traduits au moment de l'affichage par
`view/langue/TraductionAutomatique`, à partir du dictionnaire `src/main/resources/i18n/traductions.tsv`
(une ligne par texte : `français<TAB>anglais<TAB>arabe`, avec `{0}`, `{1}` pour une valeur variable). En arabe,
l'écran passe de droite à gauche (le schéma dentaire et la dent 3D gardent leur sens). Pour son module : ajouter
ses textes au dictionnaire ; un texte dessiné à la main (`drawString`) passe par `Traducteur.t("...")`. Un texte
absent du dictionnaire reste en français. Un écran JavaFX appelle une fois `TraductionFx.suivre(racine)`. Les
certificats, ordonnances, factures imprimées et SMS restent en français.

## Pousser son travail (chacun avec son compte)

Une seule fois :

```bash
git config --global user.name "Prénom Nom"
git config --global user.email "email-de-votre-compte-github"
git clone https://github.com/mahfoudiabdelaziz/cabine.git
cd cabine
git checkout develop
git checkout -b feature/<prenom>-<module>
```

À chaque étape du travail :

```bash
git add .
git commit -m "<Module> : ce qui a été fait"
git push -u origin feature/<prenom>-<module>
```

Puis sur GitHub : **Pull Request** de sa branche vers `develop`, relue par un autre membre avant le merge.
Avant de reprendre le travail : `git pull origin develop`.

## Règles

- On ne pousse jamais directement sur `main` ni sur `develop`.
- Chacun n'écrit que dans **ses packages** et **sa section** de `schema.sql` et de `application.properties.example`.
- Des commits petits et réguliers, avec un message clair. Personne ne pousse le code d'un autre à sa place.
- Jamais de `application.properties`, de mot de passe ni de `.env` sur Git.
