package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.FournisseurStatistiques;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

public final class GestionFournisseursService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final FournisseurDAO dao;

    public GestionFournisseursService(FournisseurDAO dao) { this.dao = dao; }

    public List<Fournisseur> lister(Utilisateur utilisateur, String filtre, boolean actifsSeulement)
            throws SQLException {
        exigerGestionnaire(utilisateur);
        return dao.lister(utilisateur.getIdUtilisateur(), filtre, actifsSeulement);
    }

    public FournisseurStatistiques statistiques(Utilisateur utilisateur, int idFournisseur) throws SQLException {
        exigerAdministrateur(utilisateur);
        return dao.statistiques(utilisateur.getIdUtilisateur(), idFournisseur);
    }

    public void creer(Utilisateur utilisateur, String nom, String telephone, String email, String adresse)
            throws SQLException {
        exigerAdministrateur(utilisateur);
        Donnees donnees = valider(nom, telephone, email, adresse);
        dao.creer(utilisateur.getIdUtilisateur(), donnees.nom(), donnees.telephone(),
                donnees.email(), donnees.adresse());
    }

    public void modifier(Utilisateur utilisateur, int id, String nom, String telephone,
                         String email, String adresse) throws SQLException {
        exigerAdministrateur(utilisateur);
        Donnees donnees = valider(nom, telephone, email, adresse);
        dao.modifier(utilisateur.getIdUtilisateur(), id, donnees.nom(), donnees.telephone(),
                donnees.email(), donnees.adresse());
    }

    public void changerEtat(Utilisateur utilisateur, int id, boolean actif) throws SQLException {
        exigerAdministrateur(utilisateur);
        dao.changerEtat(utilisateur.getIdUtilisateur(), id, actif);
    }

    private Donnees valider(String nom, String telephone, String email, String adresse) {
        String nomNet = obligatoire(nom, "Le nom du fournisseur", 120);
        String telephoneNet = obligatoire(telephone, "Le telephone", 20);
        String emailNet = obligatoire(email, "L'e-mail", 120);
        String adresseNet = obligatoire(adresse, "L'adresse", 255);
        if (emailNet != null && !EMAIL.matcher(emailNet).matches()) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }
        return new Donnees(nomNet, telephoneNet, emailNet, adresseNet);
    }

    private String obligatoire(String texte, String champ, int max) {
        String valeur = texte == null ? "" : texte.trim();
        if (valeur.isEmpty()) throw new IllegalArgumentException(champ + " est obligatoire.");
        if (valeur.length() > max) throw new IllegalArgumentException(champ + " est limite a " + max + " caracteres.");
        return valeur;
    }

    private String optionnel(String texte, String champ, int max) {
        String valeur = texte == null ? "" : texte.trim();
        if (valeur.isEmpty()) return null;
        if (valeur.length() > max) throw new IllegalArgumentException(champ + " est limite a " + max + " caracteres.");
        return valeur;
    }

    private void exigerGestionnaire(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()
                || (utilisateur.getRole() != Role.ADMIN && utilisateur.getRole() != Role.ASSISTANT_PHARMACIEN)) {
            throw new SecurityException("La gestion des fournisseurs est reservee a l'administrateur et a l'assistant pharmacien.");
        }
    }

    private void exigerAdministrateur(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif() || utilisateur.getRole() != Role.ADMIN) {
            throw new SecurityException("Seul un administrateur actif peut ajouter, modifier ou archiver un fournisseur.");
        }
    }

    private record Donnees(String nom, String telephone, String email, String adresse) { }
}
