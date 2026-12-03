package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.PerformanceEmploye;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Requetes JDBC relatives aux comptes et aux roles. */
public final class UtilisateurDAO {
    private static final String COLUMNS = """
            u.id_utilisateur, u.nom, u.prenom, u.login, u.telephone, u.email,
            u.date_creation, u.mot_de_passe_hash, u.actif, r.nom_role
            """;

    public Optional<Utilisateur> trouverParLogin(String login) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM UTILISATEUR u "
                + "INNER JOIN ROLE r ON r.id_role = u.id_role WHERE u.login = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(lireUtilisateur(result)) : Optional.empty();
            }
        }
    }

    public boolean existeAuMoinsUnCompte() throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM UTILISATEUR)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getBoolean(1);
        }
    }

    /** Cree le premier ADMIN une seule fois, sous verrou MySQL partage entre instances. */
    public void creerAdministrateurInitial(String nom, String prenom, String login,
                                           String motDePasseHash) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!obtenirVerrouInitialisation(connection)) {
                throw new SQLException("Une autre initialisation administrateur est en cours.");
            }
            try {
                connection.setAutoCommit(false);
                if (compteExiste(connection)) {
                    throw new IllegalStateException("Un compte existe deja; initialisation refusee.");
                }
                int idRole = trouverIdRole(connection, Role.ADMIN);
                String sql = """
                        INSERT INTO UTILISATEUR
                            (nom, prenom, login, mot_de_passe_hash, actif, id_role)
                        VALUES (?, ?, ?, ?, TRUE, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, nom);
                    statement.setString(2, prenom);
                    statement.setString(3, login);
                    statement.setString(4, motDePasseHash);
                    statement.setInt(5, idRole);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } finally {
                    libererVerrouInitialisation(connection);
                }
            }
        }
    }

    private boolean obtenirVerrouInitialisation(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 10)")) {
            statement.setString(1, "alpha_pharmacie_initial_admin");
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        }
    }

    private void libererVerrouInitialisation(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, "alpha_pharmacie_initial_admin");
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) result.getInt(1);
            }
        }
    }

    private boolean compteExiste(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT EXISTS (SELECT 1 FROM UTILISATEUR)");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getBoolean(1);
        }
    }

    public List<Utilisateur> listerPourAdministrateur(int idAdministrateur, String recherche)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAdministrateurActif(connection, idAdministrateur, false);
            String filtre = recherche == null ? "" : recherche.trim();
            String sql = "SELECT " + COLUMNS + " FROM UTILISATEUR u "
                    + "INNER JOIN ROLE r ON r.id_role = u.id_role ";
            if (!filtre.isEmpty()) {
                sql += "WHERE CAST(u.id_utilisateur AS CHAR) LIKE ? OR u.nom LIKE ? "
                        + "OR u.prenom LIKE ? OR u.login LIKE ? OR u.telephone LIKE ? "
                        + "OR u.email LIKE ? OR r.nom_role LIKE ? ";
            }
            sql += "ORDER BY u.nom, u.prenom, u.id_utilisateur";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (!filtre.isEmpty()) {
                    String motif = "%" + filtre + "%";
                    for (int i = 1; i <= 7; i++) statement.setString(i, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Utilisateur> utilisateurs = new ArrayList<>();
                    while (result.next()) utilisateurs.add(lireUtilisateur(result).sansEmpreinte());
                    return utilisateurs;
                }
            }
        }
    }

    public PerformanceEmploye statistiquesPourAdministrateur(int idAdministrateur, int idCible) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAdministrateurActif(connection, idAdministrateur, false);
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT u.id_utilisateur,CONCAT(u.prenom,' ',u.nom) AS employe,r.nom_role,
                           COALESCE(v.nombre_ventes,0) AS nombre_ventes,
                           COALESCE(v.chiffre_affaires,0) AS chiffre_affaires,
                           COALESCE(c.nombre_clients,0) AS clients
                    FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role
                    LEFT JOIN (SELECT id_utilisateur,COUNT(*) AS nombre_ventes,SUM(montant_total) AS chiffre_affaires
                               FROM VENTE WHERE statut='Validée' GROUP BY id_utilisateur) v ON v.id_utilisateur=u.id_utilisateur
                    LEFT JOIN (SELECT id_utilisateur,COUNT(*) AS nombre_clients FROM CLIENT GROUP BY id_utilisateur) c
                      ON c.id_utilisateur=u.id_utilisateur
                    WHERE u.id_utilisateur=?
                    """)) {
                statement.setInt(1, idCible);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("Utilisateur introuvable.");
                    return new PerformanceEmploye(result.getInt("id_utilisateur"), result.getString("employe"),
                            result.getString("nom_role"), result.getLong("nombre_ventes"),
                            result.getBigDecimal("chiffre_affaires"), result.getLong("clients"));
                }
            }
        }
    }

    public void creer(int idAdministrateur, String nom, String prenom, String login,
                      String telephone, String email, Role role, String motDePasseHash)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAdministrateurActif(connection, idAdministrateur, true);
                verifierLoginDisponible(connection, login, null);
                int idRole = trouverIdRole(connection, role);
                String sql = """
                        INSERT INTO UTILISATEUR
                            (nom, prenom, login, mot_de_passe_hash, telephone, email, actif, id_role)
                        VALUES (?, ?, ?, ?, ?, ?, TRUE, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, nom);
                    statement.setString(2, prenom);
                    statement.setString(3, login);
                    statement.setString(4, motDePasseHash);
                    statement.setString(5, telephone);
                    statement.setString(6, email);
                    statement.setInt(7, idRole);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void modifier(int idAdministrateur, int idUtilisateur, String nom, String prenom,
                         String login, String telephone, String email, Role role,
                         String nouveauHash, boolean changerMotDePasse) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAdministrateurActif(connection, idAdministrateur, true);
                CompteVerrouille cible = verrouillerCompte(connection, idUtilisateur);
                verifierLoginDisponible(connection, login, idUtilisateur);
                int idRole = trouverIdRole(connection, role);
                if (cible.actif && cible.idRole == idRoleRoleAdmin(connection)
                        && idRole != cible.idRole && compterAdministrateursActifs(connection) <= 1) {
                    throw new IllegalStateException("Il faut conserver au moins un administrateur actif.");
                }
                if (idAdministrateur == idUtilisateur && idRole != idRoleRoleAdmin(connection)) {
                    throw new IllegalStateException("Vous ne pouvez pas retirer votre propre role ADMIN.");
                }

                String sql = changerMotDePasse
                        ? "UPDATE UTILISATEUR SET nom=?, prenom=?, login=?, telephone=?, email=?, id_role=?, mot_de_passe_hash=? WHERE id_utilisateur=?"
                        : "UPDATE UTILISATEUR SET nom=?, prenom=?, login=?, telephone=?, email=?, id_role=? WHERE id_utilisateur=?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, nom);
                    statement.setString(2, prenom);
                    statement.setString(3, login);
                    statement.setString(4, telephone);
                    statement.setString(5, email);
                    statement.setInt(6, idRole);
                    if (changerMotDePasse) {
                        statement.setString(7, nouveauHash);
                        statement.setInt(8, idUtilisateur);
                    } else {
                        statement.setInt(7, idUtilisateur);
                    }
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void modifierMonProfil(int idUtilisateur, String nom, String prenom, String login,
                                  String telephone, String email) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT actif FROM UTILISATEUR WHERE id_utilisateur=? FOR UPDATE")) {
                    check.setInt(1, idUtilisateur);
                    try (ResultSet rows = check.executeQuery()) {
                        if (!rows.next() || !rows.getBoolean("actif")) throw new SecurityException("Un compte actif est requis.");
                    }
                }
                verifierLoginDisponible(connection, login, idUtilisateur);
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE UTILISATEUR SET nom=?,prenom=?,login=?,telephone=?,email=? WHERE id_utilisateur=?")) {
                    update.setString(1, nom); update.setString(2, prenom); update.setString(3, login);
                    update.setString(4, telephone); update.setString(5, email); update.setInt(6, idUtilisateur);
                    if (update.executeUpdate() != 1) throw new IllegalArgumentException("Profil introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    private void verifierLoginDisponible(Connection connection, String login, Integer idIgnore) throws SQLException {
        String sql = "SELECT 1 FROM UTILISATEUR WHERE LOWER(login)=LOWER(?)"
                + (idIgnore == null ? "" : " AND id_utilisateur<>?") + " LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            if (idIgnore != null) statement.setInt(2, idIgnore);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) throw new IllegalArgumentException("Cet identifiant est déjà utilisé par un autre employé.");
            }
        }
    }

    public void changerEtat(int idAdministrateur, int idUtilisateur, boolean actif) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAdministrateurActif(connection, idAdministrateur, true);
                CompteVerrouille cible = verrouillerCompte(connection, idUtilisateur);
                if (idAdministrateur == idUtilisateur && !actif) {
                    throw new IllegalStateException("Vous ne pouvez pas desactiver votre propre compte.");
                }
                if (cible.actif && !actif && cible.idRole == idRoleRoleAdmin(connection)
                        && compterAdministrateursActifs(connection) <= 1) {
                    throw new IllegalStateException("Il faut conserver au moins un administrateur actif.");
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE UTILISATEUR SET actif=? WHERE id_utilisateur=?")) {
                    statement.setBoolean(1, actif);
                    statement.setInt(2, idUtilisateur);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void verifierAdministrateurActif(Connection connection, int idUtilisateur,
                                             boolean verrouiller) throws SQLException {
        String sql = """
                SELECT u.actif, r.nom_role FROM UTILISATEUR u
                INNER JOIN ROLE r ON r.id_role=u.id_role WHERE u.id_utilisateur=?
                """ + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")
                        || Role.fromDatabase(result.getString("nom_role")) != Role.ADMIN) {
                    throw new SecurityException("Cette operation est reservee a un administrateur actif.");
                }
            }
        }
    }

    private CompteVerrouille verrouillerCompte(Connection connection, int idUtilisateur)
            throws SQLException {
        String sql = "SELECT id_role, actif FROM UTILISATEUR WHERE id_utilisateur=? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Le compte selectionne n'existe plus.");
                return new CompteVerrouille(result.getInt("id_role"), result.getBoolean("actif"));
            }
        }
    }

    private int trouverIdRole(Connection connection, Role role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id_role FROM ROLE WHERE nom_role=?")) {
            statement.setString(1, role.name());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Le role " + role + " manque dans la table ROLE.");
                return result.getInt("id_role");
            }
        }
    }

    private int idRoleRoleAdmin(Connection connection) throws SQLException {
        return trouverIdRole(connection, Role.ADMIN);
    }

    private int compterAdministrateursActifs(Connection connection) throws SQLException {
        String sql = "SELECT id_utilisateur FROM UTILISATEUR "
                + "WHERE id_role=? AND actif=TRUE ORDER BY id_utilisateur FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idRoleRoleAdmin(connection));
            try (ResultSet result = statement.executeQuery()) {
                int nombre = 0;
                while (result.next()) nombre++;
                return nombre;
            }
        }
    }

    private Utilisateur lireUtilisateur(ResultSet result) throws SQLException {
        Timestamp dateCreation = result.getTimestamp("date_creation");
        return new Utilisateur(
                result.getInt("id_utilisateur"), result.getString("nom"),
                result.getString("prenom"), result.getString("login"),
                result.getString("telephone"), result.getString("email"),
                dateCreation == null ? null : dateCreation.toLocalDateTime(),
                result.getBoolean("actif"), Role.fromDatabase(result.getString("nom_role")),
                result.getString("mot_de_passe_hash"));
    }

    private record CompteVerrouille(int idRole, boolean actif) { }
}
