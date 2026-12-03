package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.BesoinPharmacieDAO;
import ma.alphapharmacie.model.BesoinPharmacie;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.ResultatDemandePharmacie;

import java.sql.SQLException;
import java.util.List;

public final class GestionBesoinsPharmacieService {
    private final BesoinPharmacieDAO dao;
    public GestionBesoinsPharmacieService(BesoinPharmacieDAO dao) { this.dao = dao; }

    public List<BesoinPharmacie> lister(Utilisateur utilisateur, String filtre) throws SQLException {
        actif(utilisateur); return dao.lister(utilisateur.getIdUtilisateur(), filtre);
    }

    public ResultatDemandePharmacie soumettre(Utilisateur utilisateur, String nom) throws SQLException {
        actif(utilisateur);
        String valeur = nom == null ? "" : nom.trim();
        if (valeur.isEmpty() || valeur.length() > 150) throw new IllegalArgumentException("Le nom du médicament est obligatoire (150 caractères maximum).");
        return dao.soumettre(utilisateur.getIdUtilisateur(), valeur);
    }

    public void modifier(Utilisateur utilisateur, int idDemande, String nom) throws SQLException {
        actif(utilisateur);
        String valeur = nom == null ? "" : nom.trim();
        if (idDemande <= 0 || valeur.isEmpty() || valeur.length() > 150) {
            throw new IllegalArgumentException("Le nom du médicament est obligatoire (150 caractères maximum).");
        }
        dao.modifier(utilisateur.getIdUtilisateur(), idDemande, valeur);
    }

    public void supprimer(Utilisateur utilisateur, int idDemande) throws SQLException {
        actif(utilisateur);
        if (idDemande <= 0) throw new IllegalArgumentException("Sélectionne une demande valide.");
        dao.supprimer(utilisateur.getIdUtilisateur(), idDemande);
    }

    public void incrementer(Utilisateur utilisateur, int idDemande) throws SQLException {
        actif(utilisateur);
        if (idDemande <= 0) throw new IllegalArgumentException("Sélectionne une demande valide.");
        dao.incrementer(utilisateur.getIdUtilisateur(), idDemande);
    }

    private void actif(Utilisateur u) {
        if (u == null || !u.isActif()) throw new SecurityException("Un compte actif est requis.");
    }
}
