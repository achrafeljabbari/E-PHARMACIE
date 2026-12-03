package ma.alphapharmacie.model;

import java.util.Locale;

/** Profils applicatifs présents dans la table ROLE. */
public enum Role {
    ADMIN("Administrateur"),
    ASSISTANT_PHARMACIEN("Assistant pharmacien"),
    CAISSIER("Caissier");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }

    public static Role fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Le role de l'utilisateur est manquant.");
        }
        return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
