package ma.alphapharmacie.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Approvisionnement(int id, LocalDateTime date, BigDecimal montantTotal,
                                String statut, int idFournisseur, String nomFournisseur,
                                String loginUtilisateur, int nombreLignes) { }
