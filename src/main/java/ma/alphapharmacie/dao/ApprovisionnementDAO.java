package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Role;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.IdentityHashMap;

/** Transactions d'approvisionnement et mise a jour atomique du stock a la reception. */
public final class ApprovisionnementDAO {
    private final FournisseurDAO fournisseurDAO = new FournisseurDAO();

    public List<Approvisionnement> lister(int idUtilisateur, String filtre) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierGestionnaire(connection, idUtilisateur, false);
            String texte = filtre == null ? "" : filtre.trim();
            String sql = """
                    SELECT a.id_approvisionnement, a.date_approvisionnement, a.montant_total, a.statut,
                           a.id_fournisseur, f.nom_fournisseur, u.login, COUNT(d.id_detail_approvisionnement) AS lignes
                    FROM APPROVISIONNEMENT a
                    JOIN FOURNISSEUR f ON f.id_fournisseur=a.id_fournisseur
                    JOIN UTILISATEUR u ON u.id_utilisateur=a.id_utilisateur
                    LEFT JOIN DETAIL_APPROVISIONNEMENT d ON d.id_approvisionnement=a.id_approvisionnement
                    """;
            if (!texte.isEmpty()) {
                sql += "WHERE CAST(a.id_approvisionnement AS CHAR) LIKE ? OR f.nom_fournisseur LIKE ? "
                        + "OR a.statut LIKE ? OR CAST(a.date_approvisionnement AS CHAR) LIKE ? ";
            }
            sql += "GROUP BY a.id_approvisionnement, a.date_approvisionnement, a.montant_total, "
                    + "a.statut, a.id_fournisseur, f.nom_fournisseur, u.login "
                    + "ORDER BY a.date_approvisionnement DESC, a.id_approvisionnement DESC";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (!texte.isEmpty()) {
                    String motif = "%" + texte + "%";
                    for (int i = 1; i <= 4; i++) statement.setString(i, motif);
                }
                try (ResultSet result = statement.executeQuery()) {
                    List<Approvisionnement> liste = new ArrayList<>();
                    while (result.next()) {
                        Timestamp date = result.getTimestamp("date_approvisionnement");
                        liste.add(new Approvisionnement(result.getInt("id_approvisionnement"),
                                date == null ? null : date.toLocalDateTime(), result.getBigDecimal("montant_total"),
                                result.getString("statut"), result.getInt("id_fournisseur"),
                                result.getString("nom_fournisseur"), result.getString("login"),
                                result.getInt("lignes")));
                    }
                    return liste;
                }
            }
        }
    }

    public List<LigneApprovisionnement> details(int idUtilisateur, int idApprovisionnement)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            verifierGestionnaire(connection, idUtilisateur, false);
            String sql = """
                    SELECT d.id_medicament, m.nom_medicament, d.quantite, d.cout_unitaire
                    FROM DETAIL_APPROVISIONNEMENT d JOIN MEDICAMENT m ON m.id_medicament=d.id_medicament
                    WHERE d.id_approvisionnement=? ORDER BY m.nom_medicament
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idApprovisionnement);
                try (ResultSet result = statement.executeQuery()) {
                    List<LigneApprovisionnement> lignes = new ArrayList<>();
                    while (result.next()) lignes.add(new LigneApprovisionnement(
                            result.getInt("id_medicament"), result.getString("nom_medicament"),
                            result.getInt("quantite"), result.getBigDecimal("cout_unitaire")));
                    return lignes;
                }
            }
        }
    }

    /** Retourne le dernier coût reçu pour un couple fournisseur/médicament, s'il existe. */
    public Optional<BigDecimal> dernierCoutUnitaire(int idFournisseur, int idMedicament) throws SQLException {
        String sql = """
                SELECT d.cout_unitaire
                FROM APPROVISIONNEMENT a
                JOIN DETAIL_APPROVISIONNEMENT d ON d.id_approvisionnement=a.id_approvisionnement
                WHERE a.id_fournisseur=? AND d.id_medicament=? AND a.statut='Reçu'
                ORDER BY a.date_approvisionnement DESC, a.id_approvisionnement DESC,
                         d.id_detail_approvisionnement DESC
                LIMIT 1
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idFournisseur);
            statement.setInt(2, idMedicament);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.ofNullable(result.getBigDecimal("cout_unitaire")) : Optional.empty();
            }
        }
    }

    /** Modifie uniquement les commandes non réceptionnées; une réception reste définitive pour préserver le stock. */
    public void changerStatuts(int idUtilisateur, Map<Integer, String> changements) throws SQLException {
        if (changements == null || changements.isEmpty()) return;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierGestionnaire(connection, idUtilisateur, true);
                for (Map.Entry<Integer, String> entry : changements.entrySet()) {
                    String statut = entry.getValue();
                    if (!Set.of("En attente", "Annulée").contains(statut))
                        throw new IllegalArgumentException("Statut d’approvisionnement invalide.");
                    String actuel;
                    try (PreparedStatement select = connection.prepareStatement(
                            "SELECT statut FROM APPROVISIONNEMENT WHERE id_approvisionnement=? FOR UPDATE")) {
                        select.setInt(1, entry.getKey());
                        try (ResultSet result = select.executeQuery()) {
                            if (!result.next()) throw new IllegalArgumentException("Un approvisionnement sélectionné n’existe plus.");
                            actuel = result.getString("statut");
                        }
                    }
                    if ("Reçu".equals(actuel))
                        throw new IllegalStateException("Un approvisionnement reçu ne peut plus être annulé, car son stock est déjà intégré.");
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE APPROVISIONNEMENT SET statut=? WHERE id_approvisionnement=?")) {
                        update.setString(1, statut); update.setInt(2, entry.getKey()); update.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void creer(int idUtilisateur, int idFournisseur, List<LigneApprovisionnement> lignes,
                      BigDecimal montantTotal) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierGestionnaire(connection, idUtilisateur, true);
                if (!fournisseurDAO.estActif(connection, idFournisseur, true)) {
                    throw new IllegalArgumentException("Le fournisseur est introuvable ou archive.");
                }
                Map<LigneApprovisionnement, Integer> identifiants = new IdentityHashMap<>();
                for (LigneApprovisionnement ligne : lignes) {
                    if (ligne.nouveauMedicament()) {
                        String nom = ligne.nomMedicament().trim();
                        String reference = ligne.referenceNouveau() == null ? "" : ligne.referenceNouveau().trim().toUpperCase(java.util.Locale.ROOT);
                        if (reference.isBlank() || reference.length() > 40)
                            throw new IllegalArgumentException("La référence du nouveau médicament est obligatoire (40 caractères maximum).");
                        try (PreparedStatement query = connection.prepareStatement(
                                "SELECT id_medicament FROM MEDICAMENT WHERE LOWER(TRIM(reference_medicament))=LOWER(TRIM(?)) LIMIT 1 FOR UPDATE")) {
                            query.setString(1, reference);
                            try (ResultSet result = query.executeQuery()) {
                                if (result.next()) throw new IllegalArgumentException("Cette référence médicament est déjà utilisée.");
                            }
                        }
                        try (PreparedStatement duplicate = connection.prepareStatement(
                                "SELECT id_medicament FROM MEDICAMENT WHERE LOWER(TRIM(nom_medicament))=LOWER(TRIM(?)) LIMIT 1 FOR UPDATE")) {
                            duplicate.setString(1, nom);
                            try (ResultSet result = duplicate.executeQuery()) {
                                if (result.next()) throw new IllegalArgumentException(
                                        "« " + nom + " » existe déjà dans le catalogue. Sélectionne la fiche proposée pour réapprovisionner ce médicament.");
                            }
                        }
                        int idMedicament;
                        try (PreparedStatement insertMedicament = connection.prepareStatement("""
                                INSERT INTO MEDICAMENT
                                    (nom_medicament, reference_medicament, description, prix_vente, quantite_disponible,
                                     seuil_minimum, date_expiration, actif, type_produit)
                                VALUES (?, ?, NULL, ?, 0, ?, ?, TRUE, ?)
                                """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                            insertMedicament.setString(1, nom);
                            insertMedicament.setString(2, reference);
                            insertMedicament.setBigDecimal(3, ligne.prixVenteNouveau());
                            insertMedicament.setInt(4, ligne.seuilMinimumNouveau());
                            insertMedicament.setDate(5, ligne.dateExpirationNouvelle() == null
                                    ? null : Date.valueOf(ligne.dateExpirationNouvelle()));
                            insertMedicament.setString(6, ligne.typeNouveau().name());
                            insertMedicament.executeUpdate();
                            try (ResultSet keys = insertMedicament.getGeneratedKeys()) {
                                if (!keys.next()) throw new SQLException("La fiche médicament n'a pas reçu d'identifiant.");
                                idMedicament = keys.getInt(1);
                            }
                        }
                        CategorieDAO.remplacerPourMedicament(connection, idMedicament, ligne.categoriesNouvelles());
                        identifiants.put(ligne, idMedicament);
                    } else {
                        verifierMedicamentActif(connection, ligne.idMedicament());
                        identifiants.put(ligne, ligne.idMedicament());
                    }
                }

                int idApprovisionnement;
                String insert = """
                        INSERT INTO APPROVISIONNEMENT (montant_total, statut, id_utilisateur, id_fournisseur)
                        VALUES (?, 'En attente', ?, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(insert,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setBigDecimal(1, montantTotal);
                    statement.setInt(2, idUtilisateur);
                    statement.setInt(3, idFournisseur);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("L'identifiant de l'approvisionnement n'a pas ete genere.");
                        idApprovisionnement = keys.getInt(1);
                    }
                }
                String detail = """
                        INSERT INTO DETAIL_APPROVISIONNEMENT
                            (quantite, cout_unitaire, id_approvisionnement, id_medicament)
                        VALUES (?, ?, ?, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(detail)) {
                    for (LigneApprovisionnement ligne : lignes) {
                        statement.setInt(1, ligne.quantite());
                        statement.setBigDecimal(2, ligne.coutUnitaire());
                        statement.setInt(3, idApprovisionnement);
                        statement.setInt(4, identifiants.get(ligne));
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    /** Recoit une commande une seule fois : details, stock et statut sont atomiques. */
    public void recevoir(int idUtilisateur, int idApprovisionnement) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifierGestionnaire(connection, idUtilisateur, true);
                String statut;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT statut FROM APPROVISIONNEMENT WHERE id_approvisionnement=? FOR UPDATE")) {
                    statement.setInt(1, idApprovisionnement);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new IllegalArgumentException("Approvisionnement introuvable.");
                        statut = result.getString("statut");
                    }
                }
                if (!"En attente".equals(statut)) {
                    throw new IllegalStateException("Cet approvisionnement a deja ete recu.");
                }

                Map<Integer, Long> quantites = new LinkedHashMap<>();
                String lireDetails = "SELECT id_medicament, quantite FROM DETAIL_APPROVISIONNEMENT "
                        + "WHERE id_approvisionnement=? ORDER BY id_medicament FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(lireDetails)) {
                    statement.setInt(1, idApprovisionnement);
                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) quantites.merge(result.getInt("id_medicament"),
                                (long) result.getInt("quantite"), Long::sum);
                    }
                }
                if (quantites.isEmpty()) throw new IllegalStateException("Impossible de recevoir une commande sans detail.");

                for (Map.Entry<Integer, Long> entree : quantites.entrySet()) {
                    long quantite = entree.getValue();
                    if (quantite <= 0 || quantite > Integer.MAX_VALUE) {
                        throw new IllegalStateException("La quantite cumulee depasse la limite autorisee.");
                    }
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE MEDICAMENT
                            SET quantite_disponible=quantite_disponible+?
                            WHERE id_medicament=? AND quantite_disponible<=?
                            """)) {
                        statement.setInt(1, (int) quantite);
                        statement.setInt(2, entree.getKey());
                        statement.setLong(3, Integer.MAX_VALUE - quantite);
                        if (statement.executeUpdate() != 1) {
                            throw new IllegalStateException("Stock introuvable ou quantite totale trop elevee.");
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement("""
                        DELETE b FROM BESOIN_PHARMACIE b
                        JOIN MEDICAMENT m ON LOWER(TRIM(m.nom_medicament))=LOWER(TRIM(b.nom_medicament))
                        WHERE m.id_medicament=? AND m.quantite_disponible>0
                          AND b.statut IN ('NOUVELLE DEMANDE','RUPTURE DE STOCK')
                        """)) {
                    for (Integer idMedicament : quantites.keySet()) {
                        statement.setInt(1, idMedicament); statement.addBatch();
                    }
                    statement.executeBatch();
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE APPROVISIONNEMENT SET statut='Reçu' WHERE id_approvisionnement=? AND statut='En attente'")) {
                    statement.setInt(1, idApprovisionnement);
                    if (statement.executeUpdate() != 1) throw new IllegalStateException("L'etat de la commande a change.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    private void verifierMedicamentActif(Connection connection, int idMedicament) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT actif FROM MEDICAMENT WHERE id_medicament=? FOR UPDATE")) {
            statement.setInt(1, idMedicament);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) {
                    throw new IllegalArgumentException("Tous les medicaments de la commande doivent etre actifs.");
                }
            }
        }
    }

    private void verifierGestionnaire(Connection connection, int idUtilisateur, boolean verrouiller)
            throws SQLException {
        String sql = "SELECT u.actif,r.nom_role FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role "
                + "WHERE u.id_utilisateur=?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilisateur);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("actif")) throw new SecurityException("Un compte actif est necessaire.");
                Role role = Role.fromDatabase(result.getString("nom_role"));
                if (role != Role.ADMIN && role != Role.ASSISTANT_PHARMACIEN) {
                    throw new SecurityException("Les approvisionnements sont reserves a l'administrateur et a l'assistant pharmacien.");
                }
            }
        }
    }
}
