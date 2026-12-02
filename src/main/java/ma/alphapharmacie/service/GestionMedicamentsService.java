package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.dao.CategorieDAO;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TypeProduit;
import ma.alphapharmacie.model.Utilisateur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Validation et regles d'acces du catalogue de medicaments. */
public final class GestionMedicamentsService {
    private final MedicamentDAO medicamentDAO;

    public GestionMedicamentsService(MedicamentDAO medicamentDAO) {
        this.medicamentDAO = medicamentDAO;
    }

    public List<Medicament> rechercher(Utilisateur utilisateur, String filtre) throws SQLException {
        exigerUtilisateurActif(utilisateur);
        return medicamentDAO.rechercher(utilisateur.getIdUtilisateur(), filtre);
    }

    public void creer(Utilisateur utilisateur, String nom, String description, String prix,
                      String seuilMinimum, String dateExpiration, TypeProduit type) throws SQLException {
        creer(utilisateur, nom, description, prix, seuilMinimum, dateExpiration, type, null);
    }

    public void creer(Utilisateur utilisateur, String nom, String description, String prix,
                      String seuilMinimum, String dateExpiration, TypeProduit type, String categories) throws SQLException {
        creer(utilisateur, nom, description, prix, seuilMinimum, dateExpiration, type, categories, referenceAutomatique());
    }

    public void creer(Utilisateur utilisateur, String nom, String description, String prix,
                      String seuilMinimum, String dateExpiration, TypeProduit type, String categories,
                      String reference) throws SQLException {
        exigerGestionnaire(utilisateur);
        Donnees donnees = valider(nom, description, prix, seuilMinimum, dateExpiration, type, reference, true);
        medicamentDAO.creer(utilisateur.getIdUtilisateur(), donnees.nom(), donnees.reference(), donnees.description(),
                donnees.prix(), donnees.seuilMinimum(), donnees.expiration(), type,
                CategorieDAO.normaliserSaisie(categories));
    }

    public void modifier(Utilisateur utilisateur, int idMedicament, String nom, String description,
                         String prix, String seuilMinimum, String dateExpiration, TypeProduit type)
            throws SQLException {
        modifier(utilisateur, idMedicament, nom, description, prix, seuilMinimum, dateExpiration, type, null);
    }

    public void modifier(Utilisateur utilisateur, int idMedicament, String nom, String description,
                         String prix, String seuilMinimum, String dateExpiration, TypeProduit type,
                         String categories) throws SQLException {
        modifier(utilisateur, idMedicament, null, nom, description, prix, seuilMinimum, dateExpiration, type, categories);
    }

    public void modifier(Utilisateur utilisateur, int idMedicament, String reference, String nom, String description,
                         String prix, String seuilMinimum, String dateExpiration, TypeProduit type,
                         String categories) throws SQLException {
        exigerGestionnaire(utilisateur);
        Donnees donnees = valider(nom, description, prix, seuilMinimum, dateExpiration, type, reference, reference != null);
        medicamentDAO.modifier(utilisateur.getIdUtilisateur(), idMedicament, donnees.reference(), donnees.nom(),
                donnees.description(), donnees.prix(), donnees.seuilMinimum(), donnees.expiration(), type,
                CategorieDAO.normaliserSaisie(categories));
    }

    public void changerEtat(Utilisateur utilisateur, int idMedicament, boolean actif) throws SQLException {
        exigerGestionnaire(utilisateur);
        medicamentDAO.changerEtat(utilisateur.getIdUtilisateur(), idMedicament, actif);
    }

    private Donnees valider(String nom, String description, String prix, String seuil,
                            String expiration, TypeProduit type, String reference, boolean referenceObligatoire) {
        String nomNet = nom == null ? "" : nom.trim();
        if (nomNet.isEmpty()) throw new IllegalArgumentException("Le nom du medicament est obligatoire.");
        if (nomNet.length() > 150) throw new IllegalArgumentException("Le nom est limite a 150 caracteres.");

        String referenceNet = reference == null ? null : reference.trim().toUpperCase(java.util.Locale.ROOT);
        if (referenceObligatoire && (referenceNet == null || referenceNet.isBlank()))
            throw new IllegalArgumentException("La référence du médicament est obligatoire.");
        if (referenceNet != null && referenceNet.length() > 40)
            throw new IllegalArgumentException("La référence est limitée à 40 caractères.");

        String descriptionNet = description == null || description.isBlank() ? null : description.trim();
        if (descriptionNet != null && descriptionNet.length() > 10000) {
            throw new IllegalArgumentException("La description est trop longue (maximum 10 000 caracteres).");
        }
        BigDecimal prixNet;
        try {
            prixNet = new BigDecimal((prix == null ? "" : prix.trim()).replace(',', '.'))
                    .setScale(2, RoundingMode.UNNECESSARY);
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new IllegalArgumentException("Saisissez un prix valide avec au plus deux decimales.");
        }
        if (prixNet.signum() < 0 || prixNet.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Le prix doit etre compris entre 0 et 99 999 999,99.");
        }

        int seuilNet;
        try {
            seuilNet = Integer.parseInt(seuil == null ? "" : seuil.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Le seuil minimal doit etre un nombre entier.");
        }
        if (seuilNet < 0) throw new IllegalArgumentException("Le seuil minimal ne peut pas etre negatif.");

        LocalDate date = null;
        if (expiration != null && !expiration.isBlank()) {
            try {
                date = LocalDate.parse(expiration.trim());
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException("La date doit respecter le format AAAA-MM-JJ.");
            }
        }
        if (type == null) throw new IllegalArgumentException("Selectionnez un type de produit.");
        return new Donnees(nomNet, referenceNet, descriptionNet, prixNet, seuilNet,
                date == null ? null : Date.valueOf(date));
    }

    private static String referenceAutomatique() {
        return "MED-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    }

    private void exigerUtilisateurActif(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour consulter le catalogue.");
        }
    }

    private void exigerGestionnaire(Utilisateur utilisateur) {
        exigerUtilisateurActif(utilisateur);
        if (utilisateur.getRole() != Role.ADMIN && utilisateur.getRole() != Role.ASSISTANT_PHARMACIEN) {
            throw new SecurityException("La modification du catalogue est reservee a l'administrateur et a l'assistant pharmacien.");
        }
    }

    private record Donnees(String nom, String reference, String description, BigDecimal prix,
                           int seuilMinimum, Date expiration) { }
}
