package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.ApprovisionnementDAO;
import ma.alphapharmacie.dao.CategorieDAO;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

/** Regles de gestion des fournisseurs et des approvisionnements. */
public final class GestionApprovisionnementsService {
    private static final BigDecimal MONTANT_MAX = new BigDecimal("99999999.99");
    private final ApprovisionnementDAO approvisionnementDAO;
    private final FournisseurDAO fournisseurDAO;
    private final MedicamentDAO medicamentDAO;

    public GestionApprovisionnementsService(ApprovisionnementDAO approvisionnementDAO,
                                            FournisseurDAO fournisseurDAO,
                                            MedicamentDAO medicamentDAO) {
        this.approvisionnementDAO = approvisionnementDAO;
        this.fournisseurDAO = fournisseurDAO;
        this.medicamentDAO = medicamentDAO;
    }

    public List<Approvisionnement> lister(Utilisateur utilisateur, String filtre) throws SQLException {
        exigerGestionnaire(utilisateur);
        return approvisionnementDAO.lister(utilisateur.getIdUtilisateur(), filtre);
    }

    public List<Fournisseur> listerFournisseursActifs(Utilisateur utilisateur) throws SQLException {
        exigerGestionnaire(utilisateur);
        return fournisseurDAO.lister(utilisateur.getIdUtilisateur(), "", true);
    }

    public List<Medicament> listerMedicamentsActifs(Utilisateur utilisateur) throws SQLException {
        exigerGestionnaire(utilisateur);
        return medicamentDAO.rechercher(utilisateur.getIdUtilisateur(), "").stream()
                .filter(Medicament::actif).toList();
    }

    public List<Medicament> listerMedicamentsFournis(Utilisateur utilisateur, int idFournisseur) throws SQLException {
        exigerGestionnaire(utilisateur);
        if (idFournisseur <= 0) return List.of();
        return medicamentDAO.rechercherFournisPar(utilisateur.getIdUtilisateur(), idFournisseur);
    }

    public Optional<BigDecimal> dernierCoutUnitaire(Utilisateur utilisateur, int idFournisseur, int idMedicament)
            throws SQLException {
        exigerGestionnaire(utilisateur);
        if (idFournisseur <= 0 || idMedicament <= 0) return Optional.empty();
        return approvisionnementDAO.dernierCoutUnitaire(idFournisseur, idMedicament);
    }

    public List<LigneApprovisionnement> details(Utilisateur utilisateur, int idApprovisionnement)
            throws SQLException {
        exigerGestionnaire(utilisateur);
        return approvisionnementDAO.details(utilisateur.getIdUtilisateur(), idApprovisionnement);
    }

    public void creer(Utilisateur utilisateur, int idFournisseur,
                      List<LigneApprovisionnement> lignes) throws SQLException {
        exigerGestionnaire(utilisateur);
        if (idFournisseur <= 0) throw new IllegalArgumentException("Selectionnez un fournisseur actif.");
        if (lignes == null || lignes.isEmpty()) throw new IllegalArgumentException("Ajoutez au moins un medicament.");
        Set<String> medicaments = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (LigneApprovisionnement ligne : lignes) {
            if (ligne == null || ligne.quantite() <= 0 || ligne.nomMedicament() == null
                    || ligne.nomMedicament().isBlank()) {
                throw new IllegalArgumentException("Chaque ligne doit avoir un medicament et une quantite positive.");
            }
            String cle = ligne.idMedicament() > 0 ? "id:" + ligne.idMedicament()
                    : "nom:" + Normalizer.normalize(ligne.nomMedicament().trim(), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
            if (!medicaments.add(cle)) {
                throw new IllegalArgumentException("Un medicament ne peut apparaitre qu'une fois dans la commande.");
            }
            if (ligne.coutUnitaire() == null) {
                throw new IllegalArgumentException("Saisissez le cout unitaire de chaque ligne.");
            }
            BigDecimal cout;
            try {
                cout = ligne.coutUnitaire().setScale(2, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("Le cout unitaire accepte au plus deux decimales.");
            }
            if (cout.signum() < 0 || cout.compareTo(MONTANT_MAX) > 0) {
                throw new IllegalArgumentException("Le cout unitaire doit etre positif et tenir dans le format SQL.");
            }
            if (ligne.nouveauMedicament()) {
                if (ligne.referenceNouveau() == null || ligne.referenceNouveau().isBlank()
                        || ligne.referenceNouveau().trim().length() > 40) {
                    throw new IllegalArgumentException("Pour un nouveau médicament, la référence est obligatoire (40 caractères maximum).");
                }
                if (ligne.prixVenteNouveau() == null || ligne.typeNouveau() == null) {
                    throw new IllegalArgumentException("Pour un nouveau médicament, précise son prix de vente et son type.");
                }
                BigDecimal prixVente;
                try { prixVente = ligne.prixVenteNouveau().setScale(2, RoundingMode.UNNECESSARY); }
                catch (ArithmeticException exception) {
                    throw new IllegalArgumentException("Le prix de vente accepte au plus deux décimales.");
                }
                if (prixVente.signum() < 0 || prixVente.compareTo(MONTANT_MAX) > 0)
                    throw new IllegalArgumentException("Le prix de vente doit être compris entre 0 et 99 999 999,99 DH.");
                if (ligne.seuilMinimumNouveau() < 0)
                    throw new IllegalArgumentException("Le seuil minimal ne peut pas être négatif.");
            }
            total = total.add(cout.multiply(BigDecimal.valueOf(ligne.quantite())));
            if (total.compareTo(MONTANT_MAX) > 0) {
                throw new IllegalArgumentException("Le montant total depasse la limite autorisee par la base.");
            }
        }
        List<LigneApprovisionnement> normalisees = lignes.stream().map(ligne ->
                new LigneApprovisionnement(ligne.idMedicament(), ligne.nomMedicament(),
                        ligne.quantite(), ligne.coutUnitaire().setScale(2, RoundingMode.UNNECESSARY),
                        ligne.prixVenteNouveau() == null ? null : ligne.prixVenteNouveau().setScale(2, RoundingMode.UNNECESSARY),
                        ligne.seuilMinimumNouveau(), ligne.dateExpirationNouvelle(), ligne.typeNouveau(),
                        CategorieDAO.normaliserSaisie(ligne.categoriesNouvelles()),
                        ligne.referenceNouveau() == null ? null : ligne.referenceNouveau().trim().toUpperCase(Locale.ROOT)))
                .toList();
        approvisionnementDAO.creer(utilisateur.getIdUtilisateur(), idFournisseur, normalisees, total);
    }

    public void recevoir(Utilisateur utilisateur, int idApprovisionnement) throws SQLException {
        exigerGestionnaire(utilisateur);
        approvisionnementDAO.recevoir(utilisateur.getIdUtilisateur(), idApprovisionnement);
    }

    public void changerStatuts(Utilisateur utilisateur, Map<Integer, String> changements) throws SQLException {
        exigerGestionnaire(utilisateur);
        approvisionnementDAO.changerStatuts(utilisateur.getIdUtilisateur(), Map.copyOf(changements));
    }

    private void exigerGestionnaire(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()
                || (utilisateur.getRole() != Role.ADMIN && utilisateur.getRole() != Role.ASSISTANT_PHARMACIEN)) {
            throw new SecurityException("Cette fonction est reservee a l'administrateur et a l'assistant pharmacien.");
        }
    }
}
