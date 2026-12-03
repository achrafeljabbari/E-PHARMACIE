package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.MedicamentStockFaible;
import ma.alphapharmacie.model.TableauBord;
import ma.alphapharmacie.model.PerformanceEmploye;
import ma.alphapharmacie.model.Role;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Lecture coherente des indicateurs du tableau de bord. */
public final class TableauBordDAO {
    public TableauBord charger(int idUtilisateur, Role roleUtilisateur) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setReadOnly(true);
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            try {
                verifierUtilisateurActif(connection, idUtilisateur);
                String sql = """
                        SELECT
                          (SELECT COUNT(*) FROM MEDICAMENT WHERE actif=TRUE) AS nb_medicaments,
                          (SELECT COUNT(*) FROM CLIENT) AS nb_clients,
                          (SELECT COUNT(*) FROM CLIENT WHERE id_utilisateur=?) AS nb_clients_utilisateur,
                          (SELECT COUNT(*) FROM FOURNISSEUR WHERE actif=TRUE) AS nb_fournisseurs,
                          (SELECT COUNT(*) FROM VENTE WHERE statut='Validée') AS nb_ventes,
                          (SELECT COUNT(*) FROM VENTE WHERE statut='Validée' AND id_utilisateur=?) AS nb_ventes_utilisateur,
                          (SELECT COALESCE(SUM(montant_total), 0) FROM VENTE WHERE statut='Validée') AS chiffre_affaires,
                          (SELECT COALESCE(SUM(montant_total),0) FROM VENTE WHERE statut='Validée' AND id_utilisateur=?) AS ca_utilisateur,
                          (SELECT COUNT(*) FROM MEDICAMENT
                           WHERE actif=TRUE AND quantite_disponible <= seuil_minimum) AS nb_stocks_faibles
                        """;
                long medicaments;
                long clients;
                long clientsCrees;
                long fournisseurs;
                long ventes;
                long ventesUtilisateur;
                BigDecimal chiffreAffaires;
                BigDecimal caUtilisateur;
                long stocksFaibles;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, idUtilisateur);
                    statement.setInt(2, idUtilisateur);
                    statement.setInt(3, idUtilisateur);
                    try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    medicaments = result.getLong("nb_medicaments");
                    clientsCrees = result.getLong("nb_clients_utilisateur");
                    clients = roleUtilisateur == Role.ADMIN ? result.getLong("nb_clients") : clientsCrees;
                    fournisseurs = result.getLong("nb_fournisseurs");
                    ventesUtilisateur = result.getLong("nb_ventes_utilisateur");
                    ventes = roleUtilisateur == Role.ADMIN ? result.getLong("nb_ventes") : ventesUtilisateur;
                    caUtilisateur = result.getBigDecimal("ca_utilisateur");
                    chiffreAffaires = roleUtilisateur == Role.ADMIN
                            ? result.getBigDecimal("chiffre_affaires") : caUtilisateur;
                    stocksFaibles = result.getLong("nb_stocks_faibles");
                    }
                }

                List<PerformanceEmploye> performances = new ArrayList<>();
                if (roleUtilisateur == Role.ADMIN) {
                    String performanceSql = """
                            SELECT u.id_utilisateur, CONCAT(u.prenom,' ',u.nom) AS employe, r.nom_role,
                                   COALESCE(v.nombre_ventes,0) AS nombre_ventes,
                                   COALESCE(v.chiffre_affaires,0) AS chiffre_affaires,
                                   COALESCE(c.nombre_clients,0) AS clients
                            FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role
                            LEFT JOIN (SELECT id_utilisateur,COUNT(*) AS nombre_ventes,SUM(montant_total) AS chiffre_affaires
                                       FROM VENTE WHERE statut='Validée' GROUP BY id_utilisateur) v
                              ON v.id_utilisateur=u.id_utilisateur
                            LEFT JOIN (SELECT id_utilisateur,COUNT(*) AS nombre_clients FROM CLIENT
                                       GROUP BY id_utilisateur) c ON c.id_utilisateur=u.id_utilisateur
                            ORDER BY COALESCE(v.nombre_ventes,0) DESC,
                                     COALESCE(v.chiffre_affaires,0) DESC, u.nom, u.prenom
                            """;
                    try (PreparedStatement statement = connection.prepareStatement(performanceSql);
                         ResultSet result = statement.executeQuery()) {
                        while (result.next()) performances.add(new PerformanceEmploye(
                                result.getInt("id_utilisateur"), result.getString("employe"),
                                result.getString("nom_role"), result.getLong("nombre_ventes"),
                                result.getBigDecimal("chiffre_affaires"), result.getLong("clients")));
                    }
                } else {
                    performances.add(new PerformanceEmploye(idUtilisateur, "Moi", roleUtilisateur.name(),
                            ventesUtilisateur, caUtilisateur, clientsCrees));
                }

                List<MedicamentStockFaible> listeFaible = new ArrayList<>();
                String faiblesSql = """
                        SELECT id_medicament, nom_medicament, type_produit,
                               quantite_disponible, seuil_minimum
                        FROM MEDICAMENT
                        WHERE actif=TRUE AND quantite_disponible <= seuil_minimum
                        ORDER BY (seuil_minimum - quantite_disponible) DESC, nom_medicament
                        """;
                try (PreparedStatement statement = connection.prepareStatement(faiblesSql);
                     ResultSet result = statement.executeQuery()) {
                    while (result.next()) listeFaible.add(new MedicamentStockFaible(
                            result.getInt("id_medicament"), result.getString("nom_medicament"),
                            result.getString("type_produit"), result.getInt("quantite_disponible"),
                            result.getInt("seuil_minimum")));
                }
                connection.commit();
                return new TableauBord(medicaments, clients, fournisseurs, ventes,
                        chiffreAffaires == null ? BigDecimal.ZERO : chiffreAffaires,
                        stocksFaibles, listeFaible, clientsCrees, performances);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void verifierUtilisateurActif(Connection connection, int idUtilisateur) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT actif FROM UTILISATEUR WHERE id_utilisateur=?")) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) {
                    throw new SecurityException("Un compte actif est necessaire pour consulter le tableau de bord.");
                }
            }
        }
    }
}
