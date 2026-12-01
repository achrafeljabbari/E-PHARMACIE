package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.util.List;

public record FournisseurStatistiques(String nom, long nombreCommandes, long unitesRecues,
                                      BigDecimal montantAchete, List<String> medicamentsPrincipaux) {
    public FournisseurStatistiques {
        medicamentsPrincipaux = medicamentsPrincipaux == null ? List.of() : List.copyOf(medicamentsPrincipaux);
    }
}
