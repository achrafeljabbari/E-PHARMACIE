package ma.alphapharmacie.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Évolutions non destructives requises par les versions récentes de l'application. */
public final class SchemaMigrator {
    private SchemaMigrator() { }

    public static void appliquer() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='CLIENT' AND COLUMN_NAME='id_utilisateur'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE CLIENT ADD COLUMN id_utilisateur INT NULL AFTER date_creation");
                }
            }
            if (!existe(connection, "SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='CLIENT' AND INDEX_NAME='idx_client_utilisateur'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("CREATE INDEX idx_client_utilisateur ON CLIENT(id_utilisateur)");
                }
            }
            if (!existe(connection, "SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME='CLIENT' AND CONSTRAINT_NAME='fk_client_utilisateur'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE CLIENT ADD CONSTRAINT fk_client_utilisateur "
                            + "FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur) "
                            + "ON UPDATE CASCADE ON DELETE RESTRICT");
                }
            }
            if (!existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='BESOIN_PHARMACIE' AND COLUMN_NAME='date_demande'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE BESOIN_PHARMACIE ADD COLUMN date_demande DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP");
                }
            }
            if (!existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='BESOIN_PHARMACIE' AND COLUMN_NAME='nombre_demandes'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE BESOIN_PHARMACIE ADD COLUMN nombre_demandes INT NOT NULL DEFAULT 1");
                }
            }
        }
    }

    private static boolean existe(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }
}
