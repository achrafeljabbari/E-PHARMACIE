package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.TableauBord;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.TableauBordService;
import ma.alphapharmacie.view.TableauBordView;

import javax.swing.SwingWorker;
import java.sql.SQLException;

public final class TableauBordController {
    private final TableauBordService service;
    private final TableauBordView vue;
    private final Utilisateur utilisateur;

    public TableauBordController(TableauBordService service, TableauBordView vue,
                                 Utilisateur utilisateur) {
        this.service = service; this.vue = vue; this.utilisateur = utilisateur;
    }

    public void actualiser() {
        vue.setChargement(true);
        new SwingWorker<TableauBord, Void>() {
            @Override protected TableauBord doInBackground() throws SQLException {
                return service.charger(utilisateur);
            }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficher(get()); }
                catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    private String message(Throwable erreur) {
        Throwable cause = erreur; while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof SecurityException) return cause.getMessage();
        return "Impossible de charger les indicateurs. Verifiez la connexion a MySQL.";
    }
}
