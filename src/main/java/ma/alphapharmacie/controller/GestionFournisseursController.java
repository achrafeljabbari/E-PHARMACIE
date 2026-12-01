package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionFournisseursService;
import ma.alphapharmacie.view.FournisseursView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;

public final class GestionFournisseursController {
    private final GestionFournisseursService service;
    private final FournisseursView vue;
    private final Utilisateur utilisateur;

    public GestionFournisseursController(GestionFournisseursService service,
                                         FournisseursView vue, Utilisateur utilisateur) {
        this.service = service; this.vue = vue; this.utilisateur = utilisateur;
    }

    public void charger(String filtre) {
        vue.setChargement(true);
        new SwingWorker<List<Fournisseur>, Void>() {
            @Override protected List<Fournisseur> doInBackground() throws SQLException {
                return service.lister(utilisateur, filtre, false);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherFournisseurs(get()); }
                catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void creer(String nom, String telephone, String email, String adresse) {
        executer("Fournisseur ajoute.", () -> service.creer(utilisateur, nom, telephone, email, adresse));
    }

    public void modifier(int id, String nom, String telephone, String email, String adresse) {
        executer("Fournisseur modifie.", () -> service.modifier(utilisateur, id, nom, telephone, email, adresse));
    }

    public void changerEtat(int id, boolean actif) {
        executer(actif ? "Fournisseur reactive." : "Fournisseur archive.",
                () -> service.changerEtat(utilisateur, id, actif));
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
        if (cause instanceof IllegalArgumentException || cause instanceof SecurityException) return cause.getMessage();
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    @FunctionalInterface private interface Operation { void run() throws Exception; }
}
