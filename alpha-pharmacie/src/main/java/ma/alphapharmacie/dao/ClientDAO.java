package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public final class ClientDAO {
    public List<Client> lister(int idUtilisateur, String filtre) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierUtilisateurActif(connection, idUtilisateur, false);
            String recherche = filtre == null ? "" : filtre.trim();
            String sql = """
                    SELECT c.id_client, c.nom, c.prenom, c.telephone, c.email, c.adresse, c.date_creation,
                           c.id_utilisateur, u.login AS login_createur,
                           (SELECT COALESCE(SUM(v.montant_total),0) FROM VENTE v
                            WHERE v.id_client=c.id_client AND v.statut='Validée') AS total_depense
                    FROM CLIENT c LEFT JOIN UTILISATEUR u ON u.id_utilisateur=c.id_utilisateur
                    """;
            if (!recherche.isEmpty()) {
                sql += "WHERE CAST(c.id_client AS CHAR) LIKE ? OR c.nom LIKE ? OR COALESCE(c.prenom,'') LIKE ? "
                        + "OR COALESCE(c.telephone,'') LIKE ? OR COALESCE(c.email,'') LIKE ? "
                        + "OR COALESCE(c.adresse,'') LIKE ? ";
            }
            sql += "ORDER BY c.nom, c.prenom, c.id_client";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (!recherche.isEmpty()) {
                    String motif = "%" + recherche + "%";
                    for (int i = 1; i <= 6; i++) statement.setString(i, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Client> clients = new ArrayList<>();
                    while (result.next()) {
                        Timestamp date = result.getTimestamp("date_creation");
                        int idCreateur = result.getInt("id_utilisateur");
                        Integer nullableCreateur = result.wasNull() ? null : idCreateur;
                        clients.add(new Client(result.getInt("id_client"), result.getString("nom"),
                                result.getString("prenom"), result.getString("telephone"),
                                result.getString("email"), result.getString("adresse"),
                                date == null ? null : date.toLocalDateTime(), nullableCreateur,
                                result.getString("login_createur"), result.getBigDecimal("total_depense")));
                    }
                    return clients;
                }
            }
        }
    }

    public void creer(int idUtilisateur, String nom, String prenom, String telephone,
                      String email, String adresse) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierUtilisateurActif(connection, idUtilisateur, true);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO CLIENT (nom, prenom, telephone, email, adresse, id_utilisateur) VALUES (?, ?, ?, ?, ?, ?)")) {
                    statement.setString(1, nom); statement.setString(2, prenom);
                    statement.setString(3, telephone); statement.setString(4, email); statement.setString(5, adresse);
                    statement.setInt(6, idUtilisateur);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void modifier(int idUtilisateur, int idClient, String nom, String prenom,
                         String telephone, String email, String adresse) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierUtilisateurActif(connection, idUtilisateur, true);
                verifierDroitModification(connection, idUtilisateur, idClient);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE CLIENT SET nom=?, prenom=?, telephone=?, email=?, adresse=? WHERE id_client=?")) {
                    statement.setString(1, nom); statement.setString(2, prenom);
                    statement.setString(3, telephone); statement.setString(4, email);
                    statement.setString(5, adresse); statement.setInt(6, idClient);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Client introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void supprimer(int idUtilisateur, int idClient) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierUtilisateurActif(connection, idUtilisateur, true);
                verifierDroitModification(connection, idUtilisateur, idClient);
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM CLIENT WHERE id_client=?")) {
                    statement.setInt(1, idClient);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Client introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    private void verifierDroitModification(Connection connection, int idUtilisateur, int idClient)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT c.id_utilisateur, r.nom_role
                FROM CLIENT c CROSS JOIN UTILISATEUR u
                JOIN ROLE r ON r.id_role=u.id_role
                WHERE c.id_client=? AND u.id_utilisateur=? AND u.actif=TRUE
                """)) {
            statement.setInt(1, idClient); statement.setInt(2, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Client introuvable.");
                int ownerId = result.getInt("id_utilisateur");
                boolean ownerExists = !result.wasNull();
                boolean admin = "ADMIN".equalsIgnoreCase(result.getString("nom_role"));
                if (!admin && (!ownerExists || ownerId != idUtilisateur)) {
                    throw new SecurityException("Tu peux modifier uniquement les clients que tu as enregistrés.");
                }
            }
        }
    }

    private void verifierUtilisateurActif(Connection connection, int idUtilisateur, boolean verrouiller)
            throws SQLException {
        String sql = "SELECT actif FROM UTILISATEUR WHERE id_utilisateur=?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) {
                    throw new SecurityException("Un compte actif est necessaire pour gerer les clients.");
                }
            }
        }
    }
}
