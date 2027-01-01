-- =====================================================================
-- DentalSoft : schéma MySQL 8.4 commun + données de démonstration
-- Un seul script versionné (consignes du professeur). Il recrée tout :
--   docker compose down -v && docker compose up -d      (chargé automatiquement)
--   ou : mysql -u root -p < src/main/resources/db/schema.sql
--
-- Une section par module. Règle de nommage : clés en BIGINT ; chaque module garde
-- les noms de colonnes de son responsable ; les FK relient les modules entre eux.
-- Les sections marquées PROVISOIRE seront remplacées par le module de leur responsable.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS dentalsoft DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE dentalsoft;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notifications, cabinet, rappels, stock_mouvements, stock_lots, stock_produits, faces_dent, dents_patient,
                     certificats, ordonnance_medicaments, ordonnances, medicaments, paiements, facture_lignes, factures,
                     paiement, charge, intervention, consultation, acte, indisponibilite_medecin, rendez_vous,
                     patient_antecedents, antecedents, dossiers_medicaux, patients,
                     dossier_medical, patient, medecin, utilisateur;
SET FOREIGN_KEY_CHECKS = 1;

-- ===== 1. UTILISATEURS ET AUTHENTIFICATION (Abdelaziz) ==================
CREATE TABLE utilisateur (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    login         VARCHAR(50)  NOT NULL UNIQUE,
    mot_de_passe  CHAR(60)     NOT NULL,                 -- hachage BCrypt, jamais en clair
    nom_complet   VARCHAR(100) NOT NULL,
    role          ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
    actif         BOOLEAN      NOT NULL DEFAULT TRUE,     -- pas de suppression : désactivation
    date_creation TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB;


-- ===== 1 bis. CABINET (Abdelaziz) =======================================
-- Créé et configuré par l'administrateur (écran « Cabinet ») : une seule ligne. La table est vide au départ ;
-- en attendant, les documents utilisent les valeurs cabinet.* de application.properties et l'agenda est sans horaires.
CREATE TABLE cabinet (
    id_cabinet       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom              VARCHAR(120) NOT NULL,
    adresse          VARCHAR(255) NOT NULL,
    ville            VARCHAR(80)  NOT NULL,
    telephone        VARCHAR(20)  NOT NULL,
    email            VARCHAR(190) NULL,
    ice              CHAR(15)     NULL,                     -- identifiant commun de l'entreprise, sur les factures
    heure_ouverture  TIME         NOT NULL,
    heure_fermeture  TIME         NOT NULL,
    jours_ouverts    VARCHAR(80)  NOT NULL,                 -- ex. MONDAY,TUESDAY,FRIDAY
    duree_rdv        INT          NOT NULL DEFAULT 30,      -- minutes
    seul             TINYINT      NOT NULL DEFAULT 1,       -- un seul cabinet : UNIQUE + CHECK
    date_creation    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_cabinet_seul UNIQUE (seul),
    CONSTRAINT ck_cabinet_seul CHECK (seul = 1),
    CONSTRAINT ck_cabinet_horaires CHECK (heure_fermeture > heure_ouverture),
    CONSTRAINT ck_cabinet_duree CHECK (duree_rdv BETWEEN 15 AND 120)
) ENGINE = InnoDB;

-- ===== 2. MÉDECINS (Souhaila) ===========================================
-- Les médecins sont les utilisateurs de rôle MEDECIN. Aucune table medecin distincte.

-- ===== 3. PATIENTS, DOSSIERS MÉDICAUX ET ANTÉCÉDENTS ======================
-- Module Patient de DentalPro (fourni par le professeur), intégré par Abdelaziz, avec une seule adaptation :
-- dossiers_medicaux.id_medecin_createur référence utilisateur(id) du socle (au lieu de utilisateurs).
-- Les autres modules référencent patients(id_patient) et dossiers_medicaux(id_dossier).
CREATE TABLE IF NOT EXISTS patients (
    id_patient                 BIGINT NOT NULL AUTO_INCREMENT,
    nom                        VARCHAR(100) NOT NULL,
    prenom                     VARCHAR(100),
    age                        INT,
    date_naissance             DATE,
    sexe                       ENUM('Homme', 'Femme'),
    cin                        VARCHAR(30),
    telephone                  VARCHAR(30),
    email                      VARCHAR(190),
    adresse                    VARCHAR(255),
    profession                 VARCHAR(120),
    groupe_sanguin             ENUM(
        'A_POSITIF', 'A_NEGATIF',
        'B_POSITIF', 'B_NEGATIF',
        'AB_POSITIF', 'AB_NEGATIF',
        'O_POSITIF', 'O_NEGATIF',
        'INCONNU'
    ) NOT NULL DEFAULT 'INCONNU',
    mutuelle                   VARCHAR(150),
    numero_assurance           VARCHAR(100),
    contact_urgence_nom        VARCHAR(200),
    contact_urgence_telephone  VARCHAR(30),
    CONSTRAINT pk_patients PRIMARY KEY (id_patient),
    CONSTRAINT uk_patients_cin UNIQUE (cin),
    CONSTRAINT uk_patients_email UNIQUE (email),
    CONSTRAINT chk_patients_age CHECK (age IS NULL OR age BETWEEN 0 AND 130)
);

CREATE INDEX idx_patients_nom_prenom ON patients (nom, prenom);
CREATE INDEX idx_patients_telephone ON patients (telephone);

CREATE TABLE dossiers_medicaux (
    id_dossier BIGINT NOT NULL AUTO_INCREMENT,
    numero_dossier VARCHAR(30) NOT NULL,
    id_patient BIGINT NOT NULL,
    id_medecin_createur BIGINT,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_mise_a_jour DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_dossiers_medicaux PRIMARY KEY (id_dossier),
    CONSTRAINT uk_dossiers_medicaux_numero UNIQUE (numero_dossier),
    CONSTRAINT uk_dossiers_medicaux_patient UNIQUE (id_patient),
    CONSTRAINT fk_dossiers_medicaux_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_dossiers_medicaux_medecin
        FOREIGN KEY (id_medecin_createur)
        REFERENCES utilisateur (id)          -- adapté : table du socle
        ON DELETE SET NULL
);

CREATE TABLE antecedents (
    id_antecedent BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(80) NOT NULL,
    type ENUM(
        'CONTRE_INDICATION',
        'ALLERGIE',
        'MALADIE_CHRONIQUE',
        'MALADIE_HEREDITAIRE',
        'TRAITEMENT_EN_COURS',
        'CHIRURGIE_ANTERIEURE',
        'HABITUDE_A_RISQUE',
        'AUTRE'
    ) NOT NULL,
    libelle VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    priorite ENUM('CRITIQUE', 'ELEVEE', 'MOYENNE', 'FAIBLE') NOT NULL DEFAULT 'MOYENNE',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_antecedents PRIMARY KEY (id_antecedent),
    CONSTRAINT uk_antecedents_code UNIQUE (code)
);

--
-- Relation plusieurs-à-plusieurs Patient <-> Antecedent.
-- Une ligne existe uniquement lorsque l'antécédent est coché pour le patient.
--
CREATE TABLE patient_antecedents (
    id_patient BIGINT NOT NULL,
    id_antecedent BIGINT NOT NULL,
    CONSTRAINT pk_patient_antecedents PRIMARY KEY (id_patient, id_antecedent),
    CONSTRAINT fk_patient_antecedents_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_patient_antecedents_antecedent
        FOREIGN KEY (id_antecedent)
        REFERENCES antecedents (id_antecedent)
        ON DELETE CASCADE
);

CREATE INDEX idx_antecedents_priorite ON antecedents (priorite, actif);
CREATE INDEX idx_antecedents_type ON antecedents (type, actif);
CREATE INDEX idx_patient_antecedents_antecedent
    ON patient_antecedents (id_antecedent);

-- ===== 4. RENDEZ-VOUS ET FILE D'ATTENTE (Souhaila) ======================
-- Contrat partagé Agenda / Consultations : id_medecin référence utilisateur(id).
-- Statuts partagés : ARRIVE -> EN_COURS -> TERMINE.
CREATE TABLE rendez_vous (
    id_rdv         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_patient     BIGINT       NOT NULL,
    id_medecin     BIGINT       NOT NULL,                    -- utilisateur.id (rôle MEDECIN)
    debut          DATETIME     NOT NULL,
    fin            DATETIME     NOT NULL,
    motif          VARCHAR(255) NULL,
    statut         VARCHAR(20)  NOT NULL DEFAULT 'PLANIFIE',
    heure_arrivee  DATETIME     NULL,
    sans_rdv       BOOLEAN      NOT NULL DEFAULT FALSE,      -- TRUE : patient venu sans rendez-vous (Accueil patient)
    CONSTRAINT ck_rdv_dates CHECK (fin > debut),
    CONSTRAINT ck_rdv_statut CHECK (statut IN ('PLANIFIE', 'CONFIRME', 'ARRIVE', 'EN_COURS', 'TERMINE', 'ANNULE', 'ABSENT')),
    CONSTRAINT fk_rdv_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient),
    CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur (id),
    INDEX idx_rdv_medecin_dates (id_medecin, debut, fin),
    INDEX idx_rdv_file (id_medecin, statut, heure_arrivee, id_rdv),
    INDEX idx_rdv_patient (id_patient)
) ENGINE = InnoDB;

CREATE TABLE indisponibilite_medecin (
    id_indisponibilite BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_medecin BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(255) NOT NULL,
    CONSTRAINT fk_indispo_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur(id),
    CONSTRAINT ck_indispo_dates CHECK (fin > debut),
    INDEX idx_indispo_dates (id_medecin, debut, fin)
) ENGINE = InnoDB;

-- ===== 5. CONSULTATIONS ET ACTES (Marouan) ==============================
-- Règles : RG-06 (un RDV -> au plus une consultation), RG-07 (l'intervention garde l'acte, la dent,
-- la quantité et le prix appliqué), RG-08 (montants en DECIMAL(12,2), total jamais stocké).
-- Pas de suppression physique d'acte ni de consultation : désactivation / clôture.

-- Catalogue des actes et de leurs tarifs de référence (BF-22)
CREATE TABLE acte (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    libelle     VARCHAR(150)  NOT NULL,
    categorie   VARCHAR(60)   NULL,
    prix_base   DECIMAL(12,2) NOT NULL,
    localise    BOOLEAN       NOT NULL DEFAULT FALSE,     -- TRUE : une dent est obligatoire (BF-24)
    actif       BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_acte_libelle UNIQUE (libelle),
    CONSTRAINT ck_acte_prix CHECK (prix_base > 0)
) ENGINE = InnoDB;

-- Rencontre clinique : un dossier, un médecin, éventuellement un RDV (BF-20, BF-21)
CREATE TABLE consultation (
    id                 BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    dossier_id         BIGINT      NOT NULL,
    medecin_id         BIGINT      NOT NULL,
    rdv_id             BIGINT      NULL,
    date_consultation  DATETIME    NOT NULL,
    observation        TEXT        NULL,
    statut             VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
    date_validation    DATETIME    NULL,
    CONSTRAINT uq_consultation_rdv UNIQUE (rdv_id),                          -- RG-06
    CONSTRAINT ck_consultation_statut CHECK (statut IN ('BROUILLON', 'VALIDEE')),
    CONSTRAINT fk_consultation_dossier FOREIGN KEY (dossier_id) REFERENCES dossiers_medicaux (id_dossier),
    CONSTRAINT fk_consultation_medecin FOREIGN KEY (medecin_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_consultation_rdv     FOREIGN KEY (rdv_id)     REFERENCES rendez_vous (id_rdv)
) ENGINE = InnoDB;

CREATE INDEX idx_consultation_dossier ON consultation (dossier_id, date_consultation);

-- Acte réalisé pendant une consultation, avec libellé et prix figés (BF-23, BF-24)
CREATE TABLE intervention (
    id                     BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    consultation_id        BIGINT        NOT NULL,
    acte_id                BIGINT        NOT NULL,
    libelle_acte_snapshot  VARCHAR(150)  NOT NULL,
    dent                   VARCHAR(2)    NULL,         -- numéro FDI, NULL pour un acte global
    quantite               INT           NOT NULL,
    prix_unitaire          DECIMAL(12,2) NOT NULL,
    CONSTRAINT ck_intervention_quantite CHECK (quantite > 0),
    CONSTRAINT ck_intervention_prix CHECK (prix_unitaire >= 0),
    CONSTRAINT fk_intervention_consultation FOREIGN KEY (consultation_id) REFERENCES consultation (id),
    CONSTRAINT fk_intervention_acte FOREIGN KEY (acte_id) REFERENCES acte (id)
) ENGINE = InnoDB;

-- ===== 6. CHARGES DU CABINET (Aya) ======================================
CREATE TABLE charge (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    auteur_id   BIGINT        NOT NULL,                 -- médecin qui a saisi la dépense
    titre       VARCHAR(150)  NOT NULL,
    description VARCHAR(255),
    montant     DECIMAL(12,2) NOT NULL CHECK (montant > 0),
    date_charge DATETIME      NOT NULL,
    CONSTRAINT fk_charge_auteur FOREIGN KEY (auteur_id) REFERENCES utilisateur (id),
    INDEX idx_charge_date (date_charge)
) ENGINE = InnoDB;

-- ===== 7. FACTURES ET PAIEMENTS (Zakaria) ===============================
-- Une facture par consultation clôturée ; ses lignes sont les actes copiés au moment de la facturation.
-- id_consultation : clé étrangère vers consultation(id) du module Consultations (Marouan).
CREATE TABLE factures (
    id_facture      BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    numero          VARCHAR(30)   NOT NULL UNIQUE,                 -- ex. FAC-20261208-7B1E
    id_consultation BIGINT        NOT NULL UNIQUE,                 -- une seule facture par consultation
    id_patient      BIGINT        NOT NULL,
    date_facture    DATE          NOT NULL,
    montant_total   DECIMAL(12,2) NOT NULL,
    statut          VARCHAR(20)   NOT NULL DEFAULT 'NON_PAYEE',
    date_creation   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_factures_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient),
    CONSTRAINT fk_factures_consultation FOREIGN KEY (id_consultation) REFERENCES consultation (id),
    CONSTRAINT chk_factures_montant CHECK (montant_total > 0),
    CONSTRAINT chk_factures_statut CHECK (statut IN ('NON_PAYEE', 'PARTIELLE', 'PAYEE')),
    INDEX idx_factures_patient (id_patient)
) ENGINE = InnoDB;

CREATE TABLE facture_lignes (
    id_ligne      BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_facture    BIGINT        NOT NULL,
    libelle       VARCHAR(150)  NOT NULL,
    quantite      INT           NOT NULL,
    prix_unitaire DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_facture_lignes_facture FOREIGN KEY (id_facture) REFERENCES factures (id_facture) ON DELETE CASCADE,
    CONSTRAINT chk_facture_lignes_quantite CHECK (quantite > 0),
    CONSTRAINT chk_facture_lignes_prix CHECK (prix_unitaire >= 0)
) ENGINE = InnoDB;

CREATE TABLE paiements (
    id_paiement   BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_facture    BIGINT        NOT NULL,
    date_paiement DATE          NOT NULL,
    montant       DECIMAL(12,2) NOT NULL,
    mode_paiement VARCHAR(20)   NOT NULL,
    date_creation TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,   -- heure d'encaissement, affichée dans la caisse
    CONSTRAINT fk_paiements_facture FOREIGN KEY (id_facture) REFERENCES factures (id_facture),
    CONSTRAINT chk_paiements_montant CHECK (montant > 0),
    CONSTRAINT chk_paiements_mode CHECK (mode_paiement IN ('ESPECES', 'CARTE', 'CHEQUE', 'VIREMENT')),
    INDEX idx_paiements_date (date_paiement)
) ENGINE = InnoDB;

-- ===== 7 bis. NOTIFICATIONS ENTRE LES SESSIONS (Abdelaziz) ==============
-- Ex. la clôture d'une consultation prévient le secrétariat que la situation financière du patient a changé.
CREATE TABLE notifications (
    id_notification    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    type               VARCHAR(30)  NOT NULL,
    message            VARCHAR(300) NOT NULL,
    role_destinataire  ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
    id_destinataire    BIGINT       NULL,                    -- NULL : tous les utilisateurs du rôle
    id_emetteur        BIGINT       NULL,                    -- ne reçoit pas sa propre notification
    id_reference       BIGINT       NULL,                    -- rendez-vous, consultation ou facture selon le type
    date_creation      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lue_le             DATETIME     NULL,
    CONSTRAINT ck_notifications_type CHECK (type IN
        ('PATIENT_ARRIVE', 'PATIENT_APPELE', 'SITUATION_FINANCIERE', 'PAIEMENT_RECU')),
    CONSTRAINT fk_notifications_destinataire FOREIGN KEY (id_destinataire) REFERENCES utilisateur (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_emetteur FOREIGN KEY (id_emetteur) REFERENCES utilisateur (id) ON DELETE CASCADE,
    INDEX idx_notifications_non_lues (role_destinataire, lue_le, id_notification)
) ENGINE = InnoDB;

-- ===== 9. CERTIFICATS MÉDICAUX (Abdelaziz) ==============================
-- Rédigé par un médecin pour un patient, éventuellement à la suite d'une consultation (lien facultatif).
-- Jamais supprimé : une erreur se corrige en l'annulant (motif obligatoire), puis en rédigeant un autre certificat.
CREATE TABLE certificats (
    id_certificat    BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    numero           VARCHAR(30)   NOT NULL UNIQUE,                 -- ex. CERT-20261220-4F2A
    type_certificat  VARCHAR(30)   NOT NULL,
    id_patient       BIGINT        NOT NULL,
    id_medecin       BIGINT        NOT NULL,                        -- médecin signataire (utilisateur connecté)
    id_consultation  BIGINT        NULL,
    date_emission    DATE          NOT NULL,
    date_debut       DATE          NULL,                            -- repos et dispense seulement
    nombre_jours     INT           NULL,
    observations     VARCHAR(1000) NULL,
    statut           VARCHAR(20)   NOT NULL DEFAULT 'VALIDE',
    motif_annulation VARCHAR(255)  NULL,
    date_creation    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_certificats_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient),
    CONSTRAINT fk_certificats_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur (id),
    CONSTRAINT fk_certificats_consultation FOREIGN KEY (id_consultation) REFERENCES consultation (id),
    CONSTRAINT chk_certificats_type CHECK (type_certificat IN ('PRESENCE', 'REPOS', 'DISPENSE_SPORT', 'SOINS')),
    CONSTRAINT chk_certificats_jours CHECK (nombre_jours IS NULL OR nombre_jours BETWEEN 1 AND 90),
    CONSTRAINT chk_certificats_periode CHECK ((date_debut IS NULL) = (nombre_jours IS NULL)),
    CONSTRAINT chk_certificats_statut CHECK (statut IN ('VALIDE', 'ANNULE')),
    CONSTRAINT chk_certificats_annulation CHECK (statut = 'VALIDE' OR motif_annulation IS NOT NULL),
    INDEX idx_certificats_patient (id_patient),
    INDEX idx_certificats_date (date_emission)
) ENGINE = InnoDB;

-- ===== 10. SCHÉMA DENTAIRE (Abdelaziz) =================================
-- Numérotation FDI des dents permanentes : 11-18, 21-28, 31-38, 41-48.
-- Seules les dents et les faces notées par le médecin ont une ligne :
-- pas de ligne = dent présente, face saine. L'historique des actes reste dans intervention.dent (Marouan).
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS faces_dent, dents_patient;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE dents_patient (
    id_patient  BIGINT       NOT NULL,
    dent        TINYINT      NOT NULL,
    etat        VARCHAR(20)  NOT NULL,
    remarque    VARCHAR(255) NULL,
    maj_le      DATETIME     NOT NULL,
    id_medecin  BIGINT       NOT NULL,
    CONSTRAINT pk_dents_patient PRIMARY KEY (id_patient, dent),
    CONSTRAINT chk_dents_patient_numero CHECK (dent DIV 10 BETWEEN 1 AND 4 AND dent % 10 BETWEEN 1 AND 8),
    CONSTRAINT chk_dents_patient_etat CHECK (etat IN ('PRESENTE', 'ABSENTE', 'IMPLANT', 'COURONNE', 'A_EXTRAIRE')),
    CONSTRAINT fk_dents_patient_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient) ON DELETE CASCADE,
    CONSTRAINT fk_dents_patient_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur (id)
) ENGINE = InnoDB;

-- V vestibulaire (joue / lèvre), L linguale ou palatine (langue / palais), M mésiale (vers le milieu),
-- D distale (vers le fond), O occlusale ou bord incisif (face qui mastique).
CREATE TABLE faces_dent (
    id_patient   BIGINT       NOT NULL,
    dent         TINYINT      NOT NULL,
    face         VARCHAR(12)  NOT NULL,
    etat         VARCHAR(15)  NOT NULL,
    remarque     VARCHAR(255) NULL,
    constate_le  DATETIME     NOT NULL,
    id_medecin   BIGINT       NOT NULL,
    CONSTRAINT pk_faces_dent PRIMARY KEY (id_patient, dent, face),
    CONSTRAINT chk_faces_dent_numero CHECK (dent DIV 10 BETWEEN 1 AND 4 AND dent % 10 BETWEEN 1 AND 8),
    CONSTRAINT chk_faces_dent_face CHECK (face IN ('VESTIBULAIRE', 'LINGUALE', 'MESIALE', 'DISTALE', 'OCCLUSALE')),
    CONSTRAINT chk_faces_dent_etat CHECK (etat IN ('SAINE', 'CARIE', 'OBTURATION', 'FRACTURE', 'A_SURVEILLER')),
    CONSTRAINT fk_faces_dent_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient) ON DELETE CASCADE,
    CONSTRAINT fk_faces_dent_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur (id)
) ENGINE = InnoDB;

-- ===== 11. RAPPELS DE RENDEZ-VOUS (Abdelaziz) ===========================
-- Une ligne par tentative (canal choisi par la secrétaire, numéro, message, résultat) : rien n'est effacé.
-- OUVERT = message préparé dans WhatsApp (la secrétaire appuie sur Envoyer) ; ENVOYE = SMS accepté.
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS rappels;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE rappels (
    id_rappel       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_rdv          BIGINT       NOT NULL,
    canal           VARCHAR(10)  NOT NULL,
    telephone       VARCHAR(20)  NOT NULL,
    message         VARCHAR(500) NOT NULL,
    statut          VARCHAR(10)  NOT NULL,
    envoye_le       DATETIME     NOT NULL,
    id_utilisateur  BIGINT       NOT NULL,
    detail          VARCHAR(255) NULL,
    CONSTRAINT chk_rappels_canal CHECK (canal IN ('WHATSAPP', 'SMS')),
    CONSTRAINT chk_rappels_statut CHECK (statut IN ('ENVOYE', 'OUVERT', 'ECHEC')),
    CONSTRAINT fk_rappels_rdv FOREIGN KEY (id_rdv) REFERENCES rendez_vous (id_rdv) ON DELETE CASCADE,
    CONSTRAINT fk_rappels_utilisateur FOREIGN KEY (id_utilisateur) REFERENCES utilisateur (id),
    INDEX idx_rappels_rdv (id_rdv, statut)
) ENGINE = InnoDB;

-- ===== 12. STOCK DES MÉDICAMENTS ET PRODUITS (Abdelaziz) =================
-- Stock tenu par lot (péremption) ; chaque entrée, sortie ou retrait de lot périmé laisse une trace.
-- Tables préfixées stock_ : le catalogue des médicaments prescrits reste celui de Hamza (medicaments).
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS stock_mouvements, stock_lots, stock_produits;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE stock_produits (
    id_produit    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom           VARCHAR(120) NOT NULL,
    categorie     VARCHAR(20)  NOT NULL,
    unite         VARCHAR(30)  NOT NULL,
    seuil_alerte  INT          NOT NULL DEFAULT 0,
    fournisseur   VARCHAR(120) NULL,
    actif         BOOLEAN      NOT NULL DEFAULT TRUE,     -- pas de suppression : un produit épuisé est retiré
    CONSTRAINT uk_stock_produits_nom UNIQUE (nom),
    CONSTRAINT chk_stock_produits_categorie CHECK (categorie IN ('MEDICAMENT', 'CONSOMMABLE', 'HYGIENE', 'MATERIEL')),
    CONSTRAINT chk_stock_produits_seuil CHECK (seuil_alerte BETWEEN 0 AND 10000)
) ENGINE = InnoDB;

CREATE TABLE stock_lots (
    id_lot           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_produit       BIGINT      NOT NULL,
    numero_lot       VARCHAR(40) NULL,
    date_peremption  DATE        NULL,                     -- NULL : produit qui ne périme pas
    quantite         INT         NOT NULL,
    date_entree      DATE        NOT NULL,
    CONSTRAINT fk_stock_lots_produit FOREIGN KEY (id_produit) REFERENCES stock_produits (id_produit),
    CONSTRAINT chk_stock_lots_quantite CHECK (quantite >= 0),
    INDEX idx_stock_lots_produit (id_produit, date_peremption)
) ENGINE = InnoDB;

CREATE TABLE stock_mouvements (
    id_mouvement    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_produit      BIGINT       NOT NULL,
    id_lot          BIGINT       NULL,
    type            VARCHAR(10)  NOT NULL,
    quantite        INT          NOT NULL,
    date_mouvement  DATETIME     NOT NULL,
    motif           VARCHAR(255) NULL,
    id_utilisateur  BIGINT       NOT NULL,
    CONSTRAINT fk_stock_mouvements_produit FOREIGN KEY (id_produit) REFERENCES stock_produits (id_produit),
    CONSTRAINT fk_stock_mouvements_lot FOREIGN KEY (id_lot) REFERENCES stock_lots (id_lot),
    CONSTRAINT fk_stock_mouvements_utilisateur FOREIGN KEY (id_utilisateur) REFERENCES utilisateur (id),
    CONSTRAINT chk_stock_mouvements_type CHECK (type IN ('ENTREE', 'SORTIE', 'PERIME')),
    CONSTRAINT chk_stock_mouvements_quantite CHECK (quantite > 0),
    INDEX idx_stock_mouvements_produit (id_produit, date_mouvement)
) ENGINE = InnoDB;

-- =====================================================================
-- DONNÉES DE DÉMONSTRATION
-- Chacun ajoute ses données à la suite, dans l'ordre des sections ci-dessus.
-- =====================================================================

-- ----- 1. Utilisateurs (Abdelaziz)
-- Comptes : admin / Admin@2026 ; dr.alami et dr.bennani / Medecin@2026 ; sara / Secret@2026
INSERT INTO utilisateur (id, login, mot_de_passe, nom_complet, role) VALUES
    (1, 'admin',      '$2a$10$bXpRJLb50XCZplFpsl/6se5kOv2Rv8Cp9mhBwIvjSAnsj6ib0dbVe', 'Administrateur',   'ADMIN'),
    (2, 'dr.alami',   '$2a$10$RRSSer2dQa4H45iajpgcOOjeZUKghtJvF0cDGXxZ7qQUagPmRaGf6', 'Dr Youssef Alami', 'MEDECIN'),
    (3, 'sara',       '$2a$10$0GzdIecvtAj.GdqIiw/m/e/oSYOA8TpeZ6mPKAcW18vgBKSiVDieu', 'Sara Idrissi',     'SECRETAIRE'),
    (4, 'dr.bennani', '$2a$10$RRSSer2dQa4H45iajpgcOOjeZUKghtJvF0cDGXxZ7qQUagPmRaGf6', 'Dr Salma Bennani', 'MEDECIN');

-- ----- 3. Patients, dossiers et antécédents : données de démonstration de DentalPro
INSERT INTO patients (
    id_patient, nom, prenom, age, date_naissance, sexe, cin,
    telephone, email, adresse, profession, groupe_sanguin,
    mutuelle, numero_assurance,
    contact_urgence_nom, contact_urgence_telephone
)
VALUES
    (1, 'Alami', 'Sara', 20, '2006-04-12', 'Femme', 'PA001001',
     '0611000001', 'sara.alami@example.ma', '12 rue Al Massira, Casablanca',
     'Étudiante', 'A_POSITIF', 'CNSS', 'ASS-PAT-001',
     'Khadija Alami', '0621000001'),

    (2, 'Badri', 'Youssef', 22, '2004-02-18', 'Homme', 'PA001002',
     '0611000002', 'youssef.badri@example.ma', '8 avenue Mohammed V, Rabat',
     'Technicien informatique', 'O_POSITIF', 'CNSS', 'ASS-PAT-002',
     'Ahmed Badri', '0621000002'),

    (4, 'Kamil', 'Mehdi', 23, '2003-07-09', 'Homme', 'PA001004',
     '0611000004', 'mehdi.kamil@example.ma', '24 quartier Agdal, Rabat',
     'Ingénieur', 'B_POSITIF', 'CNOPS', 'ASS-PAT-004',
     'Nadia Kamil', '0621000004'),

    (5, 'Rokh', 'Zakaria', 18, '2008-01-27', 'Homme', 'PA001005',
     '0611000005', 'zakaria.rokh@example.ma', '5 boulevard Zerktouni, Casablanca',
     'Étudiant', 'AB_POSITIF', 'RAMED', 'ASS-PAT-005',
     'Samira Rokh', '0621000005'),

    (6, 'Hasani', 'Ilyas', 17, '2009-03-14', 'Homme', 'PA001006',
     '0611000006', 'ilyas.hasani@example.ma', '17 rue Ibn Sina, Mohammedia',
     'Lycéen', 'O_NEGATIF', 'CNSS', 'ASS-PAT-006',
     'Mustapha Hasani', '0621000006'),

    (7, 'El Yadini', 'Salma', 20, '2006-08-22', 'Femme', 'PA001007',
     '0611000007', 'salma.yadini@example.ma', '31 quartier Maarif, Casablanca',
     'Étudiante', 'A_NEGATIF', 'CNOPS', 'ASS-PAT-007',
     'Leïla Amine', '0621000007'),

    (8, 'El Ghali', 'Tanae', 30, '1996-05-05', 'Femme', 'PA001008',
     '0611000008', 'elghali.tanae@example.ma', '10 avenue Hassan II, Marrakech',
     'Comptable', 'B_NEGATIF', 'CNSS', 'ASS-PAT-008',
     'Aymane El Fassi', '0621000008'),

    (9, 'Ayman', 'Hamza', 26, '2000-09-11', 'Homme', 'PA001009',
     '0611000009', 'hamza.ayman@example.ma', '6 quartier Al Qods, Tanger',
     'Commercial', 'AB_NEGATIF', 'Assurance privée', 'ASS-PAT-009',
     'Meryem Ayman', '0621000009'),

    (10, 'El Midaoui', 'Btihal', 27, '1999-06-19', 'Femme', 'PA001010',
     '0611000010', 'midaoui.btihal@example.ma', '45 rue des FAR, Fès',
     'Enseignante', 'INCONNU', 'CNOPS', 'ASS-PAT-010',
     'Aziz El Ghali', '0621000010'),
    (11, 'Bennani', 'Nora', 34, '1992-02-04', 'Femme', 'PA001011',
     '0611000011', 'nora.bennani@example.ma', 'Hay Riad, Rabat', 'Architecte',
     'O_POSITIF', 'CNSS', 'ASS-PAT-011', 'Karim Bennani', '0621000011'),
    (12, 'Chraibi', 'Adil', 41, '1985-10-16', 'Homme', 'PA001012',
     '0611000012', 'adil.chraibi@example.ma', 'Palmier, Casablanca', 'Pharmacien',
     'A_POSITIF', 'CNOPS', 'ASS-PAT-012', 'Salma Chraibi', '0621000012'),
    (13, 'Fassi', 'Meryem', 29, '1997-01-23', 'Femme', 'PA001013',
     '0611000013', 'meryem.fassi@example.ma', 'Centre-ville, Meknès', 'Avocate',
     'B_POSITIF', 'Assurance privée', 'ASS-PAT-013', 'Othmane Fassi', '0621000013'),
    (14, 'Idrissi', 'Anas', 52, '1974-11-08', 'Homme', 'PA001014',
     '0611000014', 'anas.idrissi@example.ma', 'Souissi, Rabat', 'Professeur',
     'AB_POSITIF', 'CNOPS', 'ASS-PAT-014', 'Lamia Idrissi', '0621000014'),
    (15, 'Lahlou', 'Imane', 38, '1988-07-30', 'Femme', 'PA001015',
     '0611000015', 'imane.lahlou@example.ma', 'Gueliz, Marrakech', 'Médecin généraliste',
     'O_NEGATIF', 'CNSS', 'ASS-PAT-015', 'Yassine Lahlou', '0621000015'),
    (16, 'Mansouri', 'Rachid', 46, '1980-03-12', 'Homme', 'PA001016',
     '0611000016', 'rachid.mansouri@example.ma', 'Malabata, Tanger', 'Entrepreneur',
     'A_NEGATIF', 'Assurance privée', 'ASS-PAT-016', 'Souad Mansouri', '0621000016'),
    (17, 'Naciri', 'Aya', 24, '2002-05-21', 'Femme', 'PA001017',
     '0611000017', 'aya.naciri@example.ma', 'Narjiss, Fès', 'Designer',
     'B_NEGATIF', 'CNSS', 'ASS-PAT-017', 'Hassan Naciri', '0621000017'),
    (18, 'Ouazzani', 'Omar', 61, '1965-09-14', 'Homme', 'PA001018',
     '0611000018', 'omar.ouazzani@example.ma', 'Californie, Casablanca', 'Retraité',
     'AB_NEGATIF', 'CNOPS', 'ASS-PAT-018', 'Sara Ouazzani', '0621000018'),
    (19, 'Tazi', 'Hiba', 31, '1995-12-03', 'Femme', 'PA001019',
     '0611000019', 'hiba.tazi@example.ma', 'Agdal, Rabat', 'Journaliste',
     'O_POSITIF', 'CNSS', 'ASS-PAT-019', 'Mehdi Tazi', '0621000019'),
    (20, 'Zerouali', 'Samir', 36, '1990-06-25', 'Homme', 'PA001020',
     '0611000020', 'samir.zerouali@example.ma', 'Bourgogne, Casablanca', 'Consultant',
     'A_POSITIF', 'Assurance privée', 'ASS-PAT-020', 'Nadia Zerouali', '0621000020');

-- Dossier initial de chaque patient, créé par dr.alami (utilisateur 2).
INSERT INTO dossiers_medicaux (
    numero_dossier, id_patient, id_medecin_createur
)
SELECT CONCAT('DM-', LPAD(id_patient, 8, '0')), id_patient, 2
FROM patients;

-- Référentiel initial des antécédents.
INSERT INTO antecedents (id_antecedent, code, type, libelle, description, priorite)
VALUES
    (1, 'ALLERGIE_ANESTHESIQUE', 'ALLERGIE',
     'Allergie aux anesthésiques locaux',
     'Risque de réaction grave pendant une anesthésie dentaire.', 'CRITIQUE'),
    (2, 'ALLERGIE_PENICILLINE', 'ALLERGIE',
     'Allergie à la pénicilline ou aux antibiotiques',
     'À vérifier avant toute prescription antibiotique.', 'CRITIQUE'),
    (3, 'CONTRE_INDICATION_ASPIRINE', 'CONTRE_INDICATION',
     'Contre-indication ou allergie à l’aspirine',
     'À vérifier avant prescription et en cas de risque hémorragique.', 'CRITIQUE'),
    (4, 'ALLERGIE_LATEX', 'ALLERGIE',
     'Allergie au latex ou aux matériaux dentaires', NULL, 'ELEVEE'),
    (5, 'ANTICOAGULANT', 'TRAITEMENT_EN_COURS',
     'Traitement anticoagulant ou antiagrégant',
     'Influence le risque hémorragique pendant et après les soins.', 'CRITIQUE'),
    (6, 'BISPHOSPHONATES', 'TRAITEMENT_EN_COURS',
     'Traitement par bisphosphonates ou anti-résorptifs',
     'Risque d’ostéonécrose lors de certains actes invasifs.', 'CRITIQUE'),
    (7, 'TROUBLE_COAGULATION', 'MALADIE_CHRONIQUE',
     'Trouble de coagulation ou risque hémorragique', NULL, 'CRITIQUE'),
    (8, 'CARDIOPATHIE', 'MALADIE_CHRONIQUE',
     'Maladie cardiovasculaire, valve ou pacemaker', NULL, 'ELEVEE'),
    (9, 'DIABETE', 'MALADIE_CHRONIQUE', 'Diabète',
     'Peut modifier la cicatrisation et le risque infectieux.', 'ELEVEE'),
    (10, 'GROSSESSE', 'CONTRE_INDICATION', 'Grossesse ou allaitement',
     'À prendre en compte pour la radiologie et les prescriptions.', 'ELEVEE'),
    (11, 'MALADIE_INFECTIEUSE', 'MALADIE_CHRONIQUE',
     'Hépatite, VIH ou autre maladie infectieuse', NULL, 'ELEVEE'),
    (12, 'ASTHME', 'MALADIE_CHRONIQUE', 'Asthme ou maladie respiratoire', NULL, 'MOYENNE'),
    (13, 'EPILEPSIE', 'MALADIE_CHRONIQUE', 'Épilepsie ou trouble neurologique', NULL, 'ELEVEE'),
    (14, 'MALADIE_RENALE_HEPATIQUE', 'MALADIE_CHRONIQUE',
     'Maladie rénale ou hépatique', 'Peut modifier le choix et le dosage des médicaments.', 'ELEVEE'),
    (15, 'REACTION_SOIN_DENTAIRE', 'CONTRE_INDICATION',
     'Réaction antérieure à une anesthésie ou à un soin dentaire', NULL, 'ELEVEE'),
    (16, 'MALADIE_HEREDITAIRE', 'MALADIE_HEREDITAIRE',
     'Maladie héréditaire importante', NULL, 'MOYENNE'),
    (17, 'CHIRURGIE_IMPORTANTE', 'CHIRURGIE_ANTERIEURE',
     'Intervention chirurgicale ou hospitalisation importante', NULL, 'MOYENNE'),
    (18, 'TABAC_ALCOOL', 'HABITUDE_A_RISQUE',
     'Tabac, alcool ou autre habitude à risque', NULL, 'MOYENNE'),
    (19, 'AUTRE_ANTECEDENT', 'AUTRE', 'Autre information médicale importante', NULL, 'FAIBLE');

-- ----- 4. Rendez-vous de démonstration (conservés pour les consultations de Marouan)
-- Datés d'AUJOURD'HUI pour que la démonstration marche quel que soit le jour où la base est créée.
-- Identifiants et statuts conservés pour les scénarios de démonstration.
INSERT INTO rendez_vous (id_rdv, id_patient, id_medecin, debut, fin, motif, statut, heure_arrivee) VALUES
    (1, 1, 2, CURRENT_DATE + INTERVAL 9 HOUR,  CURRENT_DATE + INTERVAL 570 MINUTE,  'Douleur dentaire', 'ARRIVE',   CURRENT_DATE + INTERVAL 535 MINUTE),
    (2, 2, 2, CURRENT_DATE + INTERVAL 10 HOUR, CURRENT_DATE + INTERVAL 630 MINUTE,  'Contrôle',         'ARRIVE',   CURRENT_DATE + INTERVAL 595 MINUTE),
    (3, 4, 4, CURRENT_DATE + INTERVAL 11 HOUR, CURRENT_DATE + INTERVAL 690 MINUTE,  'Détartrage',       'ARRIVE',   CURRENT_DATE + INTERVAL 655 MINUTE),
    (4, 1, 2, CURRENT_DATE + INTERVAL 16 HOUR, CURRENT_DATE + INTERVAL 990 MINUTE,  'Suivi',            'PLANIFIE', NULL);

-- ----- 5. Consultations et actes (Marouan)
INSERT INTO acte (id, libelle, categorie, prix_base, localise) VALUES
    (1, 'Consultation et examen',        'Diagnostic',  200.00, FALSE),
    (2, 'Radiographie panoramique',      'Diagnostic',  300.00, FALSE),
    (3, 'Détartrage complet',            'Prévention',  400.00, FALSE),
    (4, 'Obturation composite',          'Soins',       450.00, TRUE),
    (5, 'Traitement de canal (molaire)', 'Endodontie', 1200.00, TRUE),
    (6, 'Extraction simple',             'Chirurgie',   350.00, TRUE),
    (7, 'Couronne céramo-métallique',    'Prothèse',   2500.00, TRUE);

-- Historique : consultation clôturée de Sara Alami (dossier 1) par Dr Alami, 400 + 450 = 850 DH
INSERT INTO consultation (id, dossier_id, medecin_id, rdv_id, date_consultation, observation, statut, date_validation)
VALUES (1, 1, 2, NULL, CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR,
        'Tartre abondant, carie occlusale sur 36.', 'VALIDEE', CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 640 MINUTE);

INSERT INTO intervention (consultation_id, acte_id, libelle_acte_snapshot, dent, quantite, prix_unitaire) VALUES
    (1, 3, 'Détartrage complet',   NULL, 1, 400.00),
    (1, 4, 'Obturation composite', '36', 1, 450.00);

-- ----- 7. Facturation (Zakaria) : la consultation 1 (clôturée) est facturée et a reçu un acompte ;
-- les consultations clôturées pendant la démonstration restent à facturer.
INSERT INTO factures (id_facture, numero, id_consultation, id_patient, date_facture, montant_total, statut)
SELECT 1, CONCAT('FAC-', DATE_FORMAT(c.date_validation, '%Y%m%d'), '-0001'), c.id, d.id_patient,
       DATE(c.date_validation), 850.00, 'PARTIELLE'
FROM consultation c JOIN dossiers_medicaux d ON d.id_dossier = c.dossier_id
WHERE c.id = 1;
INSERT INTO facture_lignes (id_facture, libelle, quantite, prix_unitaire) VALUES
    (1, 'Détartrage complet', 1, 400.00),
    (1, 'Obturation composite', 1, 450.00);
INSERT INTO paiements (id_facture, date_paiement, montant, mode_paiement) VALUES
    (1, CURRENT_DATE - INTERVAL 17 DAY, 300.00, 'ESPECES');
-- ===== 8. ORDONNANCES ET MÉDICAMENTS (Hamza) =============================
-- Une ordonnance est émise par le médecin pour une consultation ; ses lignes sont les médicaments prescrits.
-- id_consultation référence consultation(id) du module Consultations (Marouan).
CREATE TABLE medicaments (
    id_medicament BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom           VARCHAR(120) NOT NULL,                 -- dénomination commune
    forme         VARCHAR(40)  NOT NULL,                 -- comprimé, gélule, sirop, bain de bouche, gel...
    dosage        VARCHAR(40),
    actif         BOOLEAN      NOT NULL DEFAULT TRUE,    -- un médicament retiré n'est plus proposé
    CONSTRAINT uk_medicaments UNIQUE (nom, forme, dosage)
) ENGINE = InnoDB;

CREATE TABLE ordonnances (
    id_ordonnance   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    numero          VARCHAR(30)  NOT NULL UNIQUE,         -- ex. ORD-20261207-4F2A
    id_consultation BIGINT       NOT NULL,
    id_patient      BIGINT       NOT NULL,
    id_medecin      BIGINT       NOT NULL,
    date_emission   DATE         NOT NULL,
    remarques       VARCHAR(500),
    date_creation   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ordonnances_patient FOREIGN KEY (id_patient) REFERENCES patients (id_patient),
    CONSTRAINT fk_ordonnances_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur (id),
    CONSTRAINT fk_ordonnances_consultation FOREIGN KEY (id_consultation) REFERENCES consultation (id),
    INDEX idx_ordonnances_consultation (id_consultation),
    INDEX idx_ordonnances_medecin (id_medecin, date_emission)
) ENGINE = InnoDB;

CREATE TABLE ordonnance_medicaments (
    id_ligne      BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_ordonnance BIGINT       NOT NULL,
    id_medicament BIGINT       NOT NULL,
    posologie     VARCHAR(200) NOT NULL,
    duree_jours   INT          NOT NULL,
    quantite      INT          NOT NULL,
    CONSTRAINT fk_lignes_ordonnance FOREIGN KEY (id_ordonnance) REFERENCES ordonnances (id_ordonnance) ON DELETE CASCADE,
    CONSTRAINT fk_lignes_medicament FOREIGN KEY (id_medicament) REFERENCES medicaments (id_medicament),
    CONSTRAINT uk_lignes_medicament UNIQUE (id_ordonnance, id_medicament),   -- pas deux fois le même médicament
    CONSTRAINT chk_lignes_duree CHECK (duree_jours BETWEEN 1 AND 365),
    CONSTRAINT chk_lignes_quantite CHECK (quantite BETWEEN 1 AND 99)
) ENGINE = InnoDB;

-- ----- 8. Catalogue des médicaments (Hamza) : médicaments courants en cabinet dentaire (DCI)
INSERT INTO medicaments (id_medicament, nom, forme, dosage) VALUES
    (1,  'Amoxicilline',              'comprimé',       '1 g'),
    (2,  'Amoxicilline',              'gélule',         '500 mg'),
    (3,  'Clindamycine',              'gélule',         '300 mg'),
    (4,  'Métronidazole',             'comprimé',       '500 mg'),
    (5,  'Paracétamol',               'comprimé',       '1 g'),
    (6,  'Ibuprofène',                'comprimé',       '400 mg'),
    (7,  'Chlorhexidine',             'bain de bouche', '0,12 %'),
    (8,  'Acide hyaluronique',        'gel gingival',   NULL),
    (9,  'Fluorure de sodium',        'dentifrice',     '1450 ppm');
-- Ordonnance de démonstration : consultation 1 (Sara Alami, Dr Alami)
INSERT INTO ordonnances (id_ordonnance, numero, id_consultation, id_patient, id_medecin, date_emission, remarques) VALUES
    (1, 'ORD-DEMO-0001', 1, 1, 2, CURRENT_DATE - INTERVAL 18 DAY, 'Éviter les aliments chauds pendant deux heures.');
INSERT INTO ordonnance_medicaments (id_ordonnance, id_medicament, posologie, duree_jours, quantite) VALUES
    (1, 5, '1 comprimé toutes les 6 heures en cas de douleur', 3, 1),
    (1, 7, '1 bain de bouche matin et soir après le brossage', 7, 1);

-- ----- 9. Certificats (Abdelaziz)
INSERT INTO certificats (numero, type_certificat, id_patient, id_medecin, date_emission, date_debut, nombre_jours,
                         observations, statut, motif_annulation) VALUES
    ('CERT-DEMO-0001', 'PRESENCE', 1, 2, CURRENT_DATE - INTERVAL 3 DAY, NULL, NULL, NULL, 'VALIDE', NULL),
    ('CERT-DEMO-0002', 'REPOS', 2, 2, CURRENT_DATE - INTERVAL 1 DAY, CURRENT_DATE - INTERVAL 1 DAY, 2,
     'Extraction de la dent de sagesse inférieure droite.', 'VALIDE', NULL),
    ('CERT-DEMO-0003', 'DISPENSE_SPORT', 4, 4, CURRENT_DATE, CURRENT_DATE, 7, NULL, 'ANNULE',
     'Erreur sur la durée : certificat refait.');

-- ----- 10. Schéma dentaire (Abdelaziz) : Dr Alami (id 2).
-- Patient 1 : la carie occlusale de la 36 a été obturée à la consultation 1 (voir intervention).
INSERT INTO dents_patient (id_patient, dent, etat, remarque, maj_le, id_medecin) VALUES
    (1, 18, 'ABSENTE',  'Dent de sagesse extraite en 2023.',  CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 21, 'COURONNE', 'Couronne céramique.',                CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 38, 'A_EXTRAIRE', 'Dent de sagesse incluse, à revoir.', CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (2, 26, 'IMPLANT',  NULL,                                  CURRENT_DATE - INTERVAL 40 DAY + INTERVAL 11 HOUR, 2);
INSERT INTO faces_dent (id_patient, dent, face, etat, remarque, constate_le, id_medecin) VALUES
    (1, 36, 'OCCLUSALE',    'OBTURATION',   'Composite, consultation du jour.', CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 46, 'MESIALE',      'CARIE',        'Carie débutante.',                 CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 46, 'OCCLUSALE',    'CARIE',        NULL,                               CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 16, 'DISTALE',      'A_SURVEILLER', 'Sillon coloré.',                   CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 11, 'VESTIBULAIRE', 'FRACTURE',     'Petit éclat d''émail.',            CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (1, 24, 'DISTALE',      'OBTURATION',   NULL,                               CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 2),
    (2, 37, 'OCCLUSALE',    'CARIE',        NULL,                               CURRENT_DATE - INTERVAL 40 DAY + INTERVAL 11 HOUR, 2);

-- ----- 11. Rappels (Abdelaziz) : rendez-vous de DEMAIN à rappeler ; celui de Zakaria Rokh l'a déjà été par SMS.
INSERT INTO rendez_vous (id_patient, id_medecin, debut, fin, motif, statut) VALUES
    (5, 2, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 9 HOUR,  CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 570 MINUTE, 'Contrôle',            'CONFIRME'),
    (6, 2, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 10 HOUR, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 630 MINUTE, 'Détartrage',          'PLANIFIE'),
    (7, 4, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 11 HOUR, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 690 MINUTE, 'Douleur molaire',     'PLANIFIE'),
    (8, 2, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 15 HOUR, CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 930 MINUTE, 'Suivi orthodontique', 'PLANIFIE');
INSERT INTO rappels (id_rdv, canal, telephone, message, statut, envoye_le, id_utilisateur, detail)
SELECT r.id_rdv, 'SMS', '+212611000005',
       'Bonjour Zakaria Rokh, nous vous rappelons votre rendez-vous au cabinet dentaire DentalSoft demain à 09h00 avec Dr Youssef Alami.',
       'ENVOYE', NOW() - INTERVAL 1 HOUR, 3, 'SIMU-DEMO-1'
FROM rendez_vous r WHERE r.id_patient = 5 AND r.debut >= CURRENT_DATE + INTERVAL 1 DAY ORDER BY r.debut LIMIT 1;

-- ----- 12. Stock (Abdelaziz) : un produit de chaque situation (en stock, péremption proche, à commander,
-- lot périmé à retirer, rupture). Dates relatives au jour de création de la base.
INSERT INTO stock_produits (id_produit, nom, categorie, unite, seuil_alerte, fournisseur) VALUES
    (1, 'Articaïne 4 % adrénalinée',        'MEDICAMENT',  'carpule',          50, 'Dépôt dentaire de Rabat'),
    (2, 'Lidocaïne 2 %',                     'MEDICAMENT',  'carpule',          30, 'Dépôt dentaire de Rabat'),
    (3, 'Amoxicilline 1 g',                  'MEDICAMENT',  'boîte',             5, 'Pharmacie Agdal'),
    (4, 'Chlorhexidine 0,12 % bain de bouche', 'MEDICAMENT', 'flacon',            6, 'Pharmacie Agdal'),
    (5, 'Gants nitrile taille M',            'CONSOMMABLE', 'boîte de 100',     10, 'Medica Distribution'),
    (6, 'Composite teinte A2',               'CONSOMMABLE', 'seringue',          4, 'Dépôt dentaire de Rabat'),
    (7, 'Sachets de stérilisation',          'HYGIENE',     'paquet de 200',     5, 'Medica Distribution'),
    (8, 'Fraises diamantées assorties',      'MATERIEL',    'boîte',             3, 'Dépôt dentaire de Rabat');
INSERT INTO stock_lots (id_lot, id_produit, numero_lot, date_peremption, quantite, date_entree) VALUES
    (1, 1, 'AR-2311', CURRENT_DATE + INTERVAL 200 DAY, 110, CURRENT_DATE - INTERVAL 20 DAY),
    (2, 2, 'LI-0907', CURRENT_DATE + INTERVAL 18 DAY,   40, CURRENT_DATE - INTERVAL 60 DAY),
    (3, 3, 'AM-1102', CURRENT_DATE + INTERVAL 300 DAY,   4, CURRENT_DATE - INTERVAL 30 DAY),
    (4, 4, 'CH-0415', CURRENT_DATE - INTERVAL 10 DAY,    3, CURRENT_DATE - INTERVAL 200 DAY),
    (5, 4, 'CH-0821', CURRENT_DATE + INTERVAL 150 DAY,  10, CURRENT_DATE - INTERVAL 15 DAY),
    (6, 5, NULL,      NULL,                             25, CURRENT_DATE - INTERVAL 12 DAY),
    (7, 7, NULL,      NULL,                             12, CURRENT_DATE - INTERVAL 40 DAY),
    (8, 8, NULL,      NULL,                              6, CURRENT_DATE - INTERVAL 90 DAY);
INSERT INTO stock_mouvements (id_produit, id_lot, type, quantite, date_mouvement, motif, id_utilisateur) VALUES
    (1, 1, 'ENTREE', 120, CURRENT_DATE - INTERVAL 20 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (1, 1, 'SORTIE',  10, CURRENT_DATE - INTERVAL 18 DAY + INTERVAL 10 HOUR, 'Utilisation au cabinet', 2),
    (2, 2, 'ENTREE',  40, CURRENT_DATE - INTERVAL 60 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (3, 3, 'ENTREE',   4, CURRENT_DATE - INTERVAL 30 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (4, 4, 'ENTREE',   3, CURRENT_DATE - INTERVAL 200 DAY + INTERVAL 9 HOUR, 'Livraison',              3),
    (4, 5, 'ENTREE',  10, CURRENT_DATE - INTERVAL 15 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (5, 6, 'ENTREE',  25, CURRENT_DATE - INTERVAL 12 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (7, 7, 'ENTREE',  12, CURRENT_DATE - INTERVAL 40 DAY + INTERVAL 9 HOUR,  'Livraison',              3),
    (8, 8, 'ENTREE',   6, CURRENT_DATE - INTERVAL 90 DAY + INTERVAL 9 HOUR,  'Livraison',              3);
