-- PROPOSITION DE SECTIONS A INTEGRER AU schema.sql COMMUN PAR L'INTEGRATEUR.
-- Ne pas exécuter directement : sections à insérer par Abdelaziz dans le schema.sql commun.
-- Contrat vérifié dans Module_Patient.zip (commit bd99671a1a1a7168231fad3495dc74b9c7b1c71b).
-- Au début du schema commun, ajouter indisponibilite_medecin à la liste DROP TABLE
-- avant rendez_vous / medecin. Ne pas recréer la table patients ici.
-- Section 2, après utilisateur :
CREATE TABLE medecin (
    id_medecin BIGINT NOT NULL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL DEFAULT '',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_medecin_utilisateur FOREIGN KEY (id_medecin) REFERENCES utilisateur(id)
) ENGINE=InnoDB;

-- Section 4, après création de la table patients réelle :
-- patients.id_patient : BIGINT signé, clé primaire, vérifié dans le schéma du module Patient.
CREATE TABLE rendez_vous (
    id_rdv BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_patient BIGINT NOT NULL,
    id_medecin BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(255),
    statut VARCHAR(20) NOT NULL DEFAULT 'PLANIFIE',
    heure_arrivee DATETIME NULL,
    CONSTRAINT fk_rdv_patient FOREIGN KEY (id_patient) REFERENCES patients(id_patient),
    CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin) REFERENCES medecin(id_medecin),
    CONSTRAINT ck_rdv_dates CHECK (fin > debut),
    CONSTRAINT ck_rdv_statut CHECK (statut IN ('PLANIFIE','CONFIRME','ARRIVE','EN_COURS','TERMINE','ANNULE','ABSENT')),
    INDEX idx_rdv_medecin_dates (id_medecin, debut, fin),
    INDEX idx_rdv_file (id_medecin, statut, heure_arrivee, id_rdv),
    INDEX idx_rdv_patient (id_patient)
) ENGINE=InnoDB;
CREATE TABLE indisponibilite_medecin (
    id_indisponibilite BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_medecin BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(255) NOT NULL,
    CONSTRAINT fk_indispo_medecin FOREIGN KEY (id_medecin) REFERENCES medecin(id_medecin),
    CONSTRAINT ck_indispo_dates CHECK (fin > debut),
    INDEX idx_indispo_dates (id_medecin, debut, fin)
) ENGINE=InnoDB;
-- Après les INSERT utilisateur : aucun compte ni donnée personnelle supplémentaire.
INSERT INTO medecin (id_medecin, nom, prenom, actif)
SELECT id, nom_complet, '', actif FROM utilisateur WHERE role='MEDECIN';
