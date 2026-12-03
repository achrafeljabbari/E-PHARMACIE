package ma.alphapharmacie.model;

import java.math.BigDecimal;

public record PerformanceEmploye(int idUtilisateur, String nom, String role,
                                 long nombreVentes, BigDecimal chiffreAffaires,
                                 long clientsEnregistres) { }
