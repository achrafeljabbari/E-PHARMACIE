package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.TypeProduit;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionMedicamentsService;
import ma.alphapharmacie.view.GestionMedicamentsView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;

/** Relie le catalogue Swing aux services en executant le JDBC en arriere-plan. */
public final class GestionMedicamentsController {
    private final GestionMedicamentsService service;
    private final GestionMedicamentsView vue;
    private final Utilisateur utilisateur;

    public GestionMedicamentsController(GestionMedicamentsService service,
                                        GestionMedicamentsView vue, Utilisateur utilisateur) {
        this.service = service;
        this.vue = vue;
        this.utilisateur = utilisateur;
    }

    public void charger(String filtre) {
        vue.setChargement(true);
        new SwingWorker<List<Medicament>, Void>() {
            @Override protected List<Medicament> doInBackground() throws SQLException {
                return service.rechercher(utilisateur, filtre);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    vue.afficherMedicaments(get());
                } catch (Exception exception) {
                    vue.afficherErreur(message(exception));
                }
            }
        }.execute();
    }

    public void creer(String nom, String description, String prix, String seuil,
                      String expiration, TypeProduit type) {
        executer("Medicament ajoute au catalogue. Le stock demarre a zero.",
                () -> service.creer(utilisateur, nom, description, prix, seuil, expiration, type));
    }

    public void modifier(int id, String nom, String description, String prix, String seuil,
                         String expiration, TypeProduit type) {
        executer("Fiche medicament modifiee. La quantite en stock est preservee.",
                () -> service.modifier(utilisateur, id, nom, description, prix, seuil, expiration, type));
    }

    public void changerEtat(int id, boolean actif) {
        executer(actif ? "Medicament reactif." : "Medicament archive du catalogue.",
                () -> service.changerEtat(utilisateur, id, actif));
    }

    private void executer(String succes, Operation operation) {
        vue.setChargement(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                operation.executer();
                return null;
            }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    get();
                    vue.afficherSucces(succes);
                    charger(vue.getRecherche());
                } catch (Exception exception) {
                    vue.afficherErreur(message(exception));
                }
            }
        }.execute();
    }

    private String message(Throwable erreur) {
        Throwable cause = erreur;
        while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                || cause instanceof SecurityException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("22")) {
            return "Une valeur saisie ne respecte pas le format attendu.";
        }
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    @FunctionalInterface
    private interface Operation { void executer() throws Exception; }
}
