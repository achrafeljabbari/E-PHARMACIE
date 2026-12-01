# Alpha Pharmacie

Application de gestion de pharmacie en Java, JavaFX, Maven et MySQL.

## Configuration de la base

Copier src/main/resources/db.properties.example vers src/main/resources/db.properties, puis renseigner l’URL, l’utilisateur et le mot de passe MySQL. Le fichier local db.properties est ignoré par Git pour ne pas publier d’identifiants. Les valeurs peuvent aussi être fournies avec ALPHA_PHARMACIE_DB_URL, ALPHA_PHARMACIE_DB_USER et ALPHA_PHARMACIE_DB_PASSWORD.

Si le fichier local est absent, l’application essaie la configuration d’exemple. Son mot de passe est vide; configure MySQL ou les variables d’environnement avant de te connecter.

## Lancer l’application

À la racine du projet, exécuter mvn javafx:run.

Le schéma de la base est mis à niveau au démarrage. Configure d’abord MySQL avec une base alpha_pharmacie et les droits nécessaires.
