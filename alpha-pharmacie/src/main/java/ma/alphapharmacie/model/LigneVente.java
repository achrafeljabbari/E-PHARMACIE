package ma.alphapharmacie.model;

import java.math.BigDecimal;

public record LigneVente(int idMedicament, String nomMedicament,
                         int quantite, BigDecimal prixUnitaire, String fournisseurs) {
    public LigneVente(int idMedicament, String nomMedicament, int quantite, BigDecimal prixUnitaire) {
        this(idMedicament, nomMedicament, quantite, prixUnitaire, null);
    }

    public BigDecimal sousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite)).setScale(2);
    }
}
