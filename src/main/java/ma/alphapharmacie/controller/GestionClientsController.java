package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionClientsService;
import ma.alphapharmacie.view.ClientsView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;

public final class GestionClientsController {
    private final GestionClientsService service;
    private final ClientsView vue;
    private final Utilisateur utilisateur;

    public GestionClientsController(GestionClientsService service, ClientsView vue, Utilisateur utilisateur) {
        this.service = service; this.vue = vue; this.utilisateur = utilisateur;
    }

    public void charger(String filtre) {
        vue.setChargement(true);
        new SwingWorker<List<Client>, Void>() {
            @Override protected List<Client> doInBackground() throws SQLException { return service.lister(utilisateur, filtre); }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherClients(get()); } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void creer(String nom, String prenom, String telephone, String email, String adresse) {
        executer("Client ajoute.", () -> service.creer(utilisateur, nom, prenom, telephone, email, adresse));
    }

    public void modifier(int id, String nom, String prenom, String telephone, String email, String adresse) {
        executer("Fiche client modifiee.", () -> service.modifier(utilisateur, id, nom, prenom, telephone, email, adresse));
    }

    public void supprimer(int id) {
        executer("Client supprime.", () -> service.supprimer(utilisateur, id));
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
        Throwable cause = erreur; while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof IllegalArgumentException || cause instanceof SecurityException) return cause.getMessage();
        if (cause instanceof SQLException sql && (sql.getErrorCode() == 1451 || sql.getErrorCode() == 1452)) {
            return "Ce client est reference par une vente et ne peut pas etre supprime. La fiche reste conservee pour l'historique.";
        }
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    @FunctionalInterface private interface Operation { void run() throws Exception; }
}
