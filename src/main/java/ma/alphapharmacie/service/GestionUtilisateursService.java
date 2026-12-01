package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.UtilisateurDAO;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.PerformanceEmploye;
import ma.alphapharmacie.utils.PasswordHasher;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** Regles de gestion et controle des acces au module utilisateurs. */
public final class GestionUtilisateursService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final UtilisateurDAO utilisateurDAO;

    public GestionUtilisateursService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = utilisateurDAO;
    }

    public List<Utilisateur> rechercher(Utilisateur administrateur, String filtre) throws SQLException {
        exigerAdministrateur(administrateur);
        return utilisateurDAO.listerPourAdministrateur(administrateur.getIdUtilisateur(), filtre);
    }

    public PerformanceEmploye statistiques(Utilisateur administrateur, int idUtilisateur) throws SQLException {
        exigerAdministrateur(administrateur);
        return utilisateurDAO.statistiquesPourAdministrateur(administrateur.getIdUtilisateur(), idUtilisateur);
    }

    public void creer(Utilisateur administrateur, String nom, String prenom, String login,
                      String telephone, String email, Role role, char[] motDePasse) throws SQLException {
        exigerAdministrateur(administrateur);
        try {
            DonneesCompte donnees = valider(nom, prenom, login, telephone, email, role);
            validerMotDePasse(motDePasse, true);
            String hash = PasswordHasher.hash(motDePasse);
            utilisateurDAO.creer(administrateur.getIdUtilisateur(), donnees.nom(), donnees.prenom(),
                    donnees.login(), donnees.telephone(), donnees.email(), role, hash);
        } finally {
            effacer(motDePasse);
        }
    }

    public void modifier(Utilisateur administrateur, int idUtilisateur, String nom, String prenom,
                         String login, String telephone, String email, Role role,
                         char[] nouveauMotDePasse) throws SQLException {
        exigerAdministrateur(administrateur);
        try {
            DonneesCompte donnees = valider(nom, prenom, login, telephone, email, role);
            boolean changerMotDePasse = nouveauMotDePasse != null && nouveauMotDePasse.length > 0;
            if (changerMotDePasse) validerMotDePasse(nouveauMotDePasse, false);
            String hash = changerMotDePasse ? PasswordHasher.hash(nouveauMotDePasse) : null;
            utilisateurDAO.modifier(administrateur.getIdUtilisateur(), idUtilisateur,
                    donnees.nom(), donnees.prenom(), donnees.login(), donnees.telephone(),
                    donnees.email(), role, hash, changerMotDePasse);
        } finally {
            effacer(nouveauMotDePasse);
        }
    }

    public void changerEtat(Utilisateur administrateur, int idUtilisateur, boolean actif)
            throws SQLException {
        exigerAdministrateur(administrateur);
        utilisateurDAO.changerEtat(administrateur.getIdUtilisateur(), idUtilisateur, actif);
    }

    private DonneesCompte valider(String nom, String prenom, String login, String telephone,
                                  String email, Role role) {
        String nomNet = obligatoire(nom, "Le nom", 80);
        String prenomNet = obligatoire(prenom, "Le prenom", 80);
        String loginNet = obligatoire(login, "Le login", 60);
        String telephoneNet = obligatoire(telephone, "Le telephone", 20);
        String emailNet = optionnel(email, "L'adresse e-mail", 120);
        if (emailNet != null && !EMAIL.matcher(emailNet).matches()) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }
        if (role == null) throw new IllegalArgumentException("Selectionnez un role.");
        return new DonneesCompte(nomNet, prenomNet, loginNet, telephoneNet, emailNet);
    }

    private String obligatoire(String valeur, String champ, int longueurMax) {
        String resultat = valeur == null ? "" : valeur.trim();
        if (resultat.isEmpty()) throw new IllegalArgumentException(champ + " est obligatoire.");
        if (resultat.length() > longueurMax) {
            throw new IllegalArgumentException(champ + " ne peut pas depasser " + longueurMax + " caracteres.");
        }
        return resultat;
    }

    private String optionnel(String valeur, String champ, int longueurMax) {
        String resultat = valeur == null ? "" : valeur.trim();
        if (resultat.isEmpty()) return null;
        if (resultat.length() > longueurMax) {
            throw new IllegalArgumentException(champ + " ne peut pas depasser " + longueurMax + " caracteres.");
        }
        return resultat;
    }

    private void validerMotDePasse(char[] motDePasse, boolean requis) {
        if (motDePasse == null || (requis && motDePasse.length == 0)) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }
        if (motDePasse.length > 128) {
            throw new IllegalArgumentException("Le mot de passe ne peut pas depasser 128 caracteres.");
        }
        if (motDePasse.length < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caracteres.");
        }
    }

    private void exigerAdministrateur(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif() || utilisateur.getRole() != Role.ADMIN) {
            throw new SecurityException("La gestion des comptes est reservee a un administrateur actif.");
        }
    }

    private void effacer(char[] valeur) {
        if (valeur != null) Arrays.fill(valeur, '\0');
    }

    private record DonneesCompte(String nom, String prenom, String login,
                                 String telephone, String email) { }
}
