package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TypeProduit;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Operations JDBC du catalogue et consultation du stock. */
public final class MedicamentDAO {
    private static final String COLONNES = """
            m.id_medicament, m.nom_medicament, m.reference_medicament, m.description, m.prix_vente,
            m.quantite_disponible, m.seuil_minimum, m.date_expiration,
            m.actif, m.type_produit,
            GROUP_CONCAT(DISTINCT c.nom_categorie ORDER BY c.nom_categorie SEPARATOR ', ') AS categories,
            (SELECT GROUP_CONCAT(DISTINCT f.nom_fournisseur ORDER BY f.nom_fournisseur SEPARATOR ', ')
             FROM DETAIL_APPROVISIONNEMENT da
             JOIN APPROVISIONNEMENT a ON a.id_approvisionnement=da.id_approvisionnement
             JOIN FOURNISSEUR f ON f.id_fournisseur=a.id_fournisseur
             WHERE da.id_medicament=m.id_medicament AND a.statut='Reçu') AS fournisseurs
            """;

    public List<Medicament> rechercher(int idUtilisateur, String filtre) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAcces(connection, idUtilisateur, false);
            String texte = filtre == null ? "" : filtre.trim();
            String sql = "SELECT " + COLONNES + " FROM MEDICAMENT m "
                    + "LEFT JOIN CATEGORIE_MEDICAMENT cm ON cm.id_medicament=m.id_medicament "
                    + "LEFT JOIN CATEGORIE c ON c.id_categorie=cm.id_categorie ";
            if (!texte.isEmpty()) {
                sql += "WHERE CAST(m.id_medicament AS CHAR) LIKE ? OR m.reference_medicament LIKE ? OR m.nom_medicament LIKE ? "
                        + "OR COALESCE(m.description, '') LIKE ? OR m.type_produit LIKE ? "
                        + "OR COALESCE(c.nom_categorie, '') LIKE ? ";
            }
            sql += "GROUP BY m.id_medicament ORDER BY m.nom_medicament, m.id_medicament";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (!texte.isEmpty()) {
                    String motif = "%" + texte + "%";
                    for (int i = 1; i <= 6; i++) statement.setString(i, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Medicament> medicaments = new ArrayList<>();
                    while (result.next()) medicaments.add(lire(result));
                    return medicaments;
                }
            }
        }
    }

    public List<Medicament> rechercherFournisPar(int idUtilisateur, int idFournisseur) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierAcces(connection, idUtilisateur, false);
            String sql = "SELECT " + COLONNES + " FROM MEDICAMENT m "
                    + "LEFT JOIN CATEGORIE_MEDICAMENT cm ON cm.id_medicament=m.id_medicament "
                    + "LEFT JOIN CATEGORIE c ON c.id_categorie=cm.id_categorie "
                    + "WHERE m.actif=TRUE AND EXISTS (SELECT 1 FROM DETAIL_APPROVISIONNEMENT da "
                    + "JOIN APPROVISIONNEMENT a ON a.id_approvisionnement=da.id_approvisionnement "
                    + "WHERE da.id_medicament=m.id_medicament AND a.id_fournisseur=? AND a.statut='Reçu') "
                    + "GROUP BY m.id_medicament ORDER BY m.nom_medicament,m.id_medicament";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idFournisseur);
                try (ResultSet result = statement.executeQuery()) {
                    List<Medicament> rows = new ArrayList<>();
                    while (result.next()) rows.add(lire(result));
                    return rows;
                }
            }
        }
    }

    public void creer(int idUtilisateur, String nom, String description, java.math.BigDecimal prix,
                      int seuilMinimum, Date expiration, TypeProduit type) throws SQLException {
        creer(idUtilisateur, nom, description, prix, seuilMinimum, expiration, type, null);
    }

    public void creer(int idUtilisateur, String nom, String description, java.math.BigDecimal prix,
                      int seuilMinimum, Date expiration, TypeProduit type, String categories) throws SQLException {
        creer(idUtilisateur, nom, genererReference(), description, prix, seuilMinimum, expiration, type, categories);
    }

    public void creer(int idUtilisateur, String nom, String reference, String description, java.math.BigDecimal prix,
                      int seuilMinimum, Date expiration, TypeProduit type, String categories) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement duplicate = connection.prepareStatement(
                        "SELECT id_medicament FROM MEDICAMENT WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?)) LIMIT 1")) {
                    duplicate.setString(1, nom);
                    try (ResultSet result = duplicate.executeQuery()) {
                        if (result.next()) throw new IllegalArgumentException(
                                "Ce médicament existe déjà. Sélectionne sa fiche existante pour compléter son stock.");
                    }
                }
                verifierReferenceDisponible(connection, reference, null);
                String sql = """
                        INSERT INTO MEDICAMENT
                            (nom_medicament, reference_medicament, description, prix_vente, quantite_disponible,
                             seuil_minimum, date_expiration, actif, type_produit)
                        VALUES (?, ?, ?, ?, 0, ?, ?, TRUE, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, nom);
                    statement.setString(2, reference.trim());
                    statement.setString(3, description);
                    statement.setBigDecimal(4, prix);
                    statement.setInt(5, seuilMinimum);
                    statement.setDate(6, expiration);
                    statement.setString(7, type.name());
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("L’identifiant du médicament n’a pas été généré.");
                        CategorieDAO.remplacerPourMedicament(connection, keys.getInt(1), categories);
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void modifier(int idUtilisateur, int idMedicament, String nom, String description,
                         java.math.BigDecimal prix, int seuilMinimum, Date expiration,
                         TypeProduit type) throws SQLException {
        modifier(idUtilisateur, idMedicament, nom, description, prix, seuilMinimum, expiration, type, null);
    }

    public void modifier(int idUtilisateur, int idMedicament, String nom, String description,
                         java.math.BigDecimal prix, int seuilMinimum, Date expiration,
                         TypeProduit type, String categories) throws SQLException {
        modifier(idUtilisateur, idMedicament, null, nom, description, prix, seuilMinimum, expiration, type, categories);
    }

    public void modifier(int idUtilisateur, int idMedicament, String reference, String nom, String description,
                         java.math.BigDecimal prix, int seuilMinimum, Date expiration,
                         TypeProduit type, String categories) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement duplicate = connection.prepareStatement("""
                        SELECT id_medicament FROM MEDICAMENT
                        WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?)) AND id_medicament<>? LIMIT 1
                        """)) {
                    duplicate.setString(1, nom); duplicate.setInt(2, idMedicament);
                    try (ResultSet result = duplicate.executeQuery()) {
                        if (result.next()) throw new IllegalArgumentException(
                                "Une autre fiche porte déjà ce nom. Modifie la fiche existante au lieu de la dupliquer.");
                    }
                }
                if (reference != null) verifierReferenceDisponible(connection, reference, idMedicament);
                String sql = """
                        UPDATE MEDICAMENT
                        SET nom_medicament=?, reference_medicament=COALESCE(?,reference_medicament),
                            description=?, prix_vente=?, seuil_minimum=?, date_expiration=?, type_produit=?
                        WHERE id_medicament=?
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, nom);
                    statement.setString(2, reference);
                    statement.setString(3, description);
                    statement.setBigDecimal(4, prix);
                    statement.setInt(5, seuilMinimum);
                    statement.setDate(6, expiration);
                    statement.setString(7, type.name());
                    statement.setInt(8, idMedicament);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Le medicament n'existe plus.");
                    }
                }
                if (categories != null) CategorieDAO.remplacerPourMedicament(connection, idMedicament, categories);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void changerEtat(int idUtilisateur, int idMedicament, boolean actif) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierAcces(connection, idUtilisateur, true);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE MEDICAMENT SET actif=? WHERE id_medicament=?")) {
                    statement.setBoolean(1, actif);
                    statement.setInt(2, idMedicament);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Le medicament n'existe plus.");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void verifierAcces(Connection connection, int idUtilisateur, boolean modifier)
            throws SQLException {
        String sql = """
                SELECT u.actif, r.nom_role FROM UTILISATEUR u
                INNER JOIN ROLE r ON r.id_role=u.id_role WHERE u.id_utilisateur=?
                """ + (modifier ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) {
                    throw new SecurityException("Un compte actif est necessaire pour consulter le catalogue.");
                }
                Role role = Role.fromDatabase(result.getString("nom_role"));
                if (modifier && role != Role.ADMIN && role != Role.ASSISTANT_PHARMACIEN) {
                    throw new SecurityException("La modification du catalogue est reservee a l'administrateur et a l'assistant pharmacien.");
                }
            }
        }
    }

    private Medicament lire(ResultSet result) throws SQLException {
        Date expiration = result.getDate("date_expiration");
        String categories = result.getString("categories");
        List<String> nomsCategories = categories == null || categories.isBlank()
                ? List.of() : List.of(categories.split(", "));
        return new Medicament(
                result.getInt("id_medicament"), result.getString("nom_medicament"),
                result.getString("description"), result.getBigDecimal("prix_vente"),
                result.getInt("quantite_disponible"), result.getInt("seuil_minimum"),
                expiration == null ? null : expiration.toLocalDate(), result.getBoolean("actif"),
                TypeProduit.valueOf(result.getString("type_produit")), nomsCategories,
                result.getString("fournisseurs"), result.getString("reference_medicament"));
    }

    private void verifierReferenceDisponible(Connection connection, String reference, Integer idExclu) throws SQLException {
        String sql = "SELECT id_medicament FROM MEDICAMENT WHERE LOWER(TRIM(reference_medicament))=LOWER(TRIM(?))"
                + (idExclu == null ? "" : " AND id_medicament<>?") + " LIMIT 1 FOR UPDATE";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, reference);
            if (idExclu != null) query.setInt(2, idExclu);
            try (ResultSet row = query.executeQuery()) {
                if (row.next()) throw new IllegalArgumentException("Cette référence médicament est déjà utilisée.");
            }
        }
    }

    private static String genererReference() {
        return "MED-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    }
}
