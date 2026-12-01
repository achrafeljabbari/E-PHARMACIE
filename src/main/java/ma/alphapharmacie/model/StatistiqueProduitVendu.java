package ma.alphapharmacie.model;

import java.math.BigDecimal;

public record StatistiqueProduitVendu(String medicament, String categories, long unites, BigDecimal chiffreAffaires) { }
