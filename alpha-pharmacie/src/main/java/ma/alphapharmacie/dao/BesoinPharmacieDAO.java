package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.BesoinPharmacie;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.ResultatDemandePharmacie;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public final class BesoinPharmacieDAO {
    public List<BesoinPharmacie> lister(int idUtilisateur, String filtre) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Role role = roleActif(connection, idUtilisateur, false);
            exigerAccesModule(role);
            String sql = "SELECT b.id_demande,b.nom_medicament,b.statut,b.date_demande,b.nombre_demandes,u.login "
                    + "FROM BESOIN_PHARMACIE b JOIN UTILISATEUR u ON u.id_utilisateur=b.id_utilisateur ";
            String query = filtre == null ? "" : filtre.trim();
            if (!query.isEmpty()) sql += "WHERE "
                    + "(b.nom_medicament LIKE ? OR b.statut LIKE ? OR u.login LIKE ?) ";
            sql += "ORDER BY b.date_demande DESC,b.id_demande DESC";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int parameter = 1;
                if (!query.isEmpty()) {
                    String pattern = "%" + query + "%";
                    statement.setString(parameter++, pattern); statement.setString(parameter++, pattern);
                    statement.setString(parameter, pattern);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<BesoinPharmacie> rows = new ArrayList<>();
                    while (result.next()) {
                        Timestamp date = result.getTimestamp("date_demande");
                        rows.add(new BesoinPharmacie(result.getInt("id_demande"), result.getString("nom_medicament"),
                                result.getString("statut"), result.getString("login"),
                                date == null ? null : date.toLocalDateTime(), result.getInt("nombre_demandes")));
                    }
                    return rows;
                }
            }
        }
    }

    public ResultatDemandePharmacie soumettre(int idUtilisateur, String nom) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Role role = roleActif(connection, idUtilisateur, true);
                exigerGestionDemandes(role);
                String name = nom.trim();
                int stock = -1;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT nom_medicament,quantite_disponible FROM MEDICAMENT
                        WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?))
                        ORDER BY actif DESC,id_medicament LIMIT 1 FOR UPDATE
                        """)) {
                    statement.setString(1, name);
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) { name = result.getString("nom_medicament"); stock = result.getInt("quantite_disponible"); }
                    }
                }
                if (stock > 0) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            DELETE FROM BESOIN_PHARMACIE
                            WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?))
                              AND statut IN ('NOUVELLE DEMANDE','RUPTURE DE STOCK')
                            """)) { statement.setString(1, name); statement.executeUpdate(); }
                    connection.commit();
                    return new ResultatDemandePharmacie(ResultatDemandePharmacie.Type.DEJA_DISPONIBLE, name, stock);
                }
                String status = stock == 0 ? "RUPTURE DE STOCK" : "NOUVELLE DEMANDE";
                try (PreparedStatement duplicate = connection.prepareStatement("""
                        SELECT id_demande,statut FROM BESOIN_PHARMACIE
                        WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?))
                          AND statut IN ('NOUVELLE DEMANDE','RUPTURE DE STOCK')
                        LIMIT 1 FOR UPDATE
                        """)) {
                    duplicate.setString(1, name);
                    try (ResultSet result = duplicate.executeQuery()) {
                        if (result.next()) {
                            try (PreparedStatement update = connection.prepareStatement(
                                    "UPDATE BESOIN_PHARMACIE SET nombre_demandes=nombre_demandes+1 WHERE id_demande=?")) {
                                update.setInt(1, result.getInt("id_demande")); update.executeUpdate();
                            }
                            connection.commit();
                            return new ResultatDemandePharmacie(ResultatDemandePharmacie.Type.DEJA_SIGNALEE, name, 0);
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO BESOIN_PHARMACIE(nom_medicament,statut,id_utilisateur) VALUES (?,?,?)")) {
                    statement.setString(1, name); statement.setString(2, status); statement.setInt(3, idUtilisateur);
                    statement.executeUpdate();
                }
                connection.commit();
                return new ResultatDemandePharmacie(stock == 0
                        ? ResultatDemandePharmacie.Type.RUPTURE
                        : ResultatDemandePharmacie.Type.NOUVELLE_DEMANDE, name, 0);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void incrementer(int idUtilisateur, int idDemande) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Role role = roleActif(connection, idUtilisateur, false);
            exigerGestionDemandes(role);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE BESOIN_PHARMACIE SET nombre_demandes=nombre_demandes+1 WHERE id_demande=?")) {
                statement.setInt(1, idDemande);
                if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Demande introuvable.");
            }
        }
    }

    public void supprimer(int idUtilisateur, int idDemande) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Role role = roleActif(connection, idUtilisateur, false);
            exigerGestionDemandes(role);
            verifierProprietaireOuGestionnaire(connection, idUtilisateur, idDemande, role);
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM BESOIN_PHARMACIE WHERE id_demande=?")) {
                statement.setInt(1, idDemande);
                if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Demande introuvable.");
            }
        }
    }

    public void modifier(int idUtilisateur, int idDemande, String nouveauNom) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Role role = roleActif(connection, idUtilisateur, true);
                exigerGestionDemandes(role);
                verifierProprietaireOuGestionnaire(connection, idUtilisateur, idDemande, role);
                String nom = nouveauNom.trim();
                int stock = -1;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT nom_medicament,quantite_disponible FROM MEDICAMENT
                        WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?))
                        ORDER BY actif DESC,id_medicament LIMIT 1 FOR UPDATE
                        """)) {
                    statement.setString(1, nom);
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) { nom = result.getString("nom_medicament"); stock = result.getInt("quantite_disponible"); }
                    }
                }
                if (stock > 0) throw new IllegalArgumentException(nom + " est disponible en stock; cette demande ne peut pas être conservée.");
                String statut = stock == 0 ? "RUPTURE DE STOCK" : "NOUVELLE DEMANDE";
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT id_demande FROM BESOIN_PHARMACIE
                        WHERE id_demande<>? AND LOWER(TRIM(nom_medicament))=LOWER(TRIM(?))
                          AND statut IN ('NOUVELLE DEMANDE','RUPTURE DE STOCK') LIMIT 1 FOR UPDATE
                        """)) {
                    statement.setInt(1, idDemande); statement.setString(2, nom);
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) throw new IllegalArgumentException("Une demande active existe déjà pour ce médicament.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE BESOIN_PHARMACIE SET nom_medicament=?,statut=? WHERE id_demande=?
                        """)) {
                    statement.setString(1, nom); statement.setString(2, statut); statement.setInt(3, idDemande);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Demande introuvable.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    private void verifierProprietaireOuGestionnaire(Connection connection, int idUtilisateur,
                                                      int idDemande, Role role) throws SQLException {
        String sql = "SELECT id_utilisateur FROM BESOIN_PHARMACIE WHERE id_demande=?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idDemande);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Demande introuvable.");
                boolean gestionnaire = role == Role.ADMIN || role == Role.ASSISTANT_PHARMACIEN;
                if (!gestionnaire && result.getInt("id_utilisateur") != idUtilisateur) {
                    throw new SecurityException("Tu peux modifier ou supprimer uniquement tes propres demandes.");
                }
            }
        }
    }

    private Role roleActif(Connection connection, int idUtilisateur, boolean verrouiller) throws SQLException {
        String sql = "SELECT u.actif,r.nom_role FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role "
                + "WHERE u.id_utilisateur=?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) throw new SecurityException("Un compte actif est requis.");
                return Role.fromDatabase(result.getString("nom_role"));
            }
        }
    }

    private void exigerAccesModule(Role role) {
        if (role == Role.CAISSIER) {
            throw new SecurityException("L'accès aux médicaments demandés est réservé à l'administrateur et à l'assistant pharmacien.");
        }
    }

    /** L'ADMIN peut consulter les demandes, mais seul l'assistant pharmacien peut les créer ou les gérer. */
    private void exigerGestionDemandes(Role role) {
        if (role != Role.ASSISTANT_PHARMACIEN) {
            throw new SecurityException("La gestion des médicaments demandés est réservée à l'assistant pharmacien.");
        }
    }
}
