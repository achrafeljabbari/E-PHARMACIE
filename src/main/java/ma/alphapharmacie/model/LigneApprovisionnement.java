package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LigneApprovisionnement(int idMedicament, String nomMedicament,
                                     int quantite, BigDecimal coutUnitaire,
                                     BigDecimal prixVenteNouveau, int seuilMinimumNouveau,
                                     LocalDate dateExpirationNouvelle, TypeProduit typeNouveau,
                                     String categoriesNouvelles) {
    public LigneApprovisionnement(int idMedicament, String nomMedicament,
                                  int quantite, BigDecimal coutUnitaire) {
        this(idMedicament, nomMedicament, quantite, coutUnitaire, null, 0, null, null, null);
    }

    public boolean nouveauMedicament() { return idMedicament <= 0; }

    public BigDecimal sousTotal() {
        return coutUnitaire.multiply(BigDecimal.valueOf(quantite)).setScale(2);
    }
}
