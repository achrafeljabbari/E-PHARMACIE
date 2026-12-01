package ma.alphapharmacie.dao;

import ma.alphapharmacie.config.DatabaseConnection;
import ma.alphapharmacie.model.RapportVentesPeriode;
import ma.alphapharmacie.model.StatistiqueCategorieVente;
import ma.alphapharmacie.model.StatistiqueProduitVendu;
import ma.alphapharmacie.model.Vente;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Historique et indicateurs de ventes consultables par période par l'administrateur. */
public final class RapportPeriodeDAO {
    public RapportVentesPeriode charger(int idUtilisateur, LocalDate debut, LocalDate fin) throws SQLException {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new IllegalArgumentException("Choisis une période valide : la date de fin doit suivre la date de début.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement auth = connection.prepareStatement("""
                    SELECT r.nom_role FROM UTILISATEUR u JOIN ROLE r ON r.id_role=u.id_role
                    WHERE u.id_utilisateur=? AND u.actif=TRUE
                    """)) {
                auth.setInt(1, idUtilisateur);
                try (ResultSet result = auth.executeQuery()) {
                    if (!result.next() || !"ADMIN".equalsIgnoreCase(result.getString(1)))
                        throw new SecurityException("Le rapport par période est réservé à l’administrateur.");
                }
            }

            long count;
            BigDecimal revenue;
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT COUNT(*) AS ventes, COALESCE(SUM(montant_total),0) AS chiffre
                    FROM VENTE
                    WHERE statut='Validée' AND date_vente>=? AND date_vente<?
                    """)) {
                setPeriod(statement, debut, fin);
                try (ResultSet result = statement.executeQuery()) {
                    result.next(); count = result.getLong("ventes"); revenue = result.getBigDecimal("chiffre");
                }
            }

            List<Vente> activites = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT v.id_vente, v.date_vente, v.montant_total, v.statut, v.id_client,
                           CONCAT_WS(' ', c.nom, NULLIF(c.prenom,'')) AS client, u.login,
                           COUNT(d.id_detail_vente) AS lignes
                    FROM VENTE v
                    LEFT JOIN CLIENT c ON c.id_client=v.id_client
                    JOIN UTILISATEUR u ON u.id_utilisateur=v.id_utilisateur
                    LEFT JOIN DETAIL_VENTE d ON d.id_vente=v.id_vente
                    WHERE v.date_vente>=? AND v.date_vente<?
                    GROUP BY v.id_vente,v.date_vente,v.montant_total,v.statut,v.id_client,c.nom,c.prenom,u.login
                    ORDER BY v.date_vente DESC,v.id_vente DESC
                    """)) {
                setPeriod(statement, debut, fin);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        Timestamp date = result.getTimestamp("date_vente");
                        int clientId = result.getInt("id_client"); Integer nullableClient = result.wasNull() ? null : clientId;
                        String client = result.getString("client");
                        activites.add(new Vente(result.getInt("id_vente"), date == null ? null : date.toLocalDateTime(),
                                result.getBigDecimal("montant_total"), result.getString("statut"), nullableClient,
                                client == null || client.isBlank() ? null : client, result.getString("login"),
                                result.getInt("lignes")));
                    }
                }
            }

            List<StatistiqueProduitVendu> produits = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT m.id_medicament,m.nom_medicament,
                           (SELECT GROUP_CONCAT(DISTINCT c.nom_categorie ORDER BY c.nom_categorie SEPARATOR ', ')
                            FROM CATEGORIE_MEDICAMENT cm JOIN CATEGORIE c ON c.id_categorie=cm.id_categorie
                            WHERE cm.id_medicament=m.id_medicament) AS categories,
                           SUM(d.quantite) AS unites,SUM(d.quantite*d.prix_unitaire) AS chiffre
                    FROM VENTE v JOIN DETAIL_VENTE d ON d.id_vente=v.id_vente
                    JOIN MEDICAMENT m ON m.id_medicament=d.id_medicament
                    WHERE v.statut='Validée' AND v.date_vente>=? AND v.date_vente<?
                    GROUP BY m.id_medicament,m.nom_medicament
                    ORDER BY unites DESC,chiffre DESC,m.nom_medicament LIMIT 10
                    """)) {
                setPeriod(statement, debut, fin);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) produits.add(new StatistiqueProduitVendu(result.getString("nom_medicament"),
                            result.getString("categories"), result.getLong("unites"), result.getBigDecimal("chiffre")));
                }
            }

            List<StatistiqueCategorieVente> categories = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT c.id_categorie,c.nom_categorie,SUM(d.quantite) AS unites,
                           SUM(d.quantite*d.prix_unitaire) AS chiffre
                    FROM VENTE v JOIN DETAIL_VENTE d ON d.id_vente=v.id_vente
                    JOIN CATEGORIE_MEDICAMENT cm ON cm.id_medicament=d.id_medicament
                    JOIN CATEGORIE c ON c.id_categorie=cm.id_categorie
                    WHERE v.statut='Validée' AND v.date_vente>=? AND v.date_vente<?
                    GROUP BY c.id_categorie,c.nom_categorie
                    ORDER BY unites DESC,chiffre DESC,c.nom_categorie
                    """)) {
                setPeriod(statement, debut, fin);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) categories.add(new StatistiqueCategorieVente(result.getString("nom_categorie"),
                            result.getLong("unites"), result.getBigDecimal("chiffre")));
                }
            }
            return new RapportVentesPeriode(debut, fin, count, revenue, activites, produits, categories);
        }
    }

    private void setPeriod(PreparedStatement statement, LocalDate debut, LocalDate fin) throws SQLException {
        statement.setTimestamp(1, Timestamp.valueOf(debut.atStartOfDay()));
        statement.setTimestamp(2, Timestamp.valueOf(fin.plusDays(1).atStartOfDay()));
    }
}
