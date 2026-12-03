package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Vente(int id, LocalDateTime date, BigDecimal montantTotal, String statut,
                    Integer idClient, String nomClient, String loginUtilisateur, int nombreLignes,
                    String fournisseurs) {
    public Vente(int id, LocalDateTime date, BigDecimal montantTotal, String statut,
                 Integer idClient, String nomClient, String loginUtilisateur, int nombreLignes) {
        this(id, date, montantTotal, statut, idClient, nomClient, loginUtilisateur, nombreLignes, null);
    }
}
