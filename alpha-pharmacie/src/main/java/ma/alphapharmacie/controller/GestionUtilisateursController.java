package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionUtilisateursService;
import ma.alphapharmacie.view.GestionUtilisateursView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Relie l'ecran d'administration aux operations JDBC hors du fil Swing. */
public final class GestionUtilisateursController {
    private final GestionUtilisateursService service;
    private final GestionUtilisateursView vue;

    public GestionUtilisateursController(GestionUtilisateursService service,
                                         GestionUtilisateursView vue) {
        this.service = service;
        this.vue = vue;
    }

    public void charger(String recherche) {
        vue.setChargement(true);
        new SwingWorker<List<Utilisateur>, Void>() {
            @Override protected List<Utilisateur> doInBackground() throws SQLException {
                return service.rechercher(vue.getAdministrateur(), recherche);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    vue.afficherUtilisateurs(get());
                } catch (Exception exception) {
                    vue.afficherErreur(message(exception));
                }
            }
        }.execute();
    }

    public void creer(String nom, String prenom, String login, String telephone,
                      String email, Role role, char[] motDePasse) {
        executer("Compte cree avec succes.", () -> service.creer(vue.getAdministrateur(),
                nom, prenom, login, telephone, email, role, motDePasse));
    }

    public void modifier(int idUtilisateur, String nom, String prenom, String login,
                         String telephone, String email, Role role, char[] motDePasse) {
        executer("Compte modifie avec succes.", () -> service.modifier(vue.getAdministrateur(),
                idUtilisateur, nom, prenom, login, telephone, email, role, motDePasse));
    }

    public void changerEtat(int idUtilisateur, boolean actif) {
        executer(actif ? "Compte reactive." : "Compte desactive.",
                () -> service.changerEtat(vue.getAdministrateur(), idUtilisateur, actif));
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
        while ((cause instanceof ExecutionException || cause.getCause() != null)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                || cause instanceof SecurityException) {
            return cause.getMessage();
        }
        if (cause instanceof SQLException sql && sql.getErrorCode() == 1062) {
            return "Ce login est deja utilise. Choisissez un autre login.";
        }
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    @FunctionalInterface
    private interface Operation { void executer() throws Exception; }
}
