package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.dao.VenteDAO;
import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.model.VenteCreee;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;

public final class GestionVentesService {
    private final VenteDAO venteDAO;
    private final ClientDAO clientDAO;
    private final MedicamentDAO medicamentDAO;

    public GestionVentesService(VenteDAO venteDAO, ClientDAO clientDAO, MedicamentDAO medicamentDAO) {
        this.venteDAO = venteDAO; this.clientDAO = clientDAO; this.medicamentDAO = medicamentDAO;
    }

    public List<Vente> lister(Utilisateur utilisateur, String filtre) throws SQLException {
        exigerActif(utilisateur); return venteDAO.lister(utilisateur.getIdUtilisateur(), filtre);
    }

    public List<LigneVente> details(Utilisateur utilisateur, int idVente) throws SQLException {
        exigerActif(utilisateur); return venteDAO.details(utilisateur.getIdUtilisateur(), idVente);
    }

    public List<Client> listerClients(Utilisateur utilisateur) throws SQLException {
        exigerActif(utilisateur); return clientDAO.lister(utilisateur.getIdUtilisateur(), "");
    }

    public List<Medicament> listerMedicamentsDisponibles(Utilisateur utilisateur) throws SQLException {
        exigerActif(utilisateur);
        return medicamentDAO.rechercher(utilisateur.getIdUtilisateur(), "").stream()
                .filter(Medicament::actif).filter(m -> m.quantiteDisponible() > 0).toList();
    }

    public VenteCreee vendre(Utilisateur utilisateur, Integer idClient, List<LigneVente> lignes)
            throws SQLException {
        exigerActif(utilisateur);
        if (idClient != null && idClient <= 0) throw new IllegalArgumentException("Le client selectionne n'est pas valide.");
        if (lignes == null || lignes.isEmpty()) throw new IllegalArgumentException("Ajoutez au moins un produit a la vente.");
        Set<Integer> identifiants = new HashSet<>();
        for (LigneVente ligne : lignes) {
            if (ligne == null || ligne.idMedicament() <= 0 || ligne.quantite() <= 0) {
                throw new IllegalArgumentException("Chaque ligne doit avoir un produit et une quantite positive.");
            }
            if (!identifiants.add(ligne.idMedicament())) {
                throw new IllegalArgumentException("Un medicament ne peut apparaitre qu'une fois dans la vente.");
            }
        }
        List<LigneVente> normalisees = lignes.stream()
                .sorted(java.util.Comparator.comparingInt(LigneVente::idMedicament)).toList();
        return venteDAO.creerEtValider(utilisateur.getIdUtilisateur(), idClient, normalisees);
    }

    public void changerStatuts(Utilisateur utilisateur, Map<Integer, String> changements) throws SQLException {
        exigerActif(utilisateur);
        if (changements == null || changements.keySet().stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("La liste des ventes à modifier est invalide.");
        }
        venteDAO.changerStatuts(utilisateur.getIdUtilisateur(), Map.copyOf(changements));
    }

    private void exigerActif(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour cette operation.");
        }
    }
}
