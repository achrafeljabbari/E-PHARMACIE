package ma.alphapharmacie.model;

public enum TypeProduit {
    PHARMACIE("Pharmacie"),
    PARAPHARMACIE("Parapharmacie");

    private final String libelle;

    TypeProduit(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }

    @Override public String toString() { return libelle; }
}
