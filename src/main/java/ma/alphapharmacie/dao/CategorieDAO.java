package ma.alphapharmacie.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;

/** Associe les catégories à une fiche médicament dans la table de liaison existante. */
public final class CategorieDAO {
    private CategorieDAO() { }

    public static void remplacerPourMedicament(Connection connection, int idMedicament, String saisie)
            throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM CATEGORIE_MEDICAMENT WHERE id_medicament=?")) {
            delete.setInt(1, idMedicament);
            delete.executeUpdate();
        }
        Set<String> categories = new LinkedHashSet<>();
        if (saisie != null) {
            for (String value : saisie.split(",")) {
                String nom = value.trim().replaceAll("\\s+", " ");
                if (!nom.isBlank()) categories.add(nom);
            }
        }
        for (String nom : categories) {
            int idCategorie = -1;
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT id_categorie FROM CATEGORIE WHERE LOWER(TRIM(nom_categorie))=LOWER(TRIM(?)) LIMIT 1")) {
                select.setString(1, nom);
                try (ResultSet result = select.executeQuery()) {
                    if (result.next()) idCategorie = result.getInt(1);
                }
            }
            if (idCategorie < 0) {
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO CATEGORIE(nom_categorie) VALUES (?)", PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, nom);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("La catégorie « " + nom + " » n’a pas été créée.");
                        idCategorie = keys.getInt(1);
                    }
                }
            }
            try (PreparedStatement link = connection.prepareStatement(
                    "INSERT IGNORE INTO CATEGORIE_MEDICAMENT(id_medicament,id_categorie) VALUES (?,?)")) {
                link.setInt(1, idMedicament); link.setInt(2, idCategorie); link.executeUpdate();
            }
        }
    }

    public static String normaliserSaisie(String saisie) {
        if (saisie == null) return null;
        if (saisie.isBlank()) return "";
        Set<String> values = new LinkedHashSet<>();
        for (String value : saisie.split(",")) {
            String name = value.trim().replaceAll("\\s+", " ");
            if (name.isBlank()) continue;
            if (name.length() > 80) throw new IllegalArgumentException("Chaque catégorie est limitée à 80 caractères.");
            values.add(name);
        }
        return values.isEmpty() ? null : String.join(", ", values);
    }
}
