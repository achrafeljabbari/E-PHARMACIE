package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LigneApprovisionnement(int idMedicament, String nomMedicament,
                                     int quantite, BigDecimal coutUnitaire,
                                     BigDecimal prixVenteNouveau, int seuilMinimumNouveau,
                                     LocalDate dateExpirationNouvelle, TypeProduit typeNouveau,
                                     String categoriesNouvelles, String referenceNouveau) {
    public LigneApprovisionnement(int idMedicament, String nomMedicament,
                                  int quantite, BigDecimal coutUnitaire,
                                  BigDecimal prixVenteNouveau, int seuilMinimumNouveau,
                                  LocalDate dateExpirationNouvelle, TypeProduit typeNouveau,
                                  String categoriesNouvelles) {
        this(idMedicament, nomMedicament, quantite, coutUnitaire, prixVenteNouveau, seuilMinimumNouveau,
                dateExpirationNouvelle, typeNouveau, categoriesNouvelles, null);
    }

    public LigneApprovisionnement(int idMedicament, String nomMedicament,
                                  int quantite, BigDecimal coutUnitaire) {
        this(idMedicament, nomMedicament, quantite, coutUnitaire, null, 0, null, null, null, null);
    }

    public boolean nouveauMedicament() { return idMedicament <= 0; }

    public BigDecimal sousTotal() {
        return coutUnitaire.multiply(BigDecimal.valueOf(quantite)).setScale(2);
    }
}
