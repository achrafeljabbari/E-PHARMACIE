package ma.alphapharmacie.config;

import ma.alphapharmacie.dao.ApprovisionnementDAO;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TypeProduit;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionApprovisionnementsService;
import ma.alphapharmacie.service.GestionFournisseursService;
import ma.alphapharmacie.service.GestionMedicamentsService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Idempotent development seed. Run with --apply to add the ALPHA DEMO catalogue and received orders. */
public final class DemoDataSeeder {
    private static final String PREFIX = "DEMO-ALPHA · ";

    private DemoDataSeeder() { }

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || !"--apply".equals(args[0])) {
            System.out.println("Aucune donnée modifiée. Relance avec --apply pour ajouter le catalogue DEMO-ALPHA.");
            return;
        }
        Utilisateur admin = trouverAdministrateurActif();
        if (admin == null) {
            throw new IllegalStateException("Aucun ADMIN actif n'existe. Crée d'abord le compte administrateur dans l'application.");
        }

        GestionMedicamentsService medicamentService = new GestionMedicamentsService(new MedicamentDAO());
        GestionFournisseursService fournisseurService = new GestionFournisseursService(new FournisseurDAO());
        GestionApprovisionnementsService approService = new GestionApprovisionnementsService(
                new ApprovisionnementDAO(), new FournisseurDAO(), new MedicamentDAO());

        List<ProduitDemo> products = List.of(
                new ProduitDemo("Paracétamol 500 mg", "Article de démonstration pour les essais du catalogue.", "15.00", 8, TypeProduit.PHARMACIE),
                new ProduitDemo("Vitamine C 1000 mg", "Article de démonstration pour les essais du catalogue.", "42.00", 6, TypeProduit.PHARMACIE),
                new ProduitDemo("Sérum physiologique 500 ml", "Article de démonstration pour les essais du catalogue.", "24.00", 10, TypeProduit.PHARMACIE),
                new ProduitDemo("Gel hydroalcoolique 100 ml", "Article de démonstration pour les essais du catalogue.", "25.00", 5, TypeProduit.PARAPHARMACIE),
                new ProduitDemo("Compresses stériles x10", "Article de démonstration pour les essais du catalogue.", "35.00", 5, TypeProduit.PHARMACIE));
        List<FournisseurDemo> suppliers = List.of(
                new FournisseurDemo("Distribution Santé"),
                new FournisseurDemo("Médical Atlas"),
                new FournisseurDemo("Pharma Services"));

        for (ProduitDemo spec : products) ensureProduct(admin, medicamentService, spec);
        for (FournisseurDemo spec : suppliers) ensureSupplier(admin, fournisseurService, spec);

        Map<String, List<LigneDemo>> orders = Map.of(
                "Distribution Santé", List.of(
                        new LigneDemo("Paracétamol 500 mg", 30, "10.50"),
                        new LigneDemo("Vitamine C 1000 mg", 18, "28.00")),
                "Médical Atlas", List.of(
                        new LigneDemo("Sérum physiologique 500 ml", 4, "12.00"),
                        new LigneDemo("Gel hydroalcoolique 100 ml", 12, "14.00")),
                "Pharma Services", List.of(new LigneDemo("Compresses stériles x10", 10, "20.00")));

        int received = 0;
        for (FournisseurDemo supplier : suppliers) {
            Fournisseur fournisseur = findSupplier(admin, fournisseurService, supplier.name());
            List<LigneApprovisionnement> lines = new ArrayList<>();
            for (LigneDemo line : orders.get(supplier.name())) {
                Medicament product = findProduct(admin, medicamentService, line.product());
                lines.add(new LigneApprovisionnement(product.id(), product.nom(), line.quantity(), new BigDecimal(line.cost())));
            }
            if (ensureReceivedOrder(admin, approService, fournisseur, lines)) received++;
        }

        List<Medicament> demoProducts = medicamentService.rechercher(admin, PREFIX);
        List<Fournisseur> demoSuppliers = fournisseurService.lister(admin, PREFIX, false);
        List<Approvisionnement> demoOrders = approService.lister(admin, PREFIX);
        System.out.println("Données de démonstration prêtes dans alpha_pharmacie :");
        System.out.println("- Médicaments DEMO-ALPHA : " + demoProducts.size());
        System.out.println("- Fournisseurs DEMO-ALPHA : " + demoSuppliers.size());
        System.out.println("- Approvisionnements reçus au cours de cette exécution : " + received);
        System.out.println("- Approvisionnements DEMO-ALPHA au total : " + demoOrders.size());
        demoProducts.stream().sorted(Comparator.comparing(Medicament::nom)).forEach(product ->
                System.out.println("  Stock " + product.nom() + " : " + product.quantiteDisponible()
                        + " (seuil " + product.seuilMinimum() + ")"));
    }

    private static Utilisateur trouverAdministrateurActif() throws Exception {
        String sql = "SELECT u.id_utilisateur,u.nom,u.prenom,u.login FROM UTILISATEUR u "
                + "JOIN ROLE r ON r.id_role=u.id_role WHERE u.actif=TRUE AND r.nom_role='ADMIN' "
                + "ORDER BY u.id_utilisateur LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) return null;
            return new Utilisateur(rows.getInt("id_utilisateur"), rows.getString("nom"),
                    rows.getString("prenom"), rows.getString("login"), true, Role.ADMIN, null);
        }
    }

    private static void ensureProduct(Utilisateur admin, GestionMedicamentsService service, ProduitDemo spec)
            throws Exception {
        Medicament existing = findOptionalProduct(admin, service, spec.name());
        if (existing == null) {
            service.creer(admin, PREFIX + spec.name(), spec.description(), spec.price(),
                    Integer.toString(spec.minimum()), null, spec.type());
            System.out.println("Médicament ajouté : " + PREFIX + spec.name());
        } else {
            if (!existing.actif()) service.changerEtat(admin, existing.id(), true);
            System.out.println("Médicament déjà présent : " + PREFIX + spec.name());
        }
    }

    private static void ensureSupplier(Utilisateur admin, GestionFournisseursService service, FournisseurDemo spec)
            throws Exception {
        Fournisseur existing = findOptionalSupplier(admin, service, spec.name());
        if (existing == null) {
            service.creer(admin, PREFIX + spec.name(), null, null, null);
            System.out.println("Fournisseur ajouté : " + PREFIX + spec.name());
        } else {
            if (!existing.actif()) service.changerEtat(admin, existing.id(), true);
            System.out.println("Fournisseur déjà présent : " + PREFIX + spec.name());
        }
    }

    private static boolean ensureReceivedOrder(Utilisateur admin, GestionApprovisionnementsService service,
                                              Fournisseur supplier, List<LigneApprovisionnement> expected)
            throws Exception {
        for (Approvisionnement existing : service.lister(admin, "")) {
            if (existing.idFournisseur() != supplier.id()) continue;
            List<LigneApprovisionnement> details = service.details(admin, existing.id());
            if (!sameLines(details, expected)) continue;
            if ("En attente".equals(existing.statut())) {
                service.recevoir(admin, existing.id());
                System.out.println("Approvisionnement existant réceptionné : APP-" + existing.id());
                return true;
            }
            System.out.println("Approvisionnement déjà reçu : APP-" + existing.id());
            return false;
        }
        service.creer(admin, supplier.id(), expected);
        Approvisionnement created = service.lister(admin, "").stream()
                .filter(order -> order.idFournisseur() == supplier.id() && "En attente".equals(order.statut()))
                .filter(order -> {
                    try { return sameLines(service.details(admin, order.id()), expected); }
                    catch (Exception exception) { throw new RuntimeException(exception); }
                })
                .max(Comparator.comparingInt(Approvisionnement::id))
                .orElseThrow(() -> new IllegalStateException("L'approvisionnement créé est introuvable."));
        service.recevoir(admin, created.id());
        System.out.println("Approvisionnement créé et reçu : APP-" + created.id());
        return true;
    }

    private static boolean sameLines(List<LigneApprovisionnement> actual, List<LigneApprovisionnement> expected) {
        if (actual.size() != expected.size()) return false;
        for (LigneApprovisionnement target : expected) {
            boolean match = actual.stream().anyMatch(line -> line.idMedicament() == target.idMedicament()
                    && line.quantite() == target.quantite() && line.coutUnitaire().compareTo(target.coutUnitaire()) == 0);
            if (!match) return false;
        }
        return true;
    }

    private static Medicament findProduct(Utilisateur admin, GestionMedicamentsService service, String name)
            throws Exception {
        Medicament product = findOptionalProduct(admin, service, name);
        if (product == null) throw new IllegalStateException("Médicament DEMO absent : " + name);
        return product;
    }

    private static Medicament findOptionalProduct(Utilisateur admin, GestionMedicamentsService service, String name)
            throws Exception {
        String fullName = PREFIX + name;
        return service.rechercher(admin, fullName).stream().filter(item -> item.nom().equals(fullName)).findFirst().orElse(null);
    }

    private static Fournisseur findSupplier(Utilisateur admin, GestionFournisseursService service, String name)
            throws Exception {
        Fournisseur supplier = findOptionalSupplier(admin, service, name);
        if (supplier == null) throw new IllegalStateException("Fournisseur DEMO absent : " + name);
        return supplier;
    }

    private static Fournisseur findOptionalSupplier(Utilisateur admin, GestionFournisseursService service, String name)
            throws Exception {
        String fullName = PREFIX + name;
        return service.lister(admin, fullName, false).stream().filter(item -> item.nom().equals(fullName)).findFirst().orElse(null);
    }

    private record ProduitDemo(String name, String description, String price, int minimum, TypeProduit type) { }
    private record FournisseurDemo(String name) { }
    private record LigneDemo(String product, int quantity, String cost) { }
}
