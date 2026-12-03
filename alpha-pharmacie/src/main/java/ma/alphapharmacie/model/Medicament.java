package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Medicament(
        int id,
        String nom,
        String description,
        BigDecimal prixVente,
        int quantiteDisponible,
        int seuilMinimum,
        LocalDate dateExpiration,
        boolean actif,
        TypeProduit typeProduit,
        List<String> categories,
        String fournisseurs,
        String reference) {
    public Medicament {
        categories = categories == null ? List.of() : List.copyOf(categories);
    }

    public Medicament(int id, String nom, String description, BigDecimal prixVente,
                      int quantiteDisponible, int seuilMinimum, LocalDate dateExpiration,
                      boolean actif, TypeProduit typeProduit, List<String> categories) {
        this(id, nom, description, prixVente, quantiteDisponible, seuilMinimum,
                dateExpiration, actif, typeProduit, categories, null, null);
    }

    public Medicament(int id, String nom, String description, BigDecimal prixVente,
                      int quantiteDisponible, int seuilMinimum, LocalDate dateExpiration,
                      boolean actif, TypeProduit typeProduit, List<String> categories, String fournisseurs) {
        this(id, nom, description, prixVente, quantiteDisponible, seuilMinimum,
                dateExpiration, actif, typeProduit, categories, fournisseurs, null);
    }

    public boolean isStockFaible() {
        return quantiteDisponible < seuilMinimum;
    }

    @Override public String toString() { return id + " - " + nom; }
}
