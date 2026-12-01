package ma.alphapharmacie.model;

import java.time.LocalDateTime;

public record BesoinPharmacie(int id, String nomMedicament, String statut,
                              String demandePar, LocalDateTime dateDemande, int nombreDemandes) {
    public BesoinPharmacie(int id, String nomMedicament, String statut,
                           String demandePar, LocalDateTime dateDemande) {
        this(id, nomMedicament, statut, demandePar, dateDemande, 1);
    }
}
