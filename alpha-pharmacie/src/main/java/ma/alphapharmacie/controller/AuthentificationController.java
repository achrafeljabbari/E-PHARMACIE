package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.AuthentificationService;
import ma.alphapharmacie.view.LoginView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Consumer;

/** Execute l'authentification hors du fil graphique et met a jour l'ecran Swing. */
public final class AuthentificationController {
    private final AuthentificationService service;
    private final LoginView vue;

    public AuthentificationController(AuthentificationService service, LoginView vue) {
        this.service = service;
        this.vue = vue;
    }

    public void connecter(String login, char[] motDePasse) {
        vue.setChargement(true);
        new SwingWorker<Optional<Utilisateur>, Void>() {
            @Override
            protected Optional<Utilisateur> doInBackground() throws SQLException {
                return service.authentifier(login, motDePasse);
            }

            @Override
            protected void done() {
                vue.setChargement(false);
                try {
                    Optional<Utilisateur> resultat = get();
                    if (resultat.isPresent()) {
                        vue.afficherMenu(resultat.get());
                    } else {
                        vue.afficherErreur("Login ou mot de passe incorrect, ou compte inactif.");
                    }
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause != null) {
                        cause.printStackTrace(System.err);
                    } else {
                        exception.printStackTrace(System.err);
                    }
                    vue.afficherErreur("La connexion au serveur est impossible. Verifiez la base de donnees.");
                }
            }
        }.execute();
    }

    public void verifierInitialisation(Runnable comptesExistants,
                                       Runnable premiereInstallation,
                                       Consumer<String> erreur) {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return service.existeAuMoinsUnCompte();
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        comptesExistants.run();
                    } else {
                        premiereInstallation.run();
                    }
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause != null) {
                        cause.printStackTrace(System.err);
                    } else {
                        exception.printStackTrace(System.err);
                    }
                    erreur.accept("Impossible de lire les comptes. Verifiez la connexion a MySQL.");
                    comptesExistants.run();
                }
            }
        }.execute();
    }

    public void creerAdministrateurInitial(String nom, String prenom, String login,
                                           char[] motDePasse,
                                           Runnable succes,
                                           Consumer<String> erreur,
                                           Runnable fin) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                service.creerAdministrateurInitial(nom, prenom, login, motDePasse);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    succes.run();
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause != null) {
                        cause.printStackTrace(System.err);
                    } else {
                        exception.printStackTrace(System.err);
                    }
                    String message = cause instanceof IllegalArgumentException
                            ? cause.getMessage()
                            : "La creation a echoue. Verifiez les informations et la connexion a MySQL.";
                    erreur.accept(message);
                } finally {
                    fin.run();
                }
            }
        }.execute();
    }
}
