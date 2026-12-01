package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.FournisseurStatistiques;
import ma.alphapharmacie.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class FournisseurDAO {
    public List<Fournisseur> lister(int idUtilisateur, String filtre, boolean actifsSeulement)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAcces(connection, idUtilisateur, false);
            String texte = filtre == null ? "" : filtre.trim();
            String sql = "SELECT id_fournisseur, nom_fournisseur, telephone, email, adresse, actif "
                    + "FROM FOURNISSEUR WHERE (?=FALSE OR actif=TRUE) ";
            if (!texte.isEmpty()) {
                sql += "AND (CAST(id_fournisseur AS CHAR) LIKE ? OR nom_fournisseur LIKE ? "
                        + "OR COALESCE(telephone,'') LIKE ? OR COALESCE(email,'') LIKE ? "
                        + "OR COALESCE(adresse,'') LIKE ?) ";
            }
            sql += "ORDER BY (SELECT COUNT(*) FROM APPROVISIONNEMENT a WHERE a.id_fournisseur=FOURNISSEUR.id_fournisseur AND a.statut='Reçu') DESC, "
                    + "nom_fournisseur, id_fournisseur";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBoolean(1, actifsSeulement);
                if (!texte.isEmpty()) {
                    String motif = "%" + texte + "%";
                    for (int i = 2; i <= 6; i++) statement.setString(i, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Fournisseur> fournisseurs = new ArrayList<>();
                    while (result.next()) fournisseurs.add(new Fournisseur(
                            result.getInt("id_fournisseur"), result.getString("nom_fournisseur"),
                            result.getString("telephone"), result.getString("email"),
                            result.getString("adresse"), result.getBoolean("actif")));
                    return fournisseurs;
                }
            }
        }
    }

    public FournisseurStatistiques statistiques(int idAdministrateur, int idFournisseur) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAcces(connection, idAdministrateur, false);
            String nom;
            long commandes;
            long unites;
            java.math.BigDecimal achats;
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT f.nom_fournisseur,
                           COUNT(DISTINCT CASE WHEN a.statut='Reçu' THEN a.id_approvisionnement END) AS commandes,
                           COALESCE(SUM(CASE WHEN a.statut='Reçu' THEN d.quantite ELSE 0 END),0) AS unites,
                           COALESCE(SUM(CASE WHEN a.statut='Reçu' THEN d.sous_total ELSE 0 END),0) AS achats
                    FROM FOURNISSEUR f
                    LEFT JOIN APPROVISIONNEMENT a ON a.id_fournisseur=f.id_fournisseur
                    LEFT JOIN DETAIL_APPROVISIONNEMENT d ON d.id_approvisionnement=a.id_approvisionnement
                    WHERE f.id_fournisseur=? GROUP BY f.id_fournisseur,f.nom_fournisseur
                    """)) {
                statement.setInt(1, idFournisseur);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("Fournisseur introuvable.");
                    nom = result.getString("nom_fournisseur"); commandes = result.getLong("commandes");
                    unites = result.getLong("unites"); achats = result.getBigDecimal("achats");
                }
            }
            List<String> top = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT m.nom_medicament,SUM(d.quantite) AS quantite
                    FROM APPROVISIONNEMENT a JOIN DETAIL_APPROVISIONNEMENT d ON d.id_approvisionnement=a.id_approvisionnement
                    JOIN MEDICAMENT m ON m.id_medicament=d.id_medicament
                    WHERE a.id_fournisseur=? AND a.statut='Reçu'
                    GROUP BY m.id_medicament,m.nom_medicament ORDER BY quantite DESC,m.nom_medicament LIMIT 5
                    """)) {
                statement.setInt(1, idFournisseur);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) top.add(result.getString("nom_medicament") + " — " + result.getLong("quantite") + " unités");
                }
            }
            return new FournisseurStatistiques(nom, commandes, unites, achats, top);
        }
    }

    public void creer(int idUtilisateur, String nom, String telephone, String email, String adresse)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO FOURNISSEUR (nom_fournisseur, telephone, email, adresse, actif) "
                                + "VALUES (?, ?, ?, ?, TRUE)")) {
                    statement.setString(1, nom); statement.setString(2, telephone);
                    statement.setString(3, email); statement.setString(4, adresse);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void modifier(int idUtilisateur, int idFournisseur, String nom,
                         String telephone, String email, String adresse) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE FOURNISSEUR SET nom_fournisseur=?, telephone=?, email=?, adresse=? "
                                + "WHERE id_fournisseur=?")) {
                    statement.setString(1, nom); statement.setString(2, telephone);
                    statement.setString(3, email); statement.setString(4, adresse);
                    statement.setInt(5, idFournisseur);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Fournisseur introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void changerEtat(int idUtilisateur, int idFournisseur, boolean actif) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE FOURNISSEUR SET actif=? WHERE id_fournisseur=?")) {
                    statement.setBoolean(1, actif); statement.setInt(2, idFournisseur);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Fournisseur introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public boolean estActif(Connection connection, int idFournisseur, boolean verrouiller)
            throws SQLException {
        String sql = "SELECT actif FROM FOURNISSEUR WHERE id_fournisseur=?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idFournisseur);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean("actif");
            }
        }
    }

    void verifierAcces(Connection connection, int idUtilisateur, boolean modifier) throws SQLException {
        String sql = "SELECT u.actif,r.nom_role FROM UTILISATEUR u "
                + "JOIN ROLE r ON r.id_role=u.id_role WHERE u.id_utilisateur=?"
                + (modifier ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) {
                    throw new SecurityException("Un compte actif est necessaire.");
                }
                Role role = Role.fromDatabase(result.getString("nom_role"));
                if (modifier && role != Role.ADMIN) {
                    throw new SecurityException("Seul l'administrateur peut ajouter, modifier ou archiver un fournisseur.");
                }
                if (!modifier && role != Role.ADMIN && role != Role.ASSISTANT_PHARMACIEN) {
                    throw new SecurityException("La consultation des fournisseurs est reservee aux roles pharmacie et administrateur.");
                }
            }
        }
    }
}
