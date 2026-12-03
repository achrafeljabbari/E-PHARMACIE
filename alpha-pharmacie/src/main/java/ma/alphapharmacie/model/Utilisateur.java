package ma.alphapharmacie.model;

import java.time.LocalDateTime;

/** Donnees d'un utilisateur; l'empreinte n'est conservee que pendant l'authentification. */
public final class Utilisateur {
    private final int idUtilisateur;
    private final String nom;
    private final String prenom;
    private final String login;
    private final String telephone;
    private final String email;
    private final LocalDateTime dateCreation;
    private final boolean actif;
    private final Role role;
    private final String motDePasseHash;

    public Utilisateur(int idUtilisateur, String nom, String prenom, String login,
                       boolean actif, Role role, String motDePasseHash) {
        this(idUtilisateur, nom, prenom, login, null, null, null, actif, role, motDePasseHash);
    }

    public Utilisateur(int idUtilisateur, String nom, String prenom, String login,
                       String telephone, String email, LocalDateTime dateCreation,
                       boolean actif, Role role, String motDePasseHash) {
        this.idUtilisateur = idUtilisateur;
        this.nom = nom;
        this.prenom = prenom;
        this.login = login;
        this.telephone = telephone;
        this.email = email;
        this.dateCreation = dateCreation;
        this.actif = actif;
        this.role = role;
        this.motDePasseHash = motDePasseHash;
    }

    public int getIdUtilisateur() { return idUtilisateur; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getLogin() { return login; }
    public String getTelephone() { return telephone; }
    public String getEmail() { return email; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public boolean isActif() { return actif; }
    public Role getRole() { return role; }

    public String getMotDePasseHashPourVerification() {
        return motDePasseHash;
    }

    public Utilisateur sansEmpreinte() {
        return new Utilisateur(idUtilisateur, nom, prenom, login, telephone, email,
                dateCreation, actif, role, null);
    }

    @Override
    public String toString() {
        return "Utilisateur{id=" + idUtilisateur + ", login='" + login + "', role=" + role + "}";
    }
}
