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
DROP TABLE IF EXISTS paiements, factures, paiement, charge, intervention, consultation, acte, rendez_vous,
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


-- ===== 2. MÉDECINS (Souhaila) ===========================================
-- À ajouter par Souhaila : table medecin (id_medecin = utilisateur.id, nom, prenom, actif).

-- ===== 3. PATIENTS ET DOSSIERS (Hamza) ==================================
-- À ajouter par Hamza : patient (id_patient, nom, prenom, archive...) et dossier_medical (id, patient_id, numero).

-- ===== 4. RENDEZ-VOUS ET FILE D'ATTENTE (Souhaila) ======================
-- À ajouter par Souhaila : rendez_vous (id_rdv, id_patient, id_medecin, debut, statut, heure_arrivee...).

-- ===== 5. CONSULTATIONS ET ACTES (Marouan) ==============================
-- À ajouter par Marouan : acte, consultation, intervention.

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
-- À ajouter par Zakaria : factures, paiements.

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
