package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.model.VenteCreee;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Transactions de vente; le stock est déduit dans la transaction de validation. */
public final class VenteDAO {
    public List<Vente> lister(int idUtilisateur, String filtre) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Role role = verifierUtilisateurActif(connection, idUtilisateur, false);
            String texte = filtre == null ? "" : filtre.trim();
            String sql = """
                    SELECT v.id_vente, v.date_vente, v.montant_total, v.statut, v.id_client,
                           c.nom AS nom_client, c.prenom AS prenom_client, u.login,
                           (SELECT GROUP_CONCAT(DISTINCT f.nom_fournisseur ORDER BY f.nom_fournisseur SEPARATOR ', ')
                            FROM DETAIL_VENTE dv
                            JOIN DETAIL_APPROVISIONNEMENT da ON da.id_medicament=dv.id_medicament
                            JOIN APPROVISIONNEMENT a ON a.id_approvisionnement=da.id_approvisionnement
                            JOIN FOURNISSEUR f ON f.id_fournisseur=a.id_fournisseur
                            WHERE dv.id_vente=v.id_vente AND a.statut='Reçu') AS fournisseurs,
                           COUNT(d.id_detail_vente) AS lignes
                    FROM VENTE v
                    LEFT JOIN CLIENT c ON c.id_client=v.id_client
                    JOIN UTILISATEUR u ON u.id_utilisateur=v.id_utilisateur
                    LEFT JOIN DETAIL_VENTE d ON d.id_vente=v.id_vente
                    """;
            boolean propreVendeur = role != Role.ADMIN;
            if (propreVendeur) sql += "WHERE v.id_utilisateur=? ";
            if (!texte.isEmpty()) {
                sql += propreVendeur ? "AND " : "WHERE ";
                sql += "(CAST(v.id_vente AS CHAR) LIKE ? OR COALESCE(c.nom,'') LIKE ? "
                        + "OR COALESCE(c.prenom,'') LIKE ? OR u.login LIKE ? OR v.statut LIKE ? "
                        + "OR CAST(v.date_vente AS CHAR) LIKE ?) ";
            }
            sql += "GROUP BY v.id_vente, v.date_vente, v.montant_total, v.statut, v.id_client, "
                    + "c.nom, c.prenom, u.login ORDER BY v.date_vente DESC, v.id_vente DESC";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                if (propreVendeur) statement.setInt(index++, idUtilisateur);
                if (!texte.isEmpty()) {
                    String motif = "%" + texte + "%";
                    for (int i = 0; i < 6; i++) statement.setString(index++, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Vente> ventes = new ArrayList<>();
                    while (result.next()) {
                        Timestamp date = result.getTimestamp("date_vente");
                        int clientId = result.getInt("id_client");
                        Integer nullableClient = result.wasNull() ? null : clientId;
                        String nomClient = result.getString("nom_client");
                        String prenom = result.getString("prenom_client");
                        if (nomClient != null && prenom != null && !prenom.isBlank()) nomClient += " " + prenom;
                        ventes.add(new Vente(result.getInt("id_vente"),
                                date == null ? null : date.toLocalDateTime(), result.getBigDecimal("montant_total"),
                                result.getString("statut"), nullableClient, nomClient, result.getString("login"),
                                result.getInt("lignes"), result.getString("fournisseurs")));
                    }
                    return ventes;
                }
            }
        }
    }

    public List<LigneVente> details(int idUtilisateur, int idVente) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Role role = verifierUtilisateurActif(connection, idUtilisateur, false);
            String sql = """
                    SELECT d.id_medicament, m.nom_medicament, d.quantite, d.prix_unitaire,
                           (SELECT GROUP_CONCAT(DISTINCT f.nom_fournisseur ORDER BY f.nom_fournisseur SEPARATOR ', ')
                            FROM DETAIL_APPROVISIONNEMENT da
                            JOIN APPROVISIONNEMENT a ON a.id_approvisionnement=da.id_approvisionnement
                            JOIN FOURNISSEUR f ON f.id_fournisseur=a.id_fournisseur
                            WHERE da.id_medicament=d.id_medicament AND a.statut='Reçu') AS fournisseurs
                    FROM DETAIL_VENTE d JOIN MEDICAMENT m ON m.id_medicament=d.id_medicament
                    JOIN VENTE v ON v.id_vente=d.id_vente
                    WHERE d.id_vente=?
                    """ + (role != Role.ADMIN ? "AND v.id_utilisateur=? " : "") + "ORDER BY m.nom_medicament";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idVente);
                if (role != Role.ADMIN) statement.setInt(2, idUtilisateur);
                try (ResultSet result = statement.executeQuery()) {
                    List<LigneVente> lignes = new ArrayList<>();
                    while (result.next()) lignes.add(new LigneVente(result.getInt("id_medicament"),
                            result.getString("nom_medicament"), result.getInt("quantite"),
                            result.getBigDecimal("prix_unitaire"), result.getString("fournisseurs")));
                    return lignes;
                }
            }
        }
    }

    public void changerStatuts(int idUtilisateur, Map<Integer, String> changements) throws SQLException {
        if (changements == null || changements.isEmpty()) return;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Role role = verifierUtilisateurActif(connection, idUtilisateur, true);
                for (Map.Entry<Integer, String> changement : changements.entrySet()) {
                    int idVente = changement.getKey();
                    String nouvelEtat = changement.getValue();
                    if (!List.of("Validée", "En cours", "Annulée").contains(nouvelEtat)) {
                        throw new IllegalArgumentException("Statut de vente invalide.");
                    }
                    String ancienEtat;
                    int proprietaire;
                    try (PreparedStatement statement = connection.prepareStatement(
                            "SELECT id_utilisateur,statut FROM VENTE WHERE id_vente=? FOR UPDATE")) {
                        statement.setInt(1, idVente);
                        try (ResultSet result = statement.executeQuery()) {
                            if (!result.next()) throw new IllegalArgumentException("Une vente sélectionnée n'existe plus.");
                            proprietaire = result.getInt("id_utilisateur"); ancienEtat = result.getString("statut");
                        }
                    }
                    if (role != Role.ADMIN && proprietaire != idUtilisateur) {
                        throw new SecurityException("Tu peux modifier uniquement tes propres ventes.");
                    }
                    if (ancienEtat.equals(nouvelEtat)) continue;
                    if (ancienEtat.equals("Validée") != nouvelEtat.equals("Validée")) {
                        Map<Integer, Long> quantites = new LinkedHashMap<>();
                        try (PreparedStatement statement = connection.prepareStatement(
                                "SELECT id_medicament,quantite FROM DETAIL_VENTE WHERE id_vente=? ORDER BY id_medicament FOR UPDATE")) {
                            statement.setInt(1, idVente);
                            try (ResultSet result = statement.executeQuery()) {
                                while (result.next()) quantites.merge(result.getInt("id_medicament"),
                                        (long) result.getInt("quantite"), Long::sum);
                            }
                        }
                        for (Map.Entry<Integer, Long> ligne : quantites.entrySet()) {
                            long quantite = ligne.getValue();
                            String sql = nouvelEtat.equals("Validée")
                                    ? "UPDATE MEDICAMENT SET quantite_disponible=quantite_disponible-? WHERE id_medicament=? AND actif=TRUE AND quantite_disponible>=?"
                                    : "UPDATE MEDICAMENT SET quantite_disponible=quantite_disponible+? WHERE id_medicament=? AND quantite_disponible<=?";
                            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                                statement.setLong(1, quantite); statement.setInt(2, ligne.getKey());
                                statement.setLong(3, nouvelEtat.equals("Validée") ? quantite : Integer.MAX_VALUE - quantite);
                                if (statement.executeUpdate() != 1) throw new IllegalStateException(
                                        "Stock insuffisant ou quantité hors limite pour modifier le statut.");
                            }
                        }
                    }
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE VENTE SET statut=?,
                                date_annulation=CASE WHEN ?='Annulée' THEN CURRENT_TIMESTAMP ELSE NULL END,
                                motif_annulation=CASE WHEN ?='Annulée' THEN 'Statut modifié depuis l’application' ELSE NULL END
                            WHERE id_vente=?
                            """)) {
                        statement.setString(1, nouvelEtat); statement.setString(2, nouvelEtat);
                        statement.setString(3, nouvelEtat); statement.setInt(4, idVente); statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public VenteCreee creerEtValider(int idUtilisateur, Integer idClient, List<LigneVente> lignes)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierUtilisateurActif(connection, idUtilisateur, true);
                if (idClient != null) verrouillerClient(connection, idClient);

                List<LigneVente> prixVerrouilles = new ArrayList<>();
                BigDecimal montantCalcule = BigDecimal.ZERO.setScale(2);
                for (LigneVente ligne : lignes) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            SELECT m.nom_medicament, m.prix_vente, m.quantite_disponible, m.actif,
                                   (SELECT GROUP_CONCAT(DISTINCT f.nom_fournisseur ORDER BY f.nom_fournisseur SEPARATOR ', ')
                                    FROM DETAIL_APPROVISIONNEMENT da
                                    JOIN APPROVISIONNEMENT a ON a.id_approvisionnement=da.id_approvisionnement
                                    JOIN FOURNISSEUR f ON f.id_fournisseur=a.id_fournisseur
                                    WHERE da.id_medicament=m.id_medicament AND a.statut='Reçu') AS fournisseurs
                            FROM MEDICAMENT m WHERE m.id_medicament=? FOR UPDATE
                            """)) {
                        statement.setInt(1, ligne.idMedicament());
                        try (ResultSet result = statement.executeQuery()) {
                            if (!result.next() || !result.getBoolean("actif")) {
                                throw new IllegalArgumentException("Un médicament sélectionné est introuvable ou archivé.");
                            }
                            int disponible = result.getInt("quantite_disponible");
                            if (disponible < ligne.quantite()) {
                                throw new IllegalStateException("Stock insuffisant pour " + result.getString("nom_medicament")
                                        + " : " + disponible + " disponible(s), " + ligne.quantite() + " demandé(s).");
                            }
                            LigneVente detail = new LigneVente(ligne.idMedicament(), result.getString("nom_medicament"),
                                    ligne.quantite(), result.getBigDecimal("prix_vente"), result.getString("fournisseurs"));
                            prixVerrouilles.add(detail); montantCalcule = montantCalcule.add(detail.sousTotal());
                        }
                    }
                }
                if (montantCalcule.compareTo(new BigDecimal("99999999.99")) > 0) {
                    throw new IllegalStateException("Le total dépasse la limite autorisée par la base.");
                }

                int idVente;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO VENTE (montant_total, statut, id_client, id_utilisateur) VALUES (0, 'En cours', ?, ?)",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    if (idClient == null) statement.setNull(1, Types.INTEGER); else statement.setInt(1, idClient);
                    statement.setInt(2, idUtilisateur); statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("L’identifiant de vente n’a pas été généré.");
                        idVente = keys.getInt(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO DETAIL_VENTE (quantite, prix_unitaire, id_vente, id_medicament)
                        VALUES (?, ?, ?, ?)
                        """)) {
                    for (LigneVente ligne : prixVerrouilles) {
                        statement.setInt(1, ligne.quantite()); statement.setBigDecimal(2, ligne.prixUnitaire());
                        statement.setInt(3, idVente); statement.setInt(4, ligne.idMedicament()); statement.addBatch();
                    }
                    statement.executeBatch();
                }
                for (LigneVente ligne : prixVerrouilles) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE MEDICAMENT SET quantite_disponible=quantite_disponible-?
                            WHERE id_medicament=? AND actif=TRUE AND quantite_disponible>=?
                            """)) {
                        statement.setInt(1, ligne.quantite()); statement.setInt(2, ligne.idMedicament());
                        statement.setInt(3, ligne.quantite());
                        if (statement.executeUpdate() != 1)
                            throw new IllegalStateException("Le stock a changé pendant la vente. La vente a été annulée.");
                    }
                }
                BigDecimal montantEnregistre;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT COALESCE(SUM(sous_total),0) AS total FROM DETAIL_VENTE WHERE id_vente=?")) {
                    statement.setInt(1, idVente);
                    try (ResultSet result = statement.executeQuery()) { result.next(); montantEnregistre = result.getBigDecimal("total"); }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE VENTE SET montant_total=?, statut='Validée' WHERE id_vente=? AND statut='En cours'")) {
                    statement.setBigDecimal(1, montantEnregistre); statement.setInt(2, idVente);
                    if (statement.executeUpdate() != 1) throw new IllegalStateException("La vente n’a pas pu être validée.");
                }
                connection.commit(); return new VenteCreee(idVente, montantEnregistre);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    private void verrouillerClient(Connection connection, int idClient) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT id_client FROM CLIENT WHERE id_client=? FOR UPDATE")) {
            statement.setInt(1, idClient);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Le client sélectionné n’existe plus.");
            }
        }
    }

    private Role verifierUtilisateurActif(Connection connection, int idUtilisateur, boolean verrouiller)
            throws SQLException {
        String sql = "SELECT u.actif,r.nom_role FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role "
                + "WHERE u.id_utilisateur=?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif"))
                    throw new SecurityException("Un compte actif est nécessaire pour enregistrer une vente.");
                return Role.fromDatabase(result.getString("nom_role"));
            }
        }
    }
}
