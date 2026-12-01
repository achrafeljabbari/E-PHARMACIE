package ma.alphapharmacie.controller;

import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.model.VenteCreee;
import ma.alphapharmacie.service.GestionVentesService;
import ma.alphapharmacie.view.VentesView;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;

public final class GestionVentesController {
    private final GestionVentesService service;
    private final VentesView vue;
    private final Utilisateur utilisateur;

    public GestionVentesController(GestionVentesService service, VentesView vue, Utilisateur utilisateur) {
        this.service = service; this.vue = vue; this.utilisateur = utilisateur;
    }

    public void charger(String filtre) {
        vue.setChargement(true);
        new SwingWorker<List<Vente>, Void>() {
            @Override protected List<Vente> doInBackground() throws SQLException { return service.lister(utilisateur, filtre); }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherVentes(get()); } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void nouvelleVente() {
        vue.setChargement(true);
        new SwingWorker<FormData, Void>() {
            @Override protected FormData doInBackground() throws SQLException {
                return new FormData(service.listerClients(utilisateur), service.listerMedicamentsDisponibles(utilisateur));
            }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    FormData data = get();
                    if (data.medicaments().isEmpty()) vue.afficherInformation("Aucun medicament actif n'a de stock disponible.");
                    else vue.ouvrirFormulaire(data.clients(), data.medicaments());
                } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void details(int id) {
        vue.setChargement(true);
        new SwingWorker<List<LigneVente>, Void>() {
            @Override protected List<LigneVente> doInBackground() throws SQLException { return service.details(utilisateur, id); }
            @Override protected void done() {
                vue.setChargement(false);
                try { vue.afficherDetails(get()); } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    public void vendre(Integer client, List<LigneVente> lignes) {
        vue.setChargement(true);
        new SwingWorker<VenteCreee, Void>() {
            @Override protected VenteCreee doInBackground() throws SQLException { return service.vendre(utilisateur, client, lignes); }
            @Override protected void done() {
                vue.setChargement(false);
                try {
                    VenteCreee resultat = get();
                    String montant = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"))
                            .format(resultat.montantTotal());
                    vue.afficherSucces("Vente #" + resultat.id() + " validee pour " + montant + ". Le stock a ete deduit.");
                    charger(vue.getRecherche());
                } catch (Exception exception) { vue.afficherErreur(message(exception)); }
            }
        }.execute();
    }

    private String message(Throwable erreur) {
        Throwable cause = erreur; while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                || cause instanceof SecurityException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("22")) return "Une valeur de la vente est hors limites.";
        return "Operation impossible. Verifiez la connexion a MySQL et reessayez.";
    }

    private record FormData(List<Client> clients, List<Medicament> medicaments) { }
}
