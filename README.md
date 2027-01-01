# DentalSoft : gestion de cabinet dentaire

Projet de groupe EMSI (4IIR, Java avancée) : application de bureau **Java Swing + JDBC + MySQL**, selon l'architecture
demandée par le professeur (Domain, DTO, Repository, Service, Controller, View, configuration avec `ApplicationContext`
et `application.properties`).

Ce dépôt contient au départ **uniquement le socle** (Abdelaziz). Chaque membre y ajoute **son module lui-même**, avec
**son propre compte GitHub**, dans sa branche, puis par une Pull Request vers `develop`. L'historique Git montre ainsi qui a
écrit quoi.

L'ancienne application `cabine_dont` sert seulement de référence (écrans, règles) : on n'en copie pas le code.

## Équipe et modules

| Membre | Module | Branche |
|---|---|---|
| Abdelaziz | Socle : configuration, IoC, connexion MySQL, utilisateurs, authentification ; intégration | `feature/abdelaziz-socle`, `feature/abdelaziz-patient` |
| Aya | Fenêtre principale (design), tableau de bord, charges | `feature/aya-dashboard` |
| Hamza | Ordonnances et médicaments | `feature/hamza-ordonnances` |
| Souhaila | Médecins, rendez-vous, file d'attente | `feature/souhaila-rendezvous` |
| Marouan | Consultations et actes | `feature/marouan-consultations` |
| Zakaria | Factures et paiements | `feature/zakaria-factures` |
| Abdelaziz | Certificats médicaux (rédaction, aperçu, impression, annulation) | `feature/abdelaziz-certificat` |
| (professeur) | Patients, dossiers médicaux, antécédents : module Patient de DentalPro, intégré par Abdelaziz | `feature/abdelaziz-patient` |
| Abdelaziz | Schéma dentaire dans la consultation : 32 dents FDI, 5 faces par dent, vue 3D (JavaFX), choix de la dent d'un acte | `feature/abdelaziz-schema-dentaire` |
| Abdelaziz | Rappels de rendez-vous par WhatsApp ou SMS (canal choisi par la secrétaire) | `feature/abdelaziz-rappels` |
| Abdelaziz | Stock des médicaments et produits : lots, péremptions, alertes, entrées et sorties | `feature/abdelaziz-stock` |

## Versions (les mêmes pour tous)

| Outil | Version |
|---|---|
| Java (JDK) | 21 |
| Interface | Swing (inclus dans le JDK) |
| MySQL | 8.4 (Docker) |
| Bibliothèques | `mysql-connector-j` 8.4.0, `jbcrypt` 0.4, JUnit 5.11 |

Dans IntelliJ : *File → Project Structure* → **SDK = 21** et **Language level = 21**.
Ne modifiez pas `pom.xml` sans en parler dans le groupe.

## Lancer le projet

1. Base de données (Docker Desktop lancé) : `docker compose up -d`
   (`src/main/resources/db/schema.sql` est chargé au premier démarrage).
   Après une modification de `schema.sql` : `docker compose down -v` puis `docker compose up -d`.
2. Copier `application.properties.example` en `application.properties` (à la racine du projet). Ce fichier n'est jamais
   poussé sur Git.
3. Lancer `ma.emsi.cabinet.Main` dans IntelliJ, ou `mvn compile exec:java`.
4. Tests : `mvn test`.

Comptes de démonstration (base de développement uniquement) : `admin` / `Admin@2026`,
`dr.alami` et `dr.bennani` / `Medecin@2026`, `sara` / `Secret@2026`.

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
├── util/                Validation, TelephoneMaroc ; util/utilisateur = PasswordEncoder (BCrypt)
└── exception/           CabinetException, ValidationException, AuthException, AccessDeniedException...
```

Une couche n'appelle que celle du dessous : une vue ne fait jamais de SQL, un contrôleur ne connaît que les services, seul le
repository écrit du SQL.

**ApplicationContext** : `application.properties` liste les classes (`dao.xxx`, `service.xxx`, `controller.xxx`,
`component.xxx`). Au démarrage, chaque classe est chargée avec `Class.forName`, son constructeur public est lu par Reflection,
ses dépendances sont créées d'abord puis injectées par `newInstance(...)` (une instance par classe). Changer une
implémentation = changer une ligne du fichier, sans recompiler.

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
absent du dictionnaire reste en français. Les certificats, factures imprimées et SMS restent en français.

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
