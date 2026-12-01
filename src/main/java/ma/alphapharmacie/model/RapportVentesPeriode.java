package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RapportVentesPeriode(LocalDate debut, LocalDate fin, long ventesValidees,
                                  BigDecimal chiffreAffaires, List<Vente> activites,
                                  List<StatistiqueProduitVendu> meilleuresVentes,
                                  List<StatistiqueCategorieVente> categories) {
    public RapportVentesPeriode {
        activites = activites == null ? List.of() : List.copyOf(activites);
        meilleuresVentes = meilleuresVentes == null ? List.of() : List.copyOf(meilleuresVentes);
        categories = categories == null ? List.of() : List.copyOf(categories);
    }
}
