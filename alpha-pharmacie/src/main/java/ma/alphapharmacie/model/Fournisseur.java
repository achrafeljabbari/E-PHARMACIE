package ma.alphapharmacie.model;

public record Fournisseur(int id, String nom, String telephone, String email,
                          String adresse, boolean actif) {
    @Override public String toString() { return nom; }
}
