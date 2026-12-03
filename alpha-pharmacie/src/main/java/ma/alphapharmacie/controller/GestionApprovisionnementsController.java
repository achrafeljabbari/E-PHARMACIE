package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionApprovisionnementsService;
import ma.alphapharmacie.view.GestionApprovisionnementsView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;

public final class GestionApprovisionnementsController {
    private final GestionApprovisionnementsService service;
    private final GestionApprovisionnementsView vue;
    private final Utilisateur utilisateur;

    public GestionApprovisionnementsController(GestionApprovisionnementsService service,
                                               GestionApprovisionnementsView vue,
                                               Utilisateur utilisateur) {
        this.service = service; this.vue = vue; this.utilisateur = utilisateur;
    }

    public void charger(String filtre) {
        vue.setChargement(true);
        new SwingWorker<List<Approvisionnement>, Void>() {
            @Override protected List<Approvisionnement> doInBackground() throws SQLException {
                return service.lister(utilisateur, filtre);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherApprovisionnements(get()); }
                catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void nouveau() {
        vue.setChargement(true);
        new SwingWorker<FormData, Void>() {
            @Override protected FormData doInBackground() throws SQLException {
                return new FormData(service.listerFournisseursActifs(utilisateur),
                        service.listerMedicamentsActifs(utilisateur));
            }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    FormData donnees = get();
                    if (donnees.fournisseurs().isEmpty()) {
                        vue.afficherInformation("Aucun fournisseur actif. Creez ou reactivez un fournisseur avant la commande.");
                    } else if (donnees.medicaments().isEmpty()) {
                        vue.afficherInformation("Aucun medicament actif dans le catalogue.");
                    } else {
                        vue.ouvrirFormulaire(donnees.fournisseurs(), donnees.medicaments());
                    }
                } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void details(int idApprovisionnement) {
        vue.setChargement(true);
        new SwingWorker<List<LigneApprovisionnement>, Void>() {
            @Override protected List<LigneApprovisionnement> doInBackground() throws SQLException {
                return service.details(utilisateur, idApprovisionnement);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherDetails(get()); }
                catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void creer(int fournisseur, List<LigneApprovisionnement> lignes) {
        executer("Approvisionnement cree en attente. Le stock sera augmente seulement a la reception.",
                () -> service.creer(utilisateur, fournisseur, lignes));
    }

    public void recevoir(int id) {
        executer("Reception enregistree et stock mis a jour.", () -> service.recevoir(utilisateur, id));
    }

    private void executer(String succes, Operation operation) {
        vue.setChargement(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception { operation.run(); return null; }
            @Override protected void done() {
                vue.setChargement(false);
                try { get(); vue.afficherSucces(succes); charger(vue.getRecherche()); }
                catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    private String message(Throwable erreur) {
        Throwable cause = erreur;
        while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                || cause instanceof SecurityException) return cause.getMessage();
        if (cause instanceof SQLException sql && "45000".equals(sql.getSQLState())) {
            return "La base a refuse la transition d'etat de l'approvisionnement.";
        }
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    private record FormData(List<Fournisseur> fournisseurs, List<Medicament> medicaments) { }
    @FunctionalInterface private interface Operation { void run() throws Exception; }
}
