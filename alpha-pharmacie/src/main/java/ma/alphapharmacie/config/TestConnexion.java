package ma.alphapharmacie.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

/** Test manuel de l'ouverture, de la validité et de la fermeture de la connexion JDBC. */
public final class TestConnexion {
    private TestConnexion() {
    }

    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!connection.isValid(5)) {
                throw new SQLException("La connexion JDBC a été créée mais n'est pas valide.");
            }

            DatabaseMetaData metadata = connection.getMetaData();
            System.out.println("Connexion JDBC ouverte avec succès.");
            System.out.println("Base de données : " + connection.getCatalog());
            System.out.println("Serveur : " + metadata.getDatabaseProductName()
                    + " " + metadata.getDatabaseProductVersion());
        } catch (SQLException | IllegalStateException exception) {
            System.err.println("Échec de la connexion à MySQL : " + exception.getMessage());
            System.err.println("Vérifiez que MySQL fonctionne et que db.properties contient les bons accès.");
            System.exit(1);
        }

        System.out.println("Connexion fermée correctement.");
    }
}
