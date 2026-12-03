package ma.alphapharmacie.model;

import java.time.LocalDateTime;

public record Client(int id, String nom, String prenom, String telephone,
                     String email, String adresse, LocalDateTime dateCreation,
                     Integer idUtilisateurCreateur, String loginCreateur,
                     java.math.BigDecimal totalDepense) {
    public boolean creePar(int idUtilisateur) {
        return idUtilisateurCreateur != null && idUtilisateurCreateur == idUtilisateur;
    }

    @Override public String toString() {
        return id + " - " + nom + (prenom == null || prenom.isBlank() ? "" : " " + prenom);
    }
}
