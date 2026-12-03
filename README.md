# ALPHA PHARMACIE

Application de bureau destinée à la gestion quotidienne d’une pharmacie. Le projet couvre le catalogue, les catégories, les clients, les fournisseurs, les ventes, les approvisionnements, les demandes de médicaments indisponibles et les tableaux de bord par profil.

> Projet académique réalisé en Java avec JavaFX, Maven et MySQL. L’application est actuellement conçue pour une utilisation locale sur ordinateur.

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Profils et droits](#profils-et-droits)
- [Technologies](#technologies)
- [Structure du dépôt](#structure-du-dépôt)
- [Prérequis](#prérequis)
- [Installation sur Windows](#installation-sur-windows)
- [Configuration de la base de données](#configuration-de-la-base-de-données)
- [Démarrage](#démarrage)
- [Première connexion](#première-connexion)
- [Dépannage](#dépannage)
- [Conception et documentation](#conception-et-documentation)

## Fonctionnalités

- Authentification des utilisateurs et gestion des rôles.
- Création et administration des comptes utilisateurs.
- Gestion du catalogue de médicaments et de produits de parapharmacie, des catégories et du stock.
- Consultation des clients et création de nouvelles fiches.
- Gestion des fournisseurs et sélection d’un fournisseur pour les approvisionnements.
- Création et réception des approvisionnements, avec mise à jour du stock lors de la réception.
- Enregistrement des ventes et de leurs lignes, consultation de l’historique et génération de factures PDF.
- Suivi des demandes de médicaments absents ou en rupture.
- Tableaux de bord, indicateurs et rapports filtrés selon le profil connecté.

Les opérations qui modifient une vente, une réception ou le stock appliquent les contrôles métier et les mises à jour de données prévus par l’application. Les identifiants et mots de passe ne sont pas conservés dans le dépôt.

## Profils et droits

| Profil | Accès principal |
| --- | --- |
| **ADMIN** | Administration des comptes, consultation globale des ventes et des tableaux de bord, rapports par période et gestion administrative. Les clients sont partagés entre les utilisateurs. La gestion des demandes de médicaments est en lecture seule pour ce profil. |
| **ASSISTANT_PHARMACIEN** | Gestion du catalogue et des demandes de médicaments, consultation/sélection des fournisseurs, création et réception des approvisionnements, création et consultation des clients partagés, ventes et historique propres au profil, tableau de bord personnel. |
| **CAISSIER** | Consultation du catalogue et du stock, création et consultation des fiches clients partagées, enregistrement des ventes et consultation de son propre historique, tableau de bord personnel. Le module des demandes de médicaments n’est pas accessible. |

Les règles de droits sont appliquées dans les services/DAO de l’application en plus de l’affichage de l’interface. Les ventes non administratives restent limitées à leur utilisateur ; l’ADMIN peut consulter l’ensemble des ventes.

## Technologies

- **Java 25** — version requise par la configuration de compilation Maven.
- **JavaFX 25.0.1** — interface graphique.
- **Maven** — compilation et résolution des dépendances.
- **MySQL 8.0.16 ou plus récent** — base relationnelle (version conseillée pour la prise en charge effective des contraintes `CHECK`).
- **MySQL Connector/J 9.5.0** — connexion JDBC, téléchargé par Maven.

## Structure du dépôt

```text
E-PHARMACIE/
├── alpha-pharmacie/          # Application JavaFX et configuration Maven
│   ├── src/main/java/        # Modèles, vues, contrôleurs, services, DAO et configuration
│   ├── src/main/resources/   # CSS, logo et exemple de configuration MySQL
│   └── pom.xml
├── base de données/
│   └── alpha_pharmacie.sql   # Création du schéma MySQL
├── Conception/
│   ├── MERISE/               # MCD, MCT et cinq planches MOT
│   └── ...                   # Dictionnaire, cahier des charges et rapport
├── Capture d'ecran/          # Captures de l’application
├── assets/                   # Logos et ressources graphiques
└── README.md
```

## Prérequis

1. Installer un **JDK 25** et vérifier que `java` et `javac` sont disponibles dans le terminal.
2. Installer **Apache Maven 3.9+** et vérifier que `mvn` est reconnu.
3. Installer et démarrer **MySQL Server 8.0.16+**.
4. Télécharger le dépôt depuis GitHub ou copier le dossier du projet sur l’ordinateur.

Vérifier les outils dans PowerShell ou dans `cmd.exe` :

```text
java -version
javac -version
mvn -version
```

## Installation sur Windows

### 1. Récupérer le projet

Avec Git :

```powershell
git clone https://github.com/achrafeljabbari/E-PHARMACIE.git
cd E-PHARMACIE
```

Ou télécharger l’archive ZIP du dépôt et l’extraire dans un dossier local.

### 2. Créer la base et ses tables

Démarrer MySQL, puis importer **une seule fois** le script fourni à la racine du projet :

```text
base de données\alpha_pharmacie.sql
```

Méthode graphique : ouvrir ce fichier dans **MySQL Workbench**, se connecter au serveur local et exécuter le script. Le script crée la base `alpha_pharmacie`, les tables, les contraintes, les index et les rôles nécessaires.

Méthode avec le client MySQL depuis PowerShell, à la racine du projet :

```powershell
Get-Content -Raw '.\base de données\alpha_pharmacie.sql' | mysql -u root -p
```

Saisir le mot de passe MySQL lorsque le client le demande. Ne pas réimporter ce script dans une base déjà initialisée : il contient des instructions de création initiale des tables. Au démarrage, l’application applique elle-même certaines évolutions non destructives du schéma.

### 3. Configurer la connexion JDBC

Créer le fichier local à partir de l’exemple :

```powershell
Copy-Item '.\alpha-pharmacie\src\main\resources\db.properties.example' '.\alpha-pharmacie\src\main\resources\db.properties'
```

Modifier `alpha-pharmacie/src/main/resources/db.properties` selon le serveur MySQL local :

```properties
db.url=jdbc:mysql://localhost:3306/alpha_pharmacie?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Africa/Casablanca&characterEncoding=UTF-8
db.username=root
db.password=VOTRE_MOT_DE_PASSE_MYSQL
```

Remplacer le nom d’utilisateur et le mot de passe par les valeurs configurées sur la machine. Le compte MySQL doit pouvoir lire et écrire dans `alpha_pharmacie`; lors d’une mise à niveau du schéma, il doit aussi avoir les droits nécessaires pour modifier les tables. Le fichier `db.properties` local est ignoré par Git : ne pas y inscrire de secrets destinés à être publiés.

Il est aussi possible de fournir la configuration par variables d’environnement, qui remplacent les valeurs du fichier :

```powershell
$env:ALPHA_PHARMACIE_DB_URL = 'jdbc:mysql://localhost:3306/alpha_pharmacie?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Africa/Casablanca&characterEncoding=UTF-8'
$env:ALPHA_PHARMACIE_DB_USER = 'root'
$env:ALPHA_PHARMACIE_DB_PASSWORD = 'VOTRE_MOT_DE_PASSE_MYSQL'
```

Ces variables ne restent définies que dans la session PowerShell en cours.

## Démarrage

Dans PowerShell, depuis le dossier du projet cloné :

```powershell
cd .\alpha-pharmacie
mvn javafx:run
```

La première exécution peut être plus longue : Maven télécharge les dépendances Java et JavaFX. Il faut disposer d’une connexion Internet lors de cette première compilation. La fenêtre de connexion apparaît lorsque l’application démarre.

## Première connexion

- Si la table des utilisateurs ne contient aucun compte, l’application propose un formulaire pour créer le premier compte **ADMIN**.
- Choisir un login et un mot de passe d’au moins huit caractères, puis confirmer ce mot de passe.
- Une fois le compte créé, se connecter avec ces identifiants. L’ADMIN pourra ensuite créer les comptes ASSISTANT_PHARMACIEN et CAISSIER depuis le module d’administration.
- Si des comptes existent déjà, le formulaire de première installation ne s’affiche pas : utiliser un compte actif déjà présent dans la base.

Les mots de passe sont stockés sous forme d’empreinte, et non en clair.

## Dépannage

| Problème constaté | Vérifications et solution |
| --- | --- |
| « Impossible de vérifier les comptes » / connexion MySQL impossible | Vérifier que MySQL Server est démarré, que l’URL pointe vers `localhost:3306/alpha_pharmacie`, puis contrôler l’utilisateur et le mot de passe dans `db.properties`. |
| « Unknown database `alpha_pharmacie` » | Importer `base de données/alpha_pharmacie.sql` dans le serveur MySQL utilisé par l’application. |
| « Access denied » | Vérifier les identifiants MySQL et les droits du compte sur `alpha_pharmacie`. |
| `mvn` n’est pas reconnu | Installer Maven, ajouter son dossier `bin` au `PATH`, puis ouvrir un nouveau terminal. |
| Version Java incompatible ou erreur `release 25` | Installer/configurer le JDK 25 et vérifier que `JAVA_HOME` et `PATH` pointent vers cette version. |
| Les changements de base ne se voient pas | Vérifier que l’application se connecte bien au serveur configuré. Au démarrage, certaines migrations sont automatiques ; la création initiale du schéma reste effectuée par le script SQL. |
| Maven ne télécharge pas JavaFX ou Connector/J | Vérifier l’accès Internet, puis relancer `mvn javafx:run` depuis `alpha-pharmacie`. |

## Conception et documentation

Les documents de conception du projet se trouvent dans `Conception/` :

- **MCD** : représentation des données et des relations entre les entités.
- **MCT** : événements, opérations et résultats des traitements.
- **MOT** : répartition temporelle et organisationnelle des traitements par acteur, avec une planche par grand processus.
- **Dictionnaire de données** et **cahier des charges**.
- **Rapport de projet** en formats Word et PDF.

Le schéma MySQL complet est disponible dans `base de données/alpha_pharmacie.sql`. Le code source est dans `alpha-pharmacie/src/main/java/ma/alphapharmacie`, organisé en modèles, vues, contrôleurs, services, DAO et configuration.

## Dépôt GitHub

[achrafeljabbari/E-PHARMACIE](https://github.com/achrafeljabbari/E-PHARMACIE)
