package ma.alphapharmacie.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Fournit les connexions JDBC à la base ALPHA PHARMACIE. */
public final class DatabaseConnection {
    private static final String CONFIG_FILE = "/db.properties";
    private static final String CLEANUP_THREAD_PROPERTY = "com.mysql.cj.disableAbandonedConnectionCleanup";
    private static final Properties CONFIG = loadConfiguration();

    static {
        // Toutes les connexions de l'application sont fermees explicitement avec try-with-resources.
        // Connector/J permet alors de desactiver son thread de nettoyage global.
        System.setProperty(CLEANUP_THREAD_PROPERTY, "true");
    }

    private DatabaseConnection() {
    }

    /** Ouvre une nouvelle connexion. L'appelant doit la fermer avec try-with-resources. */
    public static Connection getConnection() throws SQLException {
        String url = requiredProperty("db.url");
        String username = requiredProperty("db.username");
        String password = CONFIG.getProperty("db.password", "");
        return DriverManager.getConnection(url, username, password);
    }

    private static Properties loadConfiguration() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConnection.class.getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                try (InputStream example = DatabaseConnection.class.getResourceAsStream("/db.properties.example")) {
                    if (example == null) throw new IllegalStateException(
                            "Configuration absente : crée db.properties à partir de db.properties.example.");
                    properties.load(example);
                }
            } else {
                properties.load(input);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire le fichier db.properties.", exception);
        }

        overrideFromEnvironment(properties, "db.url", "ALPHA_PHARMACIE_DB_URL");
        overrideFromEnvironment(properties, "db.username", "ALPHA_PHARMACIE_DB_USER");
        overrideFromEnvironment(properties, "db.password", "ALPHA_PHARMACIE_DB_PASSWORD");
        return properties;
    }

    private static void overrideFromEnvironment(Properties properties, String property, String variable) {
        String value = System.getenv(variable);
        if (value != null && !value.isBlank()) {
            properties.setProperty(property, value);
        }
    }

    private static String requiredProperty(String key) {
        String value = CONFIG.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("La propriété " + key + " doit être renseignée.");
        }
        return value.trim();
    }
}
