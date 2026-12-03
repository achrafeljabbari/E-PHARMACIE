package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.Utilisateur;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

public final class GestionClientsService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final ClientDAO dao;

    public GestionClientsService(ClientDAO dao) { this.dao = dao; }

    public List<Client> lister(Utilisateur utilisateur, String filtre) throws SQLException {
        exigerUtilisateurActif(utilisateur);
        return dao.lister(utilisateur.getIdUtilisateur(), filtre);
    }

    public void creer(Utilisateur utilisateur, String nom, String prenom, String telephone,
                      String email, String adresse) throws SQLException {
        exigerUtilisateurActif(utilisateur);
        Donnees d = valider(nom, prenom, telephone, email, adresse);
        dao.creer(utilisateur.getIdUtilisateur(), d.nom(), d.prenom(), d.telephone(), d.email(), d.adresse());
    }

    public void modifier(Utilisateur utilisateur, int id, String nom, String prenom,
                         String telephone, String email, String adresse) throws SQLException {
        exigerUtilisateurActif(utilisateur);
        Donnees d = valider(nom, prenom, telephone, email, adresse);
        dao.modifier(utilisateur.getIdUtilisateur(), id, d.nom(), d.prenom(), d.telephone(), d.email(), d.adresse());
    }

    public void supprimer(Utilisateur utilisateur, int id) throws SQLException {
        exigerUtilisateurActif(utilisateur);
        dao.supprimer(utilisateur.getIdUtilisateur(), id);
    }

    private Donnees valider(String nom, String prenom, String telephone, String email, String adresse) {
        String nomNet = obligatoire(nom, "Le nom", 80);
        String prenomNet = optionnel(prenom, "Le prenom", 80);
        String telephoneNet = optionnel(telephone, "Le telephone", 20);
        String emailNet = optionnel(email, "L'e-mail", 120);
        String adresseNet = optionnel(adresse, "L'adresse", 255);
        if (emailNet != null && !EMAIL.matcher(emailNet).matches()) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }
        return new Donnees(nomNet, prenomNet, telephoneNet, emailNet, adresseNet);
    }

    private String obligatoire(String texte, String champ, int limite) {
        String valeur = texte == null ? "" : texte.trim();
        if (valeur.isEmpty()) throw new IllegalArgumentException(champ + " est obligatoire.");
        if (valeur.length() > limite) throw new IllegalArgumentException(champ + " est limite a " + limite + " caracteres.");
        return valeur;
    }

    private String optionnel(String texte, String champ, int limite) {
        String valeur = texte == null ? "" : texte.trim();
        if (valeur.isEmpty()) return null;
        if (valeur.length() > limite) throw new IllegalArgumentException(champ + " est limite a " + limite + " caracteres.");
        return valeur;
    }

    private void exigerUtilisateurActif(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour gerer les clients.");
        }
    }

    private record Donnees(String nom, String prenom, String telephone, String email, String adresse) { }
}
