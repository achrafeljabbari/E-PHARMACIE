package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.util.List;

public record TableauBord(long nombreMedicaments, long nombreClients,
                          long nombreFournisseurs, long nombreVentesValidees,
                          BigDecimal chiffreAffaires, long nombreStocksFaibles,
                          List<MedicamentStockFaible> medicamentsStockFaible,
                          long clientsEnregistresParUtilisateur,
                          List<PerformanceEmploye> performancesEmployes) {
    public TableauBord {
        medicamentsStockFaible = medicamentsStockFaible == null
                ? List.of() : List.copyOf(medicamentsStockFaible);
        performancesEmployes = performancesEmployes == null ? List.of() : List.copyOf(performancesEmployes);
    }
}
