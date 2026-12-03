-- =========================================================
-- ALPHA PHARMACIE
-- MPD MySQL 8.0+
-- =========================================================

CREATE DATABASE IF NOT EXISTS alpha_pharmacie
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE alpha_pharmacie;

-- Pour recreer la base depuis zero, decommenter la ligne suivante :
-- DROP DATABASE alpha_pharmacie;

-- 1. ROLE
CREATE TABLE ROLE (
    id_role INT AUTO_INCREMENT PRIMARY KEY,
    nom_role VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(255) NULL
) ENGINE=InnoDB;

-- 2. UTILISATEUR
CREATE TABLE UTILISATEUR (
    id_utilisateur INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NOT NULL,
    login VARCHAR(60) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    telephone VARCHAR(20) NULL,
    email VARCHAR(120) NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_role INT NOT NULL,
    CONSTRAINT fk_utilisateur_role
      FOREIGN KEY (id_role) REFERENCES ROLE(id_role)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_utilisateur_role (id_role),
    INDEX idx_utilisateur_actif (actif)
) ENGINE=InnoDB;

-- 3. MEDICAMENT
CREATE TABLE MEDICAMENT (
    id_medicament INT AUTO_INCREMENT PRIMARY KEY,
    nom_medicament VARCHAR(150) NOT NULL,
    reference_medicament VARCHAR(40) NOT NULL UNIQUE,
    description TEXT NULL,
    prix_vente DECIMAL(10,2) NOT NULL,
    quantite_disponible INT NOT NULL DEFAULT 0,
    seuil_minimum INT NOT NULL DEFAULT 0,
    date_expiration DATE NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    type_produit VARCHAR(20) NOT NULL DEFAULT 'PHARMACIE',
    CONSTRAINT chk_medicament_prix CHECK (prix_vente >= 0),
    CONSTRAINT chk_medicament_quantite CHECK (quantite_disponible >= 0),
    CONSTRAINT chk_medicament_seuil CHECK (seuil_minimum >= 0),
    CONSTRAINT chk_medicament_type
      CHECK (type_produit IN ('PHARMACIE', 'PARAPHARMACIE')),
    INDEX idx_medicament_nom (nom_medicament),
    INDEX idx_medicament_actif (actif)
) ENGINE=InnoDB;

-- 4. CATEGORIE
CREATE TABLE CATEGORIE (
    id_categorie INT AUTO_INCREMENT PRIMARY KEY,
    nom_categorie VARCHAR(80) NOT NULL UNIQUE,
    description TEXT NULL
) ENGINE=InnoDB;

-- 5. CATEGORIE_MEDICAMENT
-- Relation entre categories et medicaments.
CREATE TABLE CATEGORIE_MEDICAMENT (
    id_categorie INT NOT NULL,
    id_medicament INT NOT NULL,
    PRIMARY KEY (id_categorie, id_medicament),
    CONSTRAINT fk_catmed_categorie
      FOREIGN KEY (id_categorie) REFERENCES CATEGORIE(id_categorie)
      ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_catmed_medicament
      FOREIGN KEY (id_medicament) REFERENCES MEDICAMENT(id_medicament)
      ON UPDATE CASCADE ON DELETE CASCADE,
    INDEX idx_catmed_medicament (id_medicament)
) ENGINE=InnoDB;

-- 6. CLIENT
CREATE TABLE CLIENT (
    id_client INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NULL,
    telephone VARCHAR(20) NULL,
    email VARCHAR(120) NULL,
    adresse VARCHAR(255) NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INT NOT NULL,
    CONSTRAINT fk_client_utilisateur
      FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_client_nom (nom),
    INDEX idx_client_utilisateur (id_utilisateur)
) ENGINE=InnoDB;

-- 7. FOURNISSEUR
CREATE TABLE FOURNISSEUR (
    id_fournisseur INT AUTO_INCREMENT PRIMARY KEY,
    nom_fournisseur VARCHAR(120) NOT NULL,
    telephone VARCHAR(20) NULL,
    email VARCHAR(120) NULL,
    adresse VARCHAR(255) NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    INDEX idx_fournisseur_nom (nom_fournisseur),
    INDEX idx_fournisseur_actif (actif)
) ENGINE=InnoDB;

-- 8. VENTE
CREATE TABLE VENTE (
    id_vente INT AUTO_INCREMENT PRIMARY KEY,
    date_vente DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    montant_total DECIMAL(10,2) NOT NULL DEFAULT 0,
    statut VARCHAR(20) NOT NULL DEFAULT 'En cours',
    date_annulation DATETIME NULL,
    motif_annulation TEXT NULL,
    id_client INT NULL,
    id_utilisateur INT NOT NULL,
    CONSTRAINT chk_vente_montant CHECK (montant_total >= 0),
    CONSTRAINT chk_vente_statut
      CHECK (statut IN ('En cours', 'Validée', 'Annulée')),
    CONSTRAINT chk_vente_annulation
      CHECK (
        (statut = 'Annulée' AND date_annulation IS NOT NULL)
        OR (statut <> 'Annulée' AND date_annulation IS NULL)
      ),
    CONSTRAINT fk_vente_client
      FOREIGN KEY (id_client) REFERENCES CLIENT(id_client)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_vente_utilisateur
      FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_vente_date (date_vente),
    INDEX idx_vente_statut (statut),
    INDEX idx_vente_utilisateur (id_utilisateur),
    INDEX idx_vente_client (id_client)
) ENGINE=InnoDB;

-- 9. DETAIL_VENTE
CREATE TABLE DETAIL_VENTE (
    id_detail_vente INT AUTO_INCREMENT PRIMARY KEY,
    quantite INT NOT NULL,
    prix_unitaire DECIMAL(10,2) NOT NULL,
    sous_total DECIMAL(10,2)
      GENERATED ALWAYS AS (quantite * prix_unitaire) STORED,
    id_vente INT NOT NULL,
    id_medicament INT NOT NULL,
    CONSTRAINT chk_detailvente_quantite CHECK (quantite > 0),
    CONSTRAINT chk_detailvente_prix CHECK (prix_unitaire >= 0),
    CONSTRAINT fk_detailvente_vente
      FOREIGN KEY (id_vente) REFERENCES VENTE(id_vente)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_detailvente_medicament
      FOREIGN KEY (id_medicament) REFERENCES MEDICAMENT(id_medicament)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_detailvente_vente (id_vente),
    INDEX idx_detailvente_medicament (id_medicament)
) ENGINE=InnoDB;

-- 10. APPROVISIONNEMENT
CREATE TABLE APPROVISIONNEMENT (
    id_approvisionnement INT AUTO_INCREMENT PRIMARY KEY,
    date_approvisionnement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    montant_total DECIMAL(10,2) NOT NULL DEFAULT 0,
    statut VARCHAR(20) NOT NULL DEFAULT 'En attente',
    id_utilisateur INT NOT NULL,
    id_fournisseur INT NOT NULL,
    CONSTRAINT chk_appro_montant CHECK (montant_total >= 0),
    CONSTRAINT chk_appro_statut CHECK (statut IN ('En attente', 'Reçu', 'Annulée')),
    CONSTRAINT fk_appro_utilisateur
      FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_appro_fournisseur
      FOREIGN KEY (id_fournisseur) REFERENCES FOURNISSEUR(id_fournisseur)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_appro_date (date_approvisionnement),
    INDEX idx_appro_fournisseur (id_fournisseur),
    INDEX idx_appro_utilisateur (id_utilisateur)
) ENGINE=InnoDB;

-- 11. DETAIL_APPROVISIONNEMENT
CREATE TABLE DETAIL_APPROVISIONNEMENT (
    id_detail_approvisionnement INT AUTO_INCREMENT PRIMARY KEY,
    quantite INT NOT NULL,
    cout_unitaire DECIMAL(10,2) NOT NULL,
    sous_total DECIMAL(10,2)
      GENERATED ALWAYS AS (quantite * cout_unitaire) STORED,
    id_approvisionnement INT NOT NULL,
    id_medicament INT NOT NULL,
    CONSTRAINT chk_detailappro_quantite CHECK (quantite > 0),
    CONSTRAINT chk_detailappro_cout CHECK (cout_unitaire >= 0),
    CONSTRAINT fk_detailappro_appro
      FOREIGN KEY (id_approvisionnement)
      REFERENCES APPROVISIONNEMENT(id_approvisionnement)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_detailappro_medicament
      FOREIGN KEY (id_medicament) REFERENCES MEDICAMENT(id_medicament)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_detailappro_appro (id_approvisionnement),
    INDEX idx_detailappro_medicament (id_medicament)
) ENGINE=InnoDB;

-- 12. BESOIN_PHARMACIE
CREATE TABLE BESOIN_PHARMACIE (
    id_demande INT AUTO_INCREMENT PRIMARY KEY,
    nom_medicament VARCHAR(150) NOT NULL,
    statut VARCHAR(30) NOT NULL DEFAULT 'NOUVELLE DEMANDE',
    date_demande DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    nombre_demandes INT NOT NULL DEFAULT 1,
    id_utilisateur INT NOT NULL,
    CONSTRAINT chk_besoin_statut
      CHECK (statut IN ('NOUVELLE DEMANDE', 'RUPTURE DE STOCK', 'DISPONIBLE')),
    CONSTRAINT fk_besoin_utilisateur
      FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_besoin_nom (nom_medicament),
    INDEX idx_besoin_statut (statut)
) ENGINE=InnoDB;

-- Les mouvements metier sont pilotes par l'application, dans des transactions JDBC.
-- OP-08 : ApprovisionnementDAO.recevoir() verrouille l'approvisionnement, augmente
-- le stock de chaque medicament, retire les besoins devenus satisfaits, puis passe
-- le statut a 'Reçu'. Un rollback annule l'ensemble si une etape echoue.
-- OP-09 : VenteDAO.creerEtValider() verifie et verrouille les medicaments, cree
-- les lignes, deduit le stock, calcule le total depuis DETAIL_VENTE.sous_total,
-- puis valide la vente. Un rollback annule l'ensemble en cas d'erreur.
-- Les sous-totaux sont calcules par colonnes generees SQL. Il n'y a pas de trigger
-- de stock/total afin d'eviter un double mouvement avec ces transactions applicatives.
-- OP-12 : la suppression d'un besoin autorisee par le service est definitive
-- (DELETE); aucun statut d'archivage n'est utilise. La reception supprime aussi
-- les demandes actives qui deviennent satisfaites.
-- Verification des ventes et approvisionnements.

DELIMITER $$

CREATE TRIGGER trg_vente_initiale_en_cours
BEFORE INSERT ON VENTE
FOR EACH ROW
BEGIN
    IF NEW.statut <> 'En cours' THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Une vente doit etre creee En cours puis validee apres ajout des details.';
    END IF;
END$$

CREATE TRIGGER trg_appro_initial_en_attente
BEFORE INSERT ON APPROVISIONNEMENT
FOR EACH ROW
BEGIN
    IF NEW.statut <> 'En attente' THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Un approvisionnement doit etre cree En attente puis recu apres ajout des details.';
    END IF;
END$$

CREATE TRIGGER trg_vente_verifier_details
BEFORE UPDATE ON VENTE
FOR EACH ROW
BEGIN
    IF NEW.statut = 'Validée' AND OLD.statut <> 'Validée' THEN
        IF NOT EXISTS (
            SELECT 1 FROM DETAIL_VENTE
            WHERE id_vente = NEW.id_vente
        ) THEN
            SIGNAL SQLSTATE '45000'
              SET MESSAGE_TEXT = 'Impossible de valider une vente sans detail.';
        END IF;
    END IF;
END$$

CREATE TRIGGER trg_appro_verifier_details
BEFORE UPDATE ON APPROVISIONNEMENT
FOR EACH ROW
BEGIN
    IF NEW.statut = 'Reçu' AND OLD.statut <> 'Reçu' THEN
        IF NOT EXISTS (
            SELECT 1 FROM DETAIL_APPROVISIONNEMENT
            WHERE id_approvisionnement = NEW.id_approvisionnement
        ) THEN
            SIGNAL SQLSTATE '45000'
              SET MESSAGE_TEXT = 'Impossible de recevoir un approvisionnement sans detail.';
        END IF;
    END IF;
END$$

-- Vente validee.
CREATE TRIGGER trg_detailvente_proteger_vente_validee
BEFORE DELETE ON DETAIL_VENTE
FOR EACH ROW
BEGIN
    IF EXISTS (
        SELECT 1 FROM VENTE
        WHERE id_vente = OLD.id_vente AND statut = 'Validée'
    ) AND (
        SELECT COUNT(*) FROM DETAIL_VENTE
        WHERE id_vente = OLD.id_vente
    ) <= 1 THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Une vente validee doit conserver au moins un detail.';
    END IF;
END$$

-- Approvisionnement recu.
CREATE TRIGGER trg_detailappro_proteger_appro_recu
BEFORE DELETE ON DETAIL_APPROVISIONNEMENT
FOR EACH ROW
BEGIN
    IF EXISTS (
        SELECT 1 FROM APPROVISIONNEMENT
        WHERE id_approvisionnement = OLD.id_approvisionnement
          AND statut = 'Reçu'
    ) AND (
        SELECT COUNT(*) FROM DETAIL_APPROVISIONNEMENT
        WHERE id_approvisionnement = OLD.id_approvisionnement
    ) <= 1 THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Un approvisionnement recu doit conserver au moins un detail.';
    END IF;
END$$

DELIMITER ;

-- Initialisation des trois roles
INSERT IGNORE INTO ROLE (nom_role, description) VALUES
('ADMIN', 'Pharmacien titulaire : acces complet et administration'),
('ASSISTANT_PHARMACIEN', 'Preparateur : gestion des medicaments, ventes et approvisionnements'),
('CAISSIER', 'Accueil : consultation du catalogue, gestion des clients et ventes');

-- FIN DU SCRIPT
