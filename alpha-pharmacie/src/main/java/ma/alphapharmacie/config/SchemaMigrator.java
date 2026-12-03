package ma.alphapharmacie.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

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
            if (existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() "
                    + "AND TABLE_NAME='CLIENT' AND COLUMN_NAME='id_utilisateur' AND IS_NULLABLE='YES'")) {
                long clientsSansCreateur = compter(connection,
                        "SELECT COUNT(*) FROM CLIENT WHERE id_utilisateur IS NULL");
                if (clientsSansCreateur == 0) {
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("ALTER TABLE CLIENT MODIFY COLUMN id_utilisateur INT NOT NULL");
                    }
                } else {
                    // Ne pas attribuer artificiellement les anciennes fiches à un utilisateur.
                    // Les nouvelles fiches restent liées au créateur par ClientDAO.creer().
                    System.err.println("Migration CLIENT : " + clientsSansCreateur
                            + " ancienne(s) fiche(s) sans créateur conservée(s). "
                            + "Elles restent consultables et leur gestion est réservée à l'ADMIN.");
                }
            }
            String clauseStatutAppro = clauseContrainte(connection, "chk_appro_statut");
            if (clauseStatutAppro == null || !clauseStatutAppro.toLowerCase(Locale.ROOT).contains("annulée")) {
                try (Statement statement = connection.createStatement()) {
                    if (clauseStatutAppro != null) statement.execute("ALTER TABLE APPROVISIONNEMENT DROP CHECK chk_appro_statut");
                    statement.execute("ALTER TABLE APPROVISIONNEMENT ADD CONSTRAINT chk_appro_statut "
                            + "CHECK (statut IN ('En attente', 'Reçu', 'Annulée'))");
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
            if (!existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='MEDICAMENT' AND COLUMN_NAME='reference_medicament'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE MEDICAMENT ADD COLUMN reference_medicament VARCHAR(40) NULL AFTER nom_medicament");
                }
            }
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE MEDICAMENT SET reference_medicament="
                        + "CONCAT('MED-',LPAD(id_medicament,6,'0')) "
                        + "WHERE reference_medicament IS NULL OR TRIM(reference_medicament)=''");
            }
            if (existe(connection, "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() "
                    + "AND TABLE_NAME='MEDICAMENT' AND COLUMN_NAME='reference_medicament' AND IS_NULLABLE='YES'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE MEDICAMENT MODIFY COLUMN reference_medicament VARCHAR(40) NOT NULL");
                }
            }
            if (!existe(connection, "SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='MEDICAMENT' AND INDEX_NAME='uq_medicament_reference'")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("CREATE UNIQUE INDEX uq_medicament_reference ON MEDICAMENT(reference_medicament)");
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

    private static long compter(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) throw new SQLException("Le comptage de migration n'a renvoye aucun resultat.");
            return result.getLong(1);
        }
    }

    private static String clauseContrainte(Connection connection, String nom) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT CHECK_CLAUSE FROM information_schema.CHECK_CONSTRAINTS "
                        + "WHERE CONSTRAINT_SCHEMA=DATABASE() AND CONSTRAINT_NAME=?")) {
            statement.setString(1, nom);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }
}
