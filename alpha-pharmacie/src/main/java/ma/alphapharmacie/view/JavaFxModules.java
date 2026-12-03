package ma.alphapharmacie.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.print.PrinterJob;
import javafx.util.Duration;
import ma.alphapharmacie.view.Icones;
import ma.alphapharmacie.view.JavaFxSingleDatePicker;
import ma.alphapharmacie.dao.ApprovisionnementDAO;
import ma.alphapharmacie.dao.BesoinPharmacieDAO;
import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.dao.CategorieDAO;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.dao.UtilisateurDAO;
import ma.alphapharmacie.dao.VenteDAO;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.BesoinPharmacie;
import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.FournisseurStatistiques;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.PerformanceEmploye;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TypeProduit;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.service.GestionApprovisionnementsService;
import ma.alphapharmacie.service.GestionBesoinsPharmacieService;
import ma.alphapharmacie.service.GestionClientsService;
import ma.alphapharmacie.service.GestionFournisseursService;
import ma.alphapharmacie.service.GestionMedicamentsService;
import ma.alphapharmacie.service.GestionUtilisateursService;
import ma.alphapharmacie.service.GestionVentesService;
import ma.alphapharmacie.utils.FacturePdf;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicLong;

/** JavaFX pages for business modules. They replace the center content; no module opens a JFrame. */
public final class JavaFxModules {
    private static final String CSS = JavaFxModules.class.getResource("/ma/alphapharmacie/view/luxe.css").toExternalForm();
    private final Utilisateur user;
    private final Stage owner;
    private final Runnable afterMutation;
    private final Consumer<String> notification;
    private final GestionMedicamentsService medicaments = new GestionMedicamentsService(new MedicamentDAO());
    private final GestionFournisseursService fournisseurs = new GestionFournisseursService(new FournisseurDAO());
    private final GestionApprovisionnementsService approvisionnements = new GestionApprovisionnementsService(
            new ApprovisionnementDAO(), new FournisseurDAO(), new MedicamentDAO());
    private final GestionClientsService clients = new GestionClientsService(new ClientDAO());
    private final GestionVentesService ventes = new GestionVentesService(
            new VenteDAO(), new ClientDAO(), new MedicamentDAO());
    private final GestionUtilisateursService utilisateurs = new GestionUtilisateursService(new UtilisateurDAO());
    private final GestionBesoinsPharmacieService besoins = new GestionBesoinsPharmacieService(new BesoinPharmacieDAO());
    private StackPane moduleLayer;
    private Node moduleHome;

    public JavaFxModules(Utilisateur user, Stage owner, Runnable afterMutation, Consumer<String> notification) {
        this.user = user;
        this.owner = owner;
        this.afterMutation = afterMutation;
        this.notification = notification;
    }

    public Node page(String id) {
        Node content = switch (id) {
            case "medicaments" -> pageMedicaments();
            case "fournisseurs" -> pageFournisseurs();
            case "approvisionnements" -> pageApprovisionnements();
            case "clients" -> pageClients();
            case "ventes", "nouvelle_vente" -> pageVentes(id.equals("nouvelle_vente"));
            case "utilisateurs" -> pageUtilisateurs();
            case "besoins" -> pageBesoinsCorrige();
            default -> information("Espace", "Cette fonction sera disponible dans une prochaine sous-étape.");
        };
        moduleHome = content;
        moduleLayer = new StackPane(content);
        moduleLayer.setMinHeight(650);
        return moduleLayer;
    }

    private Node pageMedicaments() {
        Label status = status();
        TextField search = searchField("Nom, référence, catégorie, type ou identifiant…");
        TableView<Medicament> table = table(
                column("ID", m -> m.id()),
                column("MÉDICAMENT", Medicament::nom),
                column("RÉFÉRENCE", m -> dash(m.reference())),
                column("FOURNISSEURS", m -> dash(m.fournisseurs())),
                column("CATÉGORIES", m -> m.categories().isEmpty() ? "—" : String.join(", ", m.categories())),
                column("TYPE", m -> m.typeProduit().getLibelle()),
                column("PRIX", m -> money(m.prixVente())),
                column("STOCK", m -> m.quantiteDisponible()),
                column("SEUIL", m -> m.seuilMinimum()),
                column("EXPIRATION", m -> m.dateExpiration() == null ? "—" : m.dateExpiration()),
                column("ÉTAT", m -> m.actif() ? "Actif" : "Archivé"));
        boolean manager = estGestionnaire();
        Button add = primaryAvecIcone("Ajouter un médicament", Icones.AJOUTER); add.setDisable(!manager);
        Button edit = secondary("Modifier"); edit.setDisable(!manager);
        Button state = secondary("Archiver / restaurer"); state.setDisable(!manager);
        Runnable[] load = {() -> { String query = search.getText(); background(() -> medicaments.rechercher(user, query), rows -> {
            table.getItems().setAll(rows); setStatus(status, rows.size() + " médicament(s) trouvé(s).", false);
        }, error -> erreur(status, error)); }};
        add.setOnAction(e -> background(CategorieDAO::lister,
                categories -> editerMedicament(null, load[0], status, categories), error -> erreur(status, error)));
        edit.setOnAction(e -> {
            Medicament selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) setStatus(status, "Sélectionne un médicament à modifier.", true);
            else background(CategorieDAO::lister,
                    categories -> editerMedicament(selected, load[0], status, categories), error -> erreur(status, error));
        });
        state.setOnAction(e -> {
            Medicament selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne un médicament.", true); return; }
            confirmer((selected.actif() ? "Archiver" : "Réactiver") + " « " + selected.nom() + " » ?", () ->
                    background(() -> { medicaments.changerEtat(user, selected.id(), !selected.actif()); return null; },
                            ignored -> { setStatus(status, "État du médicament mis à jour.", false); load[0].run(); afterMutation.run(); },
                            error -> erreur(status, error)));
        });
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        load[0].run();
        return modulePage("Médicaments et stocks", "Catalogue, prix de vente, quantités et seuils de réapprovisionnement.",
                new HBox(9, search, find, refresh), new HBox(9, add, edit, state), table, status);
    }

    private void editerMedicament(Medicament item, Runnable reload, Label status, List<String> categoriesExistantes) {
        Dialog<ButtonType> dialog = dialog(item == null ? "Nouveau médicament" : "Modifier le médicament");
        TextField name = input(item == null ? "" : item.nom());
        TextField reference = input(item == null ? referenceMedicamentAutomatique() : safe(item.reference()));
        TextArea description = new TextArea(item == null ? "" : safe(item.description()));
        description.setPrefRowCount(3); description.getStyleClass().add("lux-input");
        TextField price = input(item == null ? "" : item.prixVente().toPlainString());
        TextField threshold = input(item == null ? "" : Integer.toString(item.seuilMinimum()));
        JavaFxSingleDatePicker expiry = new JavaFxSingleDatePicker(item == null ? null : item.dateExpiration());
        ComboBox<TypeProduit> type = new ComboBox<>(); type.getItems().setAll(TypeProduit.values());
        type.setValue(item == null ? null : item.typeProduit()); type.getStyleClass().add("lux-input");
        TextField categories = input(item == null ? "" : String.join(", ", item.categories()));
        ListView<String> suggestions = new ListView<>();
        suggestions.getStyleClass().add("category-suggestions");
        suggestions.setMaxHeight(150);
        suggestions.setVisible(false); suggestions.setManaged(false);
        VBox categoryControl = new VBox(6, categories, suggestions);
        List<String> availableCategories = List.copyOf(categoriesExistantes);
        categories.textProperty().addListener((observable, oldValue, newValue) -> {
            String[] pieces = newValue.split(",", -1);
            String fragment = normaliserRecherche(pieces[pieces.length - 1].trim());
            List<String> matches = fragment.isBlank() ? availableCategories.stream().limit(7).toList()
                    : availableCategories.stream().filter(value -> normaliserRecherche(value).contains(fragment)).limit(7).toList();
            suggestions.getItems().setAll(matches);
            afficherSuggestions(suggestions, !matches.isEmpty());
        });
        suggestions.setOnMouseClicked(event -> {
            String choice = suggestions.getSelectionModel().getSelectedItem();
            if (choice == null) return;
            String text = categories.getText();
            int comma = text.lastIndexOf(',');
            String prefix = comma < 0 ? "" : text.substring(0, comma + 1) + " ";
            categories.setText(prefix + choice + ", ");
            categories.positionCaret(categories.getText().length());
            suggestions.setVisible(false); suggestions.setManaged(false); categories.requestFocus();
        });
        GridPane form = formGrid();
        rowFull(form, 0, "Nom", name);
        rowFull(form, 1, "Référence obligatoire", reference);
        rowFull(form, 2, "Description", description);
        rowFull(form, 3, "Prix (DH)", price);
        rowFull(form, 4, "Seuil", threshold);
        rowFull(form, 5, "Date d’expiration", expiry);
        rowFull(form, 6, "Type", type);
        rowFull(form, 7, "Catégories", categoryControl);
        Label categoryHint = muted("Sépare plusieurs catégories par une virgule, par exemple : Antalgique, Adulte.");
        form.add(categoryHint, 0, 8, 2, 1);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK ? button : null);
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        String nameValue = name.getText(), referenceValue = reference.getText(), descriptionValue = description.getText();
        String priceValue = price.getText(), thresholdValue = threshold.getText();
        String expiryValue = expiry.getValue() == null ? null : expiry.getValue().toString();
        String categoryValue = categories.getText();
        TypeProduit typeValue = type.getValue();
        background(() -> {
            if (item == null) medicaments.creer(user, nameValue, descriptionValue, priceValue, thresholdValue,
                    expiryValue, typeValue, categoryValue, referenceValue);
            else medicaments.modifier(user, item.id(), referenceValue, nameValue, descriptionValue, priceValue,
                    thresholdValue, expiryValue, typeValue, categoryValue);
            return null;
        }, ignored -> { setStatus(status, "Médicament enregistré.", false); reload.run(); afterMutation.run(); }, error -> erreur(status, error));
    }

    private Node pageFournisseurs() {
        Label status = status(); TextField search = searchField("Nom, e-mail ou téléphone…");
        TableView<Fournisseur> table = table(
                column("ID", Fournisseur::id), column("FOURNISSEUR", Fournisseur::nom),
                column("TÉLÉPHONE", f -> dash(f.telephone())), column("E-MAIL", f -> dash(f.email())),
                column("ADRESSE", f -> dash(f.adresse())), column("ÉTAT", f -> f.actif() ? "Actif" : "Archivé"));
        boolean administrator = user.getRole() == Role.ADMIN;
        if (administrator) table.getColumns().add(colonneBouton("STATISTIQUES", "Voir détails", fournisseur ->
                background(() -> fournisseurs.statistiques(user, fournisseur.id()), details ->
                        afficherStatistiquesFournisseur(fournisseur, details), error -> erreur(status, error))));
        Button add = primaryAvecIcone("Ajouter un fournisseur", Icones.AJOUTER);
        Button edit = secondary("Modifier");
        Button state = secondary("Archiver / restaurer");
        Runnable[] load = {() -> { String query = search.getText(); background(() -> fournisseurs.lister(user, query, false), rows -> {
            table.getItems().setAll(rows); setStatus(status, rows.size() + " fournisseur(s).", false);
        }, error -> erreur(status, error)); }};
        add.setOnAction(e -> editerFournisseur(null, load[0], status));
        edit.setOnAction(e -> {
            Fournisseur selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) setStatus(status, "Sélectionne un fournisseur à modifier.", true);
            else editerFournisseur(selected, load[0], status);
        });
        state.setOnAction(e -> {
            Fournisseur selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne un fournisseur.", true); return; }
            confirmer((selected.actif() ? "Archiver" : "Réactiver") + " « " + selected.nom() + " » ?", () ->
                    background(() -> { fournisseurs.changerEtat(user, selected.id(), !selected.actif()); return null; },
                            ignored -> { setStatus(status, "État du fournisseur mis à jour.", false); load[0].run(); afterMutation.run(); },
                            error -> erreur(status, error)));
        });
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        load[0].run();
        HBox actions = new HBox(9);
        if (administrator) actions.getChildren().addAll(add, edit, state);
        return modulePage("Fournisseurs", "Consulte les partenaires qui alimentent le stock.",
                new HBox(9, search, find, refresh), actions, table, status);
    }

    private void editerFournisseur(Fournisseur item, Runnable reload, Label status) {
        Dialog<ButtonType> dialog = dialog(item == null ? "Nouveau fournisseur" : "Modifier le fournisseur");
        TextField name = input(item == null ? "" : item.nom());
        TextField phone = input(item == null ? "" : safe(item.telephone()));
        TextField email = input(item == null ? "" : safe(item.email()));
        TextField address = input(item == null ? "" : safe(item.adresse()));
        GridPane form = formGrid(); row(form, 0, "Nom", name); row(form, 1, "Téléphone", phone);
        row(form, 2, "E-mail", email); row(form, 3, "Adresse", address);
        dialog.getDialogPane().setContent(form); dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        String nameValue = name.getText(), phoneValue = phone.getText();
        String emailValue = email.getText(), addressValue = address.getText();
        background(() -> {
            if (item == null) fournisseurs.creer(user, nameValue, phoneValue, emailValue, addressValue);
            else fournisseurs.modifier(user, item.id(), nameValue, phoneValue, emailValue, addressValue);
            return null;
        }, ignored -> { setStatus(status, "Fournisseur enregistré.", false); reload.run(); afterMutation.run(); }, error -> erreur(status, error));
    }

    private Node pageApprovisionnements() {
        Label status = status(); TextField search = searchField("Fournisseur, statut ou référence…");
        Map<Integer, String> pendingStatuses = new LinkedHashMap<>();
        TableView<Approvisionnement> table = table(
                column("RÉFÉRENCE", a -> "APP-" + a.id()),
                column("DATE", a -> a.date() == null ? "—" : a.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))),
                column("FOURNISSEUR", Approvisionnement::nomFournisseur),
                column("LIGNES", Approvisionnement::nombreLignes),
                column("MONTANT", a -> money(a.montantTotal())));
        boolean manager = estGestionnaire();
        Button add = primaryAvecIcone("Nouvel approvisionnement", Icones.AJOUTER); add.setDisable(!manager);
        Button receive = secondary("Confirmer la réception"); receive.setDisable(!manager);
        Button save = secondaryAvecIcone("Conserver", Icones.SAUVEGARDER);
        save.setVisible(false); save.setManaged(false); save.setDisable(!manager);
        TableColumn<Approvisionnement, String> statusColumn = new TableColumn<>();
        Label statusHeading = new Label("STATUT"); statusHeading.getStyleClass().add("table-heading");
        statusColumn.setGraphic(statusHeading);
        statusColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(
                pendingStatuses.getOrDefault(cell.getValue().id(), cell.getValue().statut())));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final ComboBox<String> editor = new ComboBox<>();
            private boolean configuring;
            {
                editor.getItems().setAll("En attente", "Annulée");
                editor.setMaxWidth(Double.MAX_VALUE);
                editor.setOnAction(event -> { if (!configuring && isEditing()) commitEdit(editor.getValue()); });
            }
            @Override public void startEdit() {
                if (isEmpty() || !manager || "Reçu".equals(getTableRow().getItem().statut())) return;
                super.startEdit(); configuring = true; editor.getSelectionModel().select(getItem()); configuring = false;
                setText(null); setGraphic(editor);
            }
            @Override public void cancelEdit() { super.cancelEdit(); setGraphic(null); setText(getItem()); }
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty) { setText(null); setGraphic(null); }
                else if (isEditing()) {
                    configuring = true; editor.getSelectionModel().select(value); configuring = false;
                    setText(null); setGraphic(editor);
                }
                else { setGraphic(null); setText(value); }
            }
        });
        statusColumn.setOnEditCommit(event -> {
            Approvisionnement order = event.getRowValue();
            if (event.getNewValue().equals(order.statut())) pendingStatuses.remove(order.id());
            else pendingStatuses.put(order.id(), event.getNewValue());
            table.refresh(); save.setVisible(!pendingStatuses.isEmpty()); save.setManaged(!pendingStatuses.isEmpty());
        });
        table.setEditable(true); table.getColumns().add(statusColumn);
        if (user.getRole() == Role.ADMIN) table.getColumns().add(colonneBouton("DÉTAILS", "Voir détails", order ->
                background(() -> approvisionnements.details(user, order.id()), lines ->
                        afficherDetailsAppro(order, lines), error -> erreur(status, error))));
        Runnable[] load = {() -> { String query = search.getText(); background(() -> approvisionnements.lister(user, query), rows -> {
            pendingStatuses.clear(); save.setVisible(false); save.setManaged(false);
            table.getItems().setAll(rows); setStatus(status, rows.size() + " approvisionnement(s).", false);
        }, error -> erreur(status, error)); }};
        save.setOnAction(event -> {
            Map<Integer, String> changes = Map.copyOf(pendingStatuses);
            background(() -> { approvisionnements.changerStatuts(user, changes); return null; }, ignored -> {
                pendingStatuses.clear(); save.setVisible(false); save.setManaged(false);
                setStatus(status, "Statuts des approvisionnements enregistrés.", false); load[0].run();
            }, error -> erreur(status, error));
        });
        add.setOnAction(e -> chargerOptionsAppro(add, status, load[0]));
        receive.setOnAction(e -> {
            Approvisionnement selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne un approvisionnement.", true); return; }
            if (!"En attente".equals(selected.statut())) { setStatus(status, "Seul un approvisionnement en attente peut être réceptionné.", true); return; }
            confirmer("Réceptionner APP-" + selected.id() + " ? Le stock sera augmenté une seule fois.", () ->
                    background(() -> { approvisionnements.recevoir(user, selected.id()); return null; },
                            ignored -> { setStatus(status, "Réception confirmée; le stock a été mis à jour.", false); load[0].run(); afterMutation.run(); },
                            error -> erreur(status, error)));
        });
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        load[0].run();
        return modulePage("Approvisionnements", "Crée les commandes, puis réceptionne-les pour mettre le stock à jour.",
                new HBox(9, search, find, refresh), new HBox(9, add, receive, save), table, status);
    }

    private void chargerOptionsAppro(Button add, Label status, Runnable reload) {
        add.setDisable(true);
        background(() -> new OptionsAppro(approvisionnements.listerFournisseursActifs(user)),
                options -> { add.setDisable(false); editerAppro(options, reload, status); },
                error -> { add.setDisable(false); erreur(status, error); });
    }

    private void editerAppro(OptionsAppro options, Runnable reload, Label status) {
        SelecteurRecherche<Fournisseur> supplier = new SelecteurRecherche<>("Rechercher un fournisseur…",
                options.fournisseurs(), Fournisseur::nom,
                f -> f.nom() + " " + safe(f.telephone()) + " " + safe(f.email()));
        VBox lineList = new VBox(10); lineList.getStyleClass().add("sale-lines");
        List<LigneSaisieAppro> rows = new ArrayList<>();
        AtomicLong supplierRequest = new AtomicLong();
        Label total = new Label("Total estimé : 0,00 DH"); total.getStyleClass().add("sale-total");
        Label hint = muted("Choisis un fournisseur, puis cherche dans le catalogue. Si le nom n’existe pas, crée sa fiche dans cette commande.");
        hint.setWrapText(true);
        Label formStatus = new Label(); formStatus.getStyleClass().add("form-feedback");
        formStatus.setVisible(false); formStatus.setManaged(false);
        formStatus.textProperty().addListener((obs, oldText, newText) -> {
            boolean visible = newText != null && !newText.isBlank();
            formStatus.setVisible(visible); formStatus.setManaged(visible);
        });
        Runnable refreshTotal = () -> {
            BigDecimal sum = BigDecimal.ZERO;
            for (LigneSaisieAppro row : rows) {
                Integer qty = quantiteValide(row.quantity.getText());
                BigDecimal price = decimalValide(row.cost.getText());
                if ((row.product.getValue() != null || row.newMedicineName != null) && qty != null && price != null)
                    sum = sum.add(price.multiply(BigDecimal.valueOf(qty)));
            }
            total.setText("Total estimé : " + money(sum));
        };
        Runnable[] addLine = new Runnable[1];
        Button addRow = primaryAvecIcone("Ajouter un médicament", Icones.AJOUTER);
        addRow.setOnAction(event -> addLine[0].run());
        HBox lineHeader = new HBox(10, sectionTitle("Médicaments de la commande"), growingRegion(), addRow);
        lineHeader.setAlignment(Pos.CENTER_LEFT);
        ScrollPane lineScroll = new ScrollPane(lineList);
        lineScroll.setFitToWidth(true); lineScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        lineScroll.setPrefViewportHeight(205); lineScroll.setMinHeight(130);
        lineScroll.getStyleClass().add("sale-lines-scroll");
        addLine[0] = () -> ajouterLigneAppro(rows, lineList, supplier, refreshTotal, addLine, formStatus);
        supplier.setOnChanged(selected -> {
            long request = supplierRequest.incrementAndGet();
            for (LigneSaisieAppro row : rows) { row.product.clear(); row.product.setOptions(List.of()); }
            if (selected == null) { refreshTotal.run(); return; }
            background(() -> approvisionnements.listerMedicamentsActifs(user), medicines -> {
                if (request != supplierRequest.get() || supplier.getValue() == null
                        || supplier.getValue().id() != selected.id()) return;
                rows.forEach(row -> row.product.setOptions(medicines));
                if (medicines.isEmpty()) setStatus(formStatus, "Le catalogue est vide. Tu peux créer une fiche médicament pendant la commande.", false);
            }, error -> erreur(formStatus, error));
        });
        addLine[0].run();
        VBox supplierCard = new VBox(7, champVente("Fournisseur", supplier.node()));
        supplierCard.getStyleClass().add("form-section-card"); supplierCard.setPadding(new Insets(16));
        Button back = boutonRetour("Retour aux approvisionnements");
        back.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        Button cancel = secondary("Annuler");
        cancel.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        Button save = primaryAvecIcone("Enregistrer l’approvisionnement", Icones.SAUVEGARDER);
        HBox actions = new HBox(10, growingRegion(), cancel, save);
        actions.setAlignment(Pos.CENTER_RIGHT);
        BorderPane form = new BorderPane();
        form.getStyleClass().addAll("sale-form", "approvisionnement-form");
        form.setPadding(new Insets(16));
        VBox header = new VBox(12, supplierCard, lineHeader, formStatus);
        form.setTop(header);
        form.setCenter(lineScroll);
        VBox bottom = new VBox(10, hint, total, actions);
        bottom.getStyleClass().add("form-bottom-actions");
        form.setBottom(bottom);
        BorderPane.setMargin(lineScroll, new Insets(8, 0, 12, 0));
        VBox page = new VBox(15, new HBox(12, back, sectionTitle("Nouvel approvisionnement")), form);
        page.getStyleClass().add("module-page"); page.setPadding(new Insets(8, 2, 24, 2));
        VBox.setVgrow(form, Priority.ALWAYS);
        moduleLayer.getChildren().setAll(page);

        save.setOnAction(event -> {
            Fournisseur selectedSupplier = supplier.getValue();
            if (selectedSupplier == null) {
                setStatus(formStatus, "Recherche puis sélectionne le fournisseur de cette commande.", true);
                supplier.node().requestFocus(); return;
            }
            List<LigneApprovisionnement> lines = new ArrayList<>();
            for (LigneSaisieAppro row : rows) {
                boolean newMedicine = row.newMedicineName != null;
                if (!newMedicine && row.product.getValue() == null
                        && (row.quantity.getText().isBlank() || "1".equals(row.quantity.getText().trim()))
                        && row.cost.getText().isBlank()) continue;
                Integer qty = quantiteValide(row.quantity.getText());
                BigDecimal cost = decimalValide(row.cost.getText());
                if ((!newMedicine && row.product.getValue() == null) || qty == null || cost == null) {
                    setStatus(formStatus, "Ligne " + row.number.getText()
                            + " : choisis ou crée le médicament, puis saisis une quantité entière positive et un coût valide.", true);
                    row.product.node().requestFocus(); return;
                }
                if (newMedicine) {
                    if (row.newReference == null || row.newReference.isBlank()
                            || row.newSalePrice == null || row.newType == null) {
                        setStatus(formStatus, "Ligne " + row.number.getText()
                                + " : complète la référence, le prix de vente et le type du nouveau médicament.", true); return;
                    }
                    lines.add(new LigneApprovisionnement(0, row.newMedicineName, qty, cost,
                            row.newSalePrice, row.newThreshold, row.newExpiry, row.newType, row.newCategories, row.newReference));
                } else {
                    Medicament medicine = row.product.getValue();
                    lines.add(new LigneApprovisionnement(medicine.id(), medicine.nom(), qty, cost));
                }
            }
            if (lines.isEmpty()) {
                setStatus(formStatus, "Ajoute au moins un médicament à la commande.", true); return;
            }
            save.setDisable(true);
            background(() -> { approvisionnements.creer(user, selectedSupplier.id(), lines); return null; },
                    ignored -> {
                        setStatus(status, "Approvisionnement créé. Confirme sa réception pour alimenter le stock.", false);
                        moduleLayer.getChildren().setAll(moduleHome); reload.run(); afterMutation.run();
                    }, error -> { save.setDisable(false); erreur(formStatus, error); });
        });
    }

    private void ajouterLigneAppro(List<LigneSaisieAppro> rows, VBox lineList,
                                    SelecteurRecherche<Fournisseur> supplier, Runnable refreshTotal,
                                    Runnable[] addLine, Label status) {
        int index = rows.size() + 1;
        Label number = new Label(String.format(java.util.Locale.ROOT, "%02d", index));
        number.getStyleClass().add("sale-line-number");
        SelecteurRecherche<Medicament> product = new SelecteurRecherche<>("Nom du médicament…", List.of(),
                m -> m.nom() + " · Stock : " + m.quantiteDisponible(), m -> m.nom() + " " + m.id());
        product.setEmptyMessage("Ce nom n’existe pas dans le catalogue. Tu peux créer une nouvelle fiche.");
        TextField quantity = input("1"); quantity.setPrefWidth(90); quantity.setMaxWidth(110);
        TextField cost = input(""); cost.setPrefWidth(120); cost.setMaxWidth(140);
        Button createNew = secondary("Créer la fiche");
        createNew.setVisible(false); createNew.setManaged(false);
        VBox medicineField = new VBox(6, product.node(), createNew);
        medicineField.setFillWidth(true);
        Button remove = secondary("×"); remove.getStyleClass().add("remove-sale-line");
        HBox rowView = new HBox(10, number, champVente("Médicament", medicineField),
                champVente("Quantité", quantity), champVente("Coût unitaire", cost), remove);
        rowView.setAlignment(Pos.TOP_LEFT); rowView.getStyleClass().add("sale-line");
        HBox.setHgrow(rowView.getChildren().get(1), Priority.ALWAYS);
        LigneSaisieAppro row = new LigneSaisieAppro(number, product, quantity, cost, remove);
        rows.add(row); lineList.getChildren().add(rowView);
        remove.setDisable(rows.size() == 1);
        product.setOnSearchTextChanged(text -> {
            boolean canCreate = supplier.getValue() != null && text != null && !text.isBlank()
                    && product.getValue() == null && !product.hasSuggestions();
            createNew.setVisible(canCreate); createNew.setManaged(canCreate);
        });
        createNew.setOnAction(event -> {
            if (supplier.getValue() == null) { notification.accept("Sélectionne d’abord le fournisseur de cette commande."); return; }
            String name = product.getSearchText().trim();
            if (name.isBlank()) { notification.accept("Saisis le nom du nouveau médicament."); return; }
            Dialog<ButtonType> formDialog = dialog("Créer une fiche médicament");
            TextField reference = input(referenceMedicamentAutomatique());
            TextField salePrice = input("");
            TextField threshold = input("5");
            TextField categories = input("");
            DatePicker expiry = new DatePicker(); expiry.getStyleClass().addAll("lux-input", "lux-date-picker");
            ComboBox<TypeProduit> type = new ComboBox<>(); type.getItems().setAll(TypeProduit.values());
            type.setValue(TypeProduit.PHARMACIE); type.getStyleClass().add("lux-input");
            GridPane fields = formGrid();
            rowFull(fields, 0, "Nom", input(name));
            rowFull(fields, 1, "Référence obligatoire", reference);
            rowFull(fields, 2, "Prix de vente (DH)", salePrice);
            rowFull(fields, 3, "Expiration (facultative)", expiry);
            rowFull(fields, 4, "Type", type);
            rowFull(fields, 5, "Seuil minimum", threshold);
            rowFull(fields, 6, "Catégories", categories);
            Label categoryHint = muted("Une ou plusieurs catégories, séparées par des virgules.");
            fields.add(categoryHint, 0, 7, 2, 1);
            Label explanation = muted("Cette fiche et la commande seront enregistrées ensemble. Le stock sera ajouté à la réception.");
            explanation.setWrapText(true); fields.add(explanation, 0, 8, 2, 1);
            ScrollPane formScroll = new ScrollPane(fields); formScroll.setFitToWidth(true); formScroll.setPrefViewportHeight(520);
            formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            formDialog.getDialogPane().setContent(formScroll); formDialog.getDialogPane().setMinWidth(650);
            formDialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
            if (formDialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
            BigDecimal parsedSalePrice = decimalValide(salePrice.getText());
            Integer parsedThreshold = quantiteValide(threshold.getText());
            if (reference.getText().isBlank() || parsedSalePrice == null || parsedThreshold == null || type.getValue() == null) {
                notification.accept("Nouvelle fiche : renseigne une référence, un prix de vente valide, un seuil et un type."); return;
            }
            if (rows.stream().anyMatch(other -> other != row &&
                    (other.newMedicineName != null && other.newMedicineName.equalsIgnoreCase(name)))) {
                notification.accept("Ce médicament est déjà présent dans une autre ligne."); return;
            }
            product.clear();
            row.newMedicineName = name; row.newReference = reference.getText().trim();
            row.newSalePrice = parsedSalePrice; row.newThreshold = parsedThreshold;
            row.newExpiry = expiry.getValue(); row.newType = type.getValue(); row.newCategories = categories.getText();
            createNew.setText("Nouvelle fiche : " + name);
            createNew.setDisable(true);
            createNew.setVisible(true); createNew.setManaged(true);
            refreshTotal.run();
            if (rows.get(rows.size() - 1) == row) addLine[0].run();
        });
        AtomicLong costRequest = new AtomicLong();
        Runnable fillCost = () -> {
            long request = costRequest.incrementAndGet();
            Fournisseur selectedSupplier = supplier.getValue(); Medicament selected = product.getValue();
            if (selectedSupplier == null || selected == null) { cost.clear(); refreshTotal.run(); return; }
            cost.clear();
            background(() -> approvisionnements.dernierCoutUnitaire(user, selectedSupplier.id(), selected.id()), previous -> {
                if (request == costRequest.get() && previous.isPresent()) cost.setText(previous.get().toPlainString());
                refreshTotal.run();
            }, error -> { if (request == costRequest.get()) erreur(status, error); });
        };
        product.setOnChanged(selected -> {
            row.newMedicineName = null; row.newSalePrice = null; row.newType = null;
            createNew.setText("Créer la fiche"); createNew.setDisable(false);
            createNew.setVisible(false); createNew.setManaged(false);
            if (selected != null && rows.stream().anyMatch(other -> other != row && other.product.getValue() != null
                    && other.product.getValue().id() == selected.id())) {
                notification.accept("Ce médicament est déjà sur une ligne de cet approvisionnement.");
                product.clear(); return;
            }
            fillCost.run();
            if (selected != null && rows.get(rows.size() - 1) == row) addLine[0].run();
        });
        quantity.textProperty().addListener((obs, oldText, newText) -> refreshTotal.run());
        cost.textProperty().addListener((obs, oldText, newText) -> refreshTotal.run());
        remove.setOnAction(event -> {
            rows.remove(row); lineList.getChildren().remove(rowView);
            for (int i = 0; i < rows.size(); i++) rows.get(i).number.setText(String.format(java.util.Locale.ROOT, "%02d", i + 1));
            rows.get(0).remove.setDisable(rows.size() == 1); refreshTotal.run();
        });
    }

    private Node pageClients() {
        Label status = status(); TextField search = searchField("Nom, téléphone ou e-mail…");
        boolean administrator = user.getRole() == Role.ADMIN;
        TableView<Client> table = table(column("ID", Client::id), column("NOM", Client::nom),
                column("PRÉNOM", c -> dash(c.prenom())), column("TÉLÉPHONE", c -> dash(c.telephone())),
                column("E-MAIL", c -> dash(c.email())), column("TOTAL ACHATS", c -> money(c.totalDepense())),
                column("ADRESSE", c -> dash(c.adresse())),
                column("INSCRIPTION", c -> c.dateCreation() == null ? "—" : c.dateCreation().toLocalDate()));
        if (administrator) table.getColumns().add(creerColonne(column("ENREGISTRÉ PAR", (Client c) -> dash(c.loginCreateur()))));
        Button add = primaryAvecIcone("Ajouter un client", Icones.AJOUTER); Button edit = secondary("Modifier");
        edit.setVisible(false); edit.setManaged(false);
        Runnable[] load = {() -> { String query = search.getText(); background(() -> clients.lister(user, query), rows -> {
            table.getItems().setAll(rows); setStatus(status, rows.size() + " client(s).", false);
        }, error -> erreur(status, error)); }};
        add.setOnAction(e -> editerClient(null, load[0], status));
        Runnable[] synchroniserModification = {() -> {
            Client selected = table.getSelectionModel().getSelectedItem();
            boolean allowed = selected != null && (administrator || selected.creePar(user.getIdUtilisateur()));
            edit.setVisible(allowed); edit.setManaged(allowed);
        }};
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> synchroniserModification[0].run());
        edit.setOnAction(e -> { Client selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) setStatus(status, "Sélectionne un client.", true); else editerClient(selected, load[0], status); });
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        load[0].run();
        return modulePage("Clients", "Retrouve et mets à jour les fiches client.",
                new HBox(9, search, find, refresh), new HBox(9, add, edit), table, status);
    }

    private void editerClient(Client item, Runnable reload, Label status) {
        Dialog<ButtonType> dialog = dialog(item == null ? "Nouveau client" : "Modifier le client");
        TextField last = input(item == null ? "" : item.nom());
        TextField first = input(item == null ? "" : safe(item.prenom()));
        TextField phone = input(item == null ? "" : safe(item.telephone()));
        TextField email = input(item == null ? "" : safe(item.email()));
        TextField address = input(item == null ? "" : safe(item.adresse()));
        GridPane form = formGrid(); row(form, 0, "Nom", last); row(form, 1, "Prénom", first);
        row(form, 2, "Téléphone", phone); row(form, 3, "E-mail", email); rowFull(form, 2, "Adresse", address);
        dialog.getDialogPane().setContent(form); dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        String lastValue = last.getText(), firstValue = first.getText(), phoneValue = phone.getText();
        String emailValue = email.getText(), addressValue = address.getText();
        background(() -> { if (item == null) clients.creer(user, lastValue, firstValue, phoneValue, emailValue, addressValue);
            else clients.modifier(user, item.id(), lastValue, firstValue, phoneValue, emailValue, addressValue); return null; },
                ignored -> { setStatus(status, "Fiche client enregistrée.", false); reload.run(); }, error -> erreur(status, error));
    }

    private Node pageVentes(boolean openNew) {
        Label status = status(); TextField search = searchField("Référence, client ou date…");
        TableView<Vente> table = table(column("RÉFÉRENCE", v -> "VTE-" + v.id()),
                column("DATE", v -> v.date() == null ? "—" : v.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))),
                column("CLIENT", v -> dash(v.nomClient())), column("LIGNES", Vente::nombreLignes),
                column("TOTAL", v -> money(v.montantTotal())));
        Map<Integer, String> pendingStatuses = new LinkedHashMap<>();
        Runnable[] loadRefresher = {() -> { }};
        Button save = secondaryAvecIcone("Conserver", Icones.SAUVEGARDER);
        save.setVisible(false); save.setManaged(false);
        save.setOnAction(event -> {
            Map<Integer, String> changes = Map.copyOf(pendingStatuses);
            background(() -> { ventes.changerStatuts(user, changes); return null; }, ignored -> {
                pendingStatuses.clear(); save.setVisible(false); save.setManaged(false);
                setStatus(status, "Statuts des ventes enregistrés; le stock a été ajusté.", false);
                loadRefresher[0].run(); afterMutation.run();
            }, error -> erreur(status, error));
        });
        TableColumn<Vente, String> statusColumn = new TableColumn<>();
        Label statusHeading = new Label("STATUT"); statusHeading.getStyleClass().add("table-heading");
        statusColumn.setGraphic(statusHeading);
        statusColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(
                afficherStatutVente(pendingStatuses.getOrDefault(cell.getValue().id(), cell.getValue().statut()))));
        statusColumn.setPrefWidth(174); statusColumn.setMinWidth(170); statusColumn.setMaxWidth(180);
        statusColumn.setEditable(false);
        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final ComboBox<String> selector = new ComboBox<>();
            private boolean settingValue;
            {
                selector.getItems().setAll("Validée", "En attente", "Annulée");
                selector.getStyleClass().add("sale-status-select");
                selector.setPrefSize(158, 36); selector.setMinSize(154, 36); selector.setMaxSize(164, 36);
                selector.setButtonCell(new ListCell<>() {
                    { getStyleClass().add("sale-status-value"); }
                    @Override protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty ? null : item);
                    }
                });
                selector.setOnAction(event -> {
                    if (settingValue || getTableRow() == null || getTableRow().getItem() == null) return;
                    Vente sale = getTableRow().getItem();
                    String persisted = "En attente".equals(selector.getValue()) ? "En cours" : selector.getValue();
                    if (persisted.equals(sale.statut())) pendingStatuses.remove(sale.id());
                    else pendingStatuses.put(sale.id(), persisted);
                    save.setVisible(!pendingStatuses.isEmpty());
                    save.setManaged(!pendingStatuses.isEmpty());
                });
            }
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) { setGraphic(null); setText(null); return; }
                settingValue = true;
                selector.getSelectionModel().select(value);
                settingValue = false;
                setText(null);
                setGraphic(selector);
            }
        });
        table.setEditable(true); table.getColumns().add(statusColumn);
        if (user.getRole() == Role.ADMIN) {
            table.getColumns().add(creerColonne(column("VALIDÉE PAR", Vente::loginUtilisateur)));
        }
        Button add = primaryAvecIcone("Nouvelle vente", Icones.NOUVELLE_VENTE);
        Button print = secondaryAvecIcone("Imprimer la facture", Icones.IMPRIMER);
        Button download = secondaryAvecIcone("Télécharger la facture PDF", Icones.TELECHARGER);
        print.setOnAction(e -> {
            Vente selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne une vente à imprimer.", true); return; }
            background(() -> ventes.details(user, selected.id()), lines -> imprimerFacture(selected, lines, status),
                    error -> erreur(status, error));
        });
        download.setOnAction(e -> {
            Vente selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne une vente à télécharger.", true); return; }
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Télécharger la facture VTE-" + selected.id());
            chooser.setInitialFileName("Facture_VTE-" + selected.id() + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Document PDF", "*.pdf"));
            java.io.File invoiceFolder = new java.io.File("C:\\Users\\eljab\\OneDrive\\Desktop\\invoices");
            if (!invoiceFolder.isDirectory()) invoiceFolder.mkdirs();
            if (invoiceFolder.isDirectory()) chooser.setInitialDirectory(invoiceFolder);
            java.io.File destination = chooser.showSaveDialog(owner);
            if (destination == null) return;
            background(() -> ventes.details(user, selected.id()), lines -> {
                try {
                    FacturePdf.enregistrer(destination.toPath(), selected, lines);
                    setStatus(status, "Facture PDF enregistrée : " + destination.getName(), false);
                } catch (java.io.IOException exception) { erreur(status, exception); }
            }, error -> erreur(status, error));
        });
        Runnable[] load = {() -> { String query = search.getText(); background(() -> ventes.lister(user, query), rows -> {
            table.getItems().setAll(rows); setStatus(status, rows.size() + " vente(s) dans l’historique.", false);
        }, error -> erreur(status, error)); }};
        loadRefresher[0] = load[0];
        add.setOnAction(e -> chargerOptionsVente(add, status, load[0]));
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        load[0].run();
        if (openNew) javafx.application.Platform.runLater(() -> chargerOptionsVente(add, status, load[0]));
        return modulePage("Ventes", "Historique des ventes validées et création d’une vente avec contrôle de stock.",
                new HBox(9, search, find, refresh), new HBox(9, add, print, download, save), table, status);
    }

    private void chargerOptionsVente(Button add, Label status, Runnable reload) {
        add.setDisable(true);
        background(() -> new OptionsVente(ventes.listerClients(user), ventes.listerMedicamentsDisponibles(user)),
                options -> { add.setDisable(false); editerVente(options, reload, status); },
                error -> { add.setDisable(false); erreur(status, error); });
    }

    private void editerVente(OptionsVente options, Runnable reload, Label status) {
        Label formToast = new Label();
        formToast.getStyleClass().add("form-toast");
        formToast.setWrapText(true);
        formToast.setVisible(false); formToast.setManaged(false);
        PauseTransition toastTimer = new PauseTransition(Duration.seconds(5));
        toastTimer.setOnFinished(event -> { formToast.setVisible(false); formToast.setManaged(false); });

        ToggleGroup clientMode = new ToggleGroup();
        ToggleButton counterSale = new ToggleButton("🏪  Vente comptoir");
        ToggleButton namedClientSale = new ToggleButton("👤  Client enregistré");
        counterSale.getStyleClass().add("sale-mode-toggle");
        namedClientSale.getStyleClass().add("sale-mode-toggle");
        counterSale.setToggleGroup(clientMode); namedClientSale.setToggleGroup(clientMode);
        counterSale.setSelected(true);
        counterSale.setOnAction(event -> { if (!counterSale.isSelected()) counterSale.setSelected(true); });

        Label customerSelected = new Label();
        customerSelected.getStyleClass().add("customer-selection");
        Button clearCustomer = secondary("×  Retirer");
        HBox customerBadge = new HBox(10, new Label("✓"), customerSelected, clearCustomer);
        customerBadge.getStyleClass().add("customer-badge");
        customerBadge.setAlignment(Pos.CENTER_LEFT);
        customerBadge.setVisible(false); customerBadge.setManaged(false);

        TextField customerSearch = new TextField();
        customerSearch.getStyleClass().add("lux-input");
        customerSearch.setPrefHeight(44);
        ListView<Client> customerSuggestions = new ListView<>();
        customerSuggestions.setPrefHeight(150);
        customerSuggestions.setMaxHeight(150);
        customerSuggestions.setVisible(false); customerSuggestions.setManaged(false);
        Label noCustomerResult = new Label("Aucun client trouvé. Vérifie le nom ou le numéro.");
        noCustomerResult.getStyleClass().add("status-muted");
        noCustomerResult.setVisible(false); noCustomerResult.setManaged(false);
        customerSuggestions.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Client item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : nomClient(item)
                        + (item.telephone() == null || item.telephone().isBlank() ? "" : "   ·   " + item.telephone()));
            }
        });
        Client[] selectedClient = {null};
        customerSearch.textProperty().addListener((observable, oldText, newText) -> {
            String query = newText == null ? "" : newText.trim().toLowerCase(java.util.Locale.ROOT);
            if (query.length() < 2) {
                customerSuggestions.getItems().clear();
                customerSuggestions.setVisible(false); customerSuggestions.setManaged(false);
                noCustomerResult.setVisible(false); noCustomerResult.setManaged(false);
                return;
            }
            List<Client> matches = options.clients().stream()
                    .filter(client -> (nomClient(client) + " " + safe(client.telephone()))
                            .toLowerCase(java.util.Locale.ROOT).contains(query))
                    .limit(7).toList();
            customerSuggestions.getItems().setAll(matches);
            customerSuggestions.setVisible(!matches.isEmpty()); customerSuggestions.setManaged(!matches.isEmpty());
            noCustomerResult.setVisible(matches.isEmpty()); noCustomerResult.setManaged(matches.isEmpty());
        });
        customerSuggestions.getSelectionModel().selectedItemProperty().addListener((observable, oldClient, newClient) -> {
            if (newClient == null) return;
            selectedClient[0] = newClient;
            customerSelected.setText(nomClient(newClient)
                    + (newClient.telephone() == null || newClient.telephone().isBlank() ? "" : "  ·  " + newClient.telephone()));
            customerBadge.setVisible(true); customerBadge.setManaged(true);
            customerSearch.clear();
            customerSuggestions.getItems().clear();
            customerSuggestions.setVisible(false); customerSuggestions.setManaged(false);
            noCustomerResult.setVisible(false); noCustomerResult.setManaged(false);
        });
        customerSuggestions.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Client choice = customerSuggestions.getSelectionModel().getSelectedItem();
                if (choice != null) customerSuggestions.getSelectionModel().select(choice);
            }
        });
        clearCustomer.setOnAction(event -> {
            selectedClient[0] = null;
            customerBadge.setVisible(false); customerBadge.setManaged(false);
            customerSearch.clear(); customerSearch.requestFocus();
        });
        Label customerSearchLabel = new Label("Nom ou numéro de téléphone");
        customerSearchLabel.getStyleClass().add("form-label");
        VBox customerChooser = new VBox(7, customerSearchLabel, customerSearch, customerSuggestions, noCustomerResult, customerBadge);
        customerChooser.setVisible(false); customerChooser.setManaged(false);
        clientMode.selectedToggleProperty().addListener((observable, oldMode, newMode) -> {
            boolean wantsClient = newMode == namedClientSale;
            customerChooser.setVisible(wantsClient); customerChooser.setManaged(wantsClient);
            if (!wantsClient) {
                selectedClient[0] = null;
                customerBadge.setVisible(false); customerBadge.setManaged(false);
            } else customerSearch.requestFocus();
        });
        HBox modeButtons = new HBox(10, counterSale, namedClientSale);
        VBox customerSection = new VBox(11, sectionTitle("Pour quel client ?"), modeButtons, customerChooser);
        customerSection.getStyleClass().add("sale-section");

        VBox lineList = new VBox(10);
        lineList.getStyleClass().add("sale-lines");
        List<LigneSaisieVente> rows = new ArrayList<>();
        Label total = new Label("Total estimé : 0,00 DH");
        total.getStyleClass().add("sale-total");
        Runnable refreshTotal = () -> {
            BigDecimal sum = BigDecimal.ZERO;
            for (LigneSaisieVente row : rows) {
                Integer qty = quantiteValide(row.quantity.getText());
                if (qty != null && row.product.getValue() != null) {
                    sum = sum.add(row.product.getValue().prixVente().multiply(BigDecimal.valueOf(qty)));
                }
            }
            total.setText("Total estimé : " + money(sum));
        };
        Runnable[] addSaleLine = new Runnable[1];
        Button addLine = primaryAvecIcone("Ajouter une ligne", Icones.AJOUTER);
        addLine.getStyleClass().add("add-sale-line");
        addLine.setOnAction(event -> addSaleLine[0].run());
        HBox lineHeading = new HBox(10, sectionTitle("Produits de la vente"), growingRegion(), addLine);
        lineHeading.setAlignment(Pos.CENTER_LEFT);
        ScrollPane lineScroll = new ScrollPane(lineList);
        lineScroll.setFitToWidth(true);
        lineScroll.setPrefViewportHeight(170);
        lineScroll.setMinHeight(100);
        lineScroll.getStyleClass().add("sale-lines-scroll");
        lineScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox venteCentre = new VBox(16, customerSection, lineHeading, lineScroll);
        VBox.setVgrow(lineScroll, Priority.ALWAYS);
        HBox totalBar = new HBox(growingRegion(), total);
        totalBar.setAlignment(Pos.CENTER_RIGHT);
        totalBar.getStyleClass().add("sale-total-bar");
        BorderPane form = new BorderPane();
        form.setTop(formToast);
        form.setCenter(venteCentre);
        form.setBottom(totalBar);
        form.getStyleClass().add("sale-form");
        form.setPadding(new Insets(17));
        BorderPane.setMargin(formToast, new Insets(0, 0, 10, 0));
        BorderPane.setMargin(totalBar, new Insets(12, 0, 0, 0));
        addSaleLine[0] = () -> ajouterLigneVente(rows, lineList, options.medicaments(), refreshTotal,
                addSaleLine, formToast, toastTimer);
        addSaleLine[0].run();
        Button cancelSale = secondary("Annuler");
        Button validateSale = primaryAvecIcone("Valider la vente", Icones.SAUVEGARDER);
        HBox actions = new HBox(10, growingRegion(), cancelSale, validateSale);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button back = boutonRetour("Retour aux ventes");
        back.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        VBox salePage = new VBox(15, new HBox(12, back, sectionTitle("Nouvelle vente")), form, actions);
        salePage.setPadding(new Insets(8, 2, 24, 2));
        VBox.setVgrow(form, Priority.ALWAYS);
        moduleLayer.getChildren().setAll(salePage);
        cancelSale.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        List<LigneVente> selectedLines = new ArrayList<>();
        validateSale.setOnAction(action -> {
                if (clientMode.getSelectedToggle() == namedClientSale && selectedClient[0] == null) {
                    notifierFormulaire(formToast, toastTimer, "Recherche et sélectionne un client, ou choisis Vente comptoir.");
                    customerSearch.requestFocus(); return;
                }
                selectedLines.clear();
                for (LigneSaisieVente line : rows) {
                    String rawQuantity = line.quantity.getText().trim();
                    if (line.product.getValue() == null && (rawQuantity.isEmpty() || "1".equals(rawQuantity))) continue;
                    Integer qty = quantiteValide(rawQuantity);
                    if (line.product.getValue() == null || qty == null) {
                        notifierFormulaire(formToast, toastTimer, "Complète le médicament et la quantité sur chaque ligne commencée.");
                        if (line.product.getValue() == null) line.product.requestFocus(); else line.quantity.requestFocus();
                        return;
                    }
                    Medicament medicine = line.product.getValue();
                    if (qty > medicine.quantiteDisponible()) {
                        notifierFormulaire(formToast, toastTimer, "La quantité demandée dépasse le stock disponible pour " + medicine.nom() + ".");
                        line.quantity.requestFocus(); return;
                    }
                    selectedLines.add(new LigneVente(medicine.id(), medicine.nom(), qty, medicine.prixVente()));
                }
                if (selectedLines.isEmpty()) {
                    notifierFormulaire(formToast, toastTimer, "Ajoute au moins un médicament à la vente.");
                    return;
                }
                Integer clientId = clientMode.getSelectedToggle() == namedClientSale ? selectedClient[0].id() : null;
                List<LigneVente> finalLines = List.copyOf(selectedLines);
                validateSale.setDisable(true);
                background(() -> ventes.vendre(user, clientId, finalLines),
                        created -> {
                            validateSale.setDisable(false);
                            moduleLayer.getChildren().setAll(moduleHome);
                            setStatus(status, "Vente VTE-" + created.id() + " validée — " + money(created.montantTotal()), false);
                            reload.run(); afterMutation.run();
                        },
                        error -> { validateSale.setDisable(false); erreur(status, error); });
        });
    }

    private void ajouterLigneVente(List<LigneSaisieVente> rows, VBox lineList, List<Medicament> medicines,
                                   Runnable refreshTotal, Runnable[] ajouter,
                                   Label toast, PauseTransition toastTimer) {
        int index = rows.size() + 1;
        Label number = new Label(String.format(java.util.Locale.ROOT, "%02d", index));
        number.getStyleClass().add("sale-line-number");
        SelecteurRecherche<Medicament> product = new SelecteurRecherche<>("Nom du médicament…", medicines,
                Medicament::nom, m -> m.nom() + " " + m.id());
        TextField quantity = new TextField();
        quantity.getStyleClass().add("lux-input");
        quantity.setText("1");
        quantity.setPrefWidth(105); quantity.setMaxWidth(118);
        Label details = new Label("Prix et stock disponibles après sélection");
        details.getStyleClass().add("sale-line-details");
        Button remove = secondary("×");
        remove.getStyleClass().add("remove-sale-line");
        VBox productField = champVente("Médicament", product.node());
        VBox quantityField = champVente("Quantité", quantity);
        VBox detailsField = champVente("Tarif et stock", details);
        HBox rowView = new HBox(11, number, productField, quantityField, detailsField, remove);
        rowView.setAlignment(Pos.TOP_LEFT);
        rowView.getStyleClass().add("sale-line");
        HBox.setHgrow(productField, Priority.ALWAYS);
        LigneSaisieVente row = new LigneSaisieVente(number, product, quantity, details, remove);
        rows.add(row);
        lineList.getChildren().add(rowView);
        rows.forEach(line -> line.remove.setDisable(rows.size() == 1));
        remove.setAccessibleText("Retirer cette ligne de vente");
        remove.setOnAction(event -> {
            rows.remove(row); lineList.getChildren().remove(rowView);
            for (int i = 0; i < rows.size(); i++) rows.get(i).number.setText(String.format(java.util.Locale.ROOT, "%02d", i + 1));
            rows.get(0).remove.setDisable(rows.size() == 1);
            refreshTotal.run();
        });
        Runnable refreshRow = () -> {
            Medicament selected = product.getValue();
            if (selected == null) details.setText("Choisis un médicament disponible");
            else details.setText(money(selected.prixVente()) + "  ·  Stock : " + selected.quantiteDisponible());
            refreshTotal.run();
            Integer qty = quantiteValide(quantity.getText());
            if (selected != null && qty != null && qty <= selected.quantiteDisponible()
                    && rows.get(rows.size() - 1) == row) ajouter[0].run();
        };
        product.setOnChanged(newValue -> {
            if (newValue != null && rows.stream().anyMatch(other -> other != row && other.product.getValue() != null
                    && other.product.getValue().id() == newValue.id())) {
                notifierFormulaire(toast, toastTimer, "Ce médicament figure déjà sur une autre ligne.");
                product.clear();
                return;
            }
            refreshRow.run();
        });
        quantity.textProperty().addListener((observable, oldValue, newValue) -> refreshRow.run());
    }

    private Integer quantiteValide(String text) {
        try {
            int quantity = Integer.parseInt(text == null ? "" : text.trim());
            return quantity > 0 ? quantity : null;
        } catch (NumberFormatException ex) { return null; }
    }

    private BigDecimal decimalValide(String text) {
        try {
            BigDecimal value = new BigDecimal(text == null ? "" : text.trim().replace(',', '.'))
                    .setScale(2, RoundingMode.UNNECESSARY);
            return value.signum() < 0 ? null : value;
        } catch (RuntimeException ex) { return null; }
    }

    private void notifierFormulaire(Label toast, PauseTransition timer, String message) {
        toast.setText("⚠   " + message);
        toast.getStyleClass().setAll("form-toast", "form-toast-error");
        toast.setManaged(true); toast.setVisible(true);
        timer.playFromStart();
    }

    private String nomClient(Client client) {
        return (safe(client.prenom()) + " " + safe(client.nom())).trim();
    }

    private Node pageUtilisateurs() {
        Label status = status(); TextField search = searchField("Nom, login ou rôle…");
        TableView<Utilisateur> table = table(column("ID", Utilisateur::getIdUtilisateur),
                column("NOM", Utilisateur::getNom), column("PRÉNOM", Utilisateur::getPrenom),
                column("LOGIN", Utilisateur::getLogin), column("RÔLE", u -> u.getRole().getLibelle()),
                column("ÉTAT", u -> u.isActif() ? "Actif" : "Désactivé"));
        table.getColumns().add(colonneBouton("STATISTIQUES", "Voir détails", employee ->
                background(() -> utilisateurs.statistiques(user, employee.getIdUtilisateur()), details ->
                        afficherStatistiquesEmploye(details), error -> erreur(status, error))));
        Button add = primaryAvecIcone("Ajouter un utilisateur", Icones.AJOUTER); Button edit = secondary("Modifier");
        Button state = secondary("Activer / désactiver");
        Runnable[] load = {() -> { String query = search.getText(); background(() -> utilisateurs.rechercher(user, query), rows -> {
            table.getItems().setAll(rows); setStatus(status, rows.size() + " compte(s).", false);
        }, error -> erreur(status, error)); }};
        add.setOnAction(e -> editerUtilisateur(null, load[0], status));
        edit.setOnAction(e -> { Utilisateur selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) setStatus(status, "Sélectionne un compte.", true); else editerUtilisateur(selected, load[0], status); });
        state.setOnAction(e -> {
            Utilisateur selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { setStatus(status, "Sélectionne un compte.", true); return; }
            confirmer((selected.isActif() ? "Désactiver" : "Réactiver") + " le compte « " + selected.getLogin() + " » ?", () ->
                    background(() -> { utilisateurs.changerEtat(user, selected.getIdUtilisateur(), !selected.isActif()); return null; },
                            ignored -> { setStatus(status, "État du compte mis à jour.", false); load[0].run(); }, error -> erreur(status, error)));
        });
        Button find = boutonRecherche(); find.setOnAction(e -> load[0].run()); search.setOnAction(e -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(e -> load[0].run());
        load[0].run();
        return modulePage("Gestion des utilisateurs", "Comptes et rôles disponibles dans l’application.",
                new HBox(9, search, find, refresh), new HBox(9, add, edit, state), table, status);
    }

    private void editerUtilisateur(Utilisateur item, Runnable reload, Label status) {
        Dialog<ButtonType> dialog = dialog(item == null ? "Nouvel utilisateur" : "Modifier le compte");
        TextField nom = input(item == null ? "" : item.getNom());
        TextField prenom = input(item == null ? "" : item.getPrenom());
        TextField login = input(item == null ? "" : item.getLogin());
        TextField phone = input(item == null ? "" : safe(item.getTelephone()));
        TextField email = input(item == null ? "" : safe(item.getEmail()));
        nom.setPromptText("Nom de famille"); prenom.setPromptText("Prénom");
        login.setPromptText("Identifiant unique"); phone.setPromptText("Téléphone");
        email.setPromptText("Adresse e-mail (facultatif)");
        ComboBox<Role> role = new ComboBox<>(); role.getItems().setAll(Role.values());
        role.setValue(item == null ? null : item.getRole()); role.setPromptText("Choisir un rôle");
        role.setMaxWidth(Double.MAX_VALUE); role.getStyleClass().add("lux-input");
        PasswordField password = new PasswordField();
        password.setPromptText(item == null ? "Mot de passe initial" : "Vide pour conserver le mot de passe actuel");
        password.setMaxWidth(Double.MAX_VALUE);
        password.getStyleClass().add("lux-input");
        GridPane form = formGrid(); row(form, 0, "Nom", nom); row(form, 1, "Prénom", prenom);
        row(form, 2, "Login", login); row(form, 3, "Téléphone", phone); row(form, 4, "E-mail", email);
        row(form, 5, "Rôle", role); rowFull(form, 3, "Mot de passe", password);
        dialog.getDialogPane().setContent(form); dialog.getDialogPane().setPrefSize(760, 500);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        char[] secret = password.getText().toCharArray();
        String nameValue = nom.getText(), firstValue = prenom.getText(), loginValue = login.getText();
        String phoneValue = phone.getText(), emailValue = email.getText(); Role roleValue = role.getValue();
        background(() -> { if (item == null) utilisateurs.creer(user, nameValue, firstValue, loginValue, phoneValue, emailValue, roleValue, secret);
            else utilisateurs.modifier(user, item.getIdUtilisateur(), nameValue, firstValue, loginValue, phoneValue, emailValue, roleValue, secret); return null; },
                ignored -> { setStatus(status, "Compte enregistré.", false); reload.run(); }, error -> erreur(status, error));
    }

    private Node pageBesoinsCorrige() {
        boolean canManage = user.getRole() == Role.ASSISTANT_PHARMACIEN;
        Label status = status();
        TextField search = searchField("Nom du médicament ou statut…");
        TableView<BesoinPharmacie> table = table(
                column("DEMANDE", b -> "BES-" + b.id()),
                column("MÉDICAMENT RECHERCHÉ", BesoinPharmacie::nomMedicament),
                column("RÉPÉTITIONS", b -> Integer.toString(b.nombreDemandes())),
                column("DEMANDÉ PAR", BesoinPharmacie::demandePar),
                column("DATE", b -> b.dateDemande() == null ? "—" : b.dateDemande().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))),
                column("STATUT", BesoinPharmacie::statut));
        TableColumn<BesoinPharmacie, String> repetitions = (TableColumn<BesoinPharmacie, String>) table.getColumns().get(2);
        repetitions.setComparator((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        repetitions.setSortType(TableColumn.SortType.DESCENDING); table.getSortOrder().add(repetitions);
        Button add = primaryAvecIcone("Signaler un médicament demandé", Icones.DEMANDE);
        Button edit = secondary("Modifier");
        Button delete = secondaryAvecIcone("Supprimer", Icones.SUPPRIMER);
        Button increment = secondaryAvecIcone("Incrémenter", Icones.AJOUTER);
        for (Button action : List.of(add, edit, delete, increment)) {
            action.setVisible(canManage); action.setManaged(canManage);
        }
        edit.setDisable(true); delete.setDisable(true); increment.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            edit.setDisable(selected == null); delete.setDisable(selected == null); increment.setDisable(selected == null);
        });
        AtomicReference<List<Medicament>> catalogue = new AtomicReference<>(List.of());
        add.setDisable(!canManage);
        if (canManage) {
            add.setDisable(true);
            background(() -> medicaments.rechercher(user, "").stream().filter(Medicament::actif).toList(),
                    rows -> { catalogue.set(rows); add.setDisable(false); },
                    error -> { add.setDisable(false); erreur(status, error); });
        }
        Runnable[] load = {() -> background(() -> besoins.lister(user, search.getText()), rows -> {
            table.getItems().setAll(rows);
            setStatus(status, rows.size() + " demande(s) visibles.", false);
        }, error -> erreur(status, error))};
        add.setOnAction(event -> editerBesoinCorrige(null, catalogue.get(), load[0], status));
        edit.setOnAction(event -> {
            BesoinPharmacie selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) editerBesoinCorrige(selected, catalogue.get(), load[0], status);
        });
        delete.setOnAction(event -> {
            BesoinPharmacie selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) confirmer("Supprimer la demande BES-" + selected.id() + " ?", () ->
                    background(() -> { besoins.supprimer(user, selected.id()); return null; },
                            ignored -> { setStatus(status, "Demande supprimée.", false); load[0].run(); },
                            error -> erreur(status, error)));
        });
        increment.setOnAction(event -> {
            BesoinPharmacie selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) background(() -> { besoins.incrementer(user, selected.id()); return null; },
                    ignored -> { setStatus(status, "Nombre de demandes incrémenté.", false); load[0].run(); },
                    error -> erreur(status, error));
        });
        Button find = boutonRecherche(); find.setOnAction(event -> load[0].run()); search.setOnAction(event -> load[0].run());
        Button refresh = boutonActualiser(); refresh.setOnAction(event -> load[0].run());
        load[0].run();
        HBox actions = canManage ? new HBox(9, add, edit, delete, increment) : new HBox(9);
        return modulePage("Médicaments demandés", canManage
                        ? "Consulte et actualise les demandes faites par les clients."
                        : "Consultation des médicaments demandés et de leur fréquence.",
                new HBox(9, search, find, refresh), actions, table, status);
    }

    private void editerBesoinCorrige(BesoinPharmacie item, List<Medicament> catalogue, Runnable reload, Label status) {
        Dialog<ButtonType> dialog = dialog(item == null ? "Signaler un besoin pharmacie" : "Modifier la demande BES-" + item.id());
        dialog.setResizable(true);
        TextField medicine = input(item == null ? "" : item.nomMedicament());
        medicine.setPromptText("Nom du médicament demandé par le client");
        ListView<Medicament> suggestions = listeSuggestionsMedicament();
        medicine.textProperty().addListener((obs, oldText, newText) -> {
            String query = normaliserRecherche(newText);
            List<Medicament> matches = query.isBlank() ? List.of() : catalogue.stream()
                    .filter(m -> normaliserRecherche(m.nom()).contains(query)).limit(8).toList();
            suggestions.getItems().setAll(matches);
            afficherSuggestions(suggestions, !matches.isEmpty());
        });
        suggestions.setOnMouseClicked(event -> {
            if (event.getClickCount() == 1) {
                Medicament selected = suggestions.getSelectionModel().getSelectedItem();
                if (selected != null) { medicine.setText(selected.nom()); afficherSuggestions(suggestions, false); }
            }
        });
        suggestions.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                Medicament selected = suggestions.getSelectionModel().getSelectedItem();
                if (selected != null) { medicine.setText(selected.nom()); afficherSuggestions(suggestions, false); }
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) { medicine.requestFocus(); event.consume(); }
        });
        medicine.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DOWN && !suggestions.getItems().isEmpty()) {
                suggestions.getSelectionModel().selectFirst(); suggestions.requestFocus(); event.consume();
            } else if (event.getCode() == KeyCode.ENTER && !suggestions.getItems().isEmpty()) {
                medicine.setText(suggestions.getItems().get(0).nom()); afficherSuggestions(suggestions, false); event.consume();
            }
        });
        VBox chooser = new VBox(8, medicine, suggestions,
                muted("Commence à saisir le nom; sélectionne le résultat exact pour éviter une faute de frappe."));
        GridPane form = formGrid(); rowFull(form, 0, "Médicament demandé", chooser);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setMinWidth(760);
        dialog.getDialogPane().setPrefSize(800, 420);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        background(() -> {
            if (item == null) return besoins.soumettre(user, medicine.getText());
            besoins.modifier(user, item.id(), medicine.getText());
            return null;
        }, result -> {
            if (item != null) setStatus(status, "Demande modifiée.", false);
            else switch (result.type()) {
                case DEJA_DISPONIBLE -> setStatus(status, result.nomMedicament() + " est disponible en stock (" + result.stockDisponible() + "). La demande n’a pas été enregistrée.", false);
                case RUPTURE -> setStatus(status, result.nomMedicament() + " est en rupture de stock. La demande a été enregistrée.", false);
                case NOUVELLE_DEMANDE -> setStatus(status, "Nouveau médicament absent du catalogue enregistré comme nouvelle demande.", false);
                case DEJA_SIGNALEE -> setStatus(status, "Demande déjà signalée : « " + result.nomMedicament()
                        + " ». Son compteur de répétitions a été augmenté; aucun doublon n’a été créé.", false);
            }
            reload.run();
        }, error -> erreur(status, error));
    }

    private void afficherStatistiquesFournisseur(Fournisseur fournisseur, FournisseurStatistiques stats) {
        Button back = boutonRetour("Retour à la liste des fournisseurs");
        back.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        VBox content = new VBox(16, back, sectionTitle("Fournisseur — " + stats.nom()),
                panneauStatistiques(new String[]{"Téléphone", "E-mail", "Adresse"},
                        new String[]{dash(fournisseur.telephone()), dash(fournisseur.email()), dash(fournisseur.adresse())}),
                panneauStatistiques(new String[]{"Commandes reçues", "Unités réceptionnées", "Montant acheté"},
                        new String[]{Long.toString(stats.nombreCommandes()), Long.toString(stats.unitesRecues()), money(stats.montantAchete())}));
        TableView<String> products = table(column("MÉDICAMENT LE PLUS APPROVISIONNÉ", Function.identity()));
        products.getItems().setAll(stats.medicamentsPrincipaux());
        VBox panel = new VBox(12, sectionTitle("Médicaments les plus commandés"), products);
        panel.getStyleClass().add("panel"); panel.setPadding(new Insets(18));
        content.getChildren().add(panel); content.setPadding(new Insets(10, 2, 24, 2));
        moduleLayer.getChildren().setAll(content);
    }

    private void afficherDetailsAppro(Approvisionnement order, List<LigneApprovisionnement> lines) {
        Button back = boutonRetour("Retour aux approvisionnements");
        back.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        String date = order.date() == null ? "—" : order.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        VBox content = new VBox(16, back, sectionTitle("APP-" + order.id() + " — " + order.nomFournisseur()),
                panneauStatistiques(new String[]{"Date", "Statut", "Lignes", "Montant", "Enregistré par"},
                        new String[]{date, order.statut(), Integer.toString(order.nombreLignes()), money(order.montantTotal()), dash(order.loginUtilisateur())}));
        TableView<LigneApprovisionnement> detailTable = table(
                column("MÉDICAMENT", LigneApprovisionnement::nomMedicament),
                column("QUANTITÉ", LigneApprovisionnement::quantite),
                column("COÛT UNITAIRE", l -> money(l.coutUnitaire())),
                column("SOUS-TOTAL", l -> money(l.sousTotal())));
        detailTable.getItems().setAll(lines);
        VBox panel = new VBox(12, sectionTitle("Lignes de la commande"), detailTable);
        panel.getStyleClass().add("panel"); panel.setPadding(new Insets(18));
        content.getChildren().add(panel); content.setPadding(new Insets(10, 2, 24, 2));
        moduleLayer.getChildren().setAll(content);
    }

    private void afficherStatistiquesEmploye(PerformanceEmploye employee) {
        Button back = boutonRetour("Retour aux utilisateurs");
        back.setOnAction(event -> moduleLayer.getChildren().setAll(moduleHome));
        VBox content = new VBox(16, back, sectionTitle("Statistiques — " + employee.nom()),
                panneauStatistiques(new String[]{"Rôle", "Ventes validées", "Chiffre d’affaires", "Clients enregistrés"},
                        new String[]{employee.role(), Long.toString(employee.nombreVentes()),
                                money(employee.chiffreAffaires()), Long.toString(employee.clientsEnregistres())}));
        Label note = muted("Ces chiffres proviennent des ventes et des fiches clients enregistrées dans la base.");
        note.setWrapText(true); content.getChildren().add(note); content.setPadding(new Insets(10, 2, 24, 2));
        moduleLayer.getChildren().setAll(content);
    }

    private GridPane panneauStatistiques(String[] labels, String[] values) {
        GridPane cards = new GridPane(); cards.setHgap(12); cards.setVgap(12);
        for (int i = 0; i < labels.length; i++) {
            VBox card = new VBox(8, muted(labels[i]), sectionTitle(values[i]));
            card.getStyleClass().add("metric-card"); card.setPadding(new Insets(16));
            cards.add(card, i, 0);
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / labels.length); constraint.setHgrow(Priority.ALWAYS);
            cards.getColumnConstraints().add(constraint);
        }
        return cards;
    }

    private void afficherInformation(String titre, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.initOwner(owner); alert.setTitle(titre); alert.setHeaderText(titre);
        alert.getDialogPane().getStylesheets().add(CSS);
        alert.getDialogPane().getStyleClass().add("lux-dialog");
        alert.showAndWait();
    }

    private ListView<Medicament> listeSuggestionsMedicament() {
        ListView<Medicament> suggestions = new ListView<>();
        suggestions.setMinHeight(132); suggestions.setPrefHeight(132); suggestions.setMaxHeight(132);
        suggestions.setFixedCellSize(34);
        suggestions.setVisible(false); suggestions.setManaged(false);
        suggestions.getStyleClass().add("search-suggestions");
        suggestions.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Medicament item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.nom() + "   ·   Stock : " + item.quantiteDisponible());
            }
        });
        return suggestions;
    }

    private void afficherSuggestions(ListView<?> suggestions, boolean visible) {
        suggestions.setVisible(visible); suggestions.setManaged(visible);
        if (visible) Platform.runLater(() -> {
            if (suggestions.getScene() != null && suggestions.getScene().getWindow() instanceof Stage stage) stage.sizeToScene();
        });
    }

    private String normaliserRecherche(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT).trim();
    }

    private String referenceMedicamentAutomatique() {
        return "MED-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    }

    private void imprimerFacture(Vente vente, List<LigneVente> lignes, Label status) {
        VBox invoice = new VBox(12);
        invoice.setPadding(new Insets(26));
        invoice.setStyle("-fx-background-color: white; -fx-font-family: 'Outfit'; -fx-pref-width: 680px;");
        Label title = new Label("ALPHA PHARMACY"); title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #e86c31;");
        Label subtitle = new Label("FACTURE — VTE-" + vente.id());
        Label date = new Label("Date : " + (vente.date() == null ? "—" : vente.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
        Label customer = new Label("Client : " + (vente.nomClient() == null ? "Vente comptoir" : vente.nomClient()));
        Label cashier = new Label("Enregistrée par : " + vente.loginUtilisateur());
        TableView<LigneVente> details = new TableView<>();
        details.getColumns().add(invoiceColumn("MÉDICAMENT", LigneVente::nomMedicament, 290));
        details.getColumns().add(invoiceColumn("QTÉ", line -> Integer.toString(line.quantite()), 70));
        details.getColumns().add(invoiceColumn("PRIX UNIT.", line -> money(line.prixUnitaire()), 120));
        details.getColumns().add(invoiceColumn("SOUS-TOTAL", line -> money(line.sousTotal()), 130));
        details.setItems(javafx.collections.FXCollections.observableArrayList(lignes));
        details.setPrefHeight(Math.max(100, lignes.size() * 36 + 34));
        Label total = new Label("TOTAL À PAYER : " + money(vente.montantTotal()));
        total.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-padding: 12 0 0 0;");
        invoice.getChildren().addAll(title, subtitle, date, customer, cashier, details, total,
                new Label("Merci de votre confiance."));
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) { setStatus(status, "Aucune imprimante n’est disponible sur cet ordinateur.", true); return; }
        if (job.showPrintDialog(owner)) {
            boolean printed = job.printPage(invoice);
            if (printed) { job.endJob(); setStatus(status, "Facture envoyée à l’imprimante.", false); }
            else setStatus(status, "L’impression de la facture a échoué.", true);
        }
    }

    private String afficherStatutVente(String statut) {
        return "En cours".equals(statut) ? "En attente" : statut;
    }

    private TableColumn<LigneVente, String> invoiceColumn(String title, Function<LigneVente, String> value, double width) {
        TableColumn<LigneVente, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private VBox modulePage(String title, String subtitle, Node filters, Node actions,
                            Node table, Label status) {
        VBox box = new VBox(16);
        box.getStyleClass().add("module-page");
        VBox heading = new VBox(4, sectionTitle(title), muted(subtitle));
        HBox filterRow = filters instanceof HBox row ? row : new HBox(filters);
        filterRow.getStyleClass().add("filter-row");
        FlowPane actionRow = new FlowPane();
        if (actions instanceof HBox row) actionRow.getChildren().addAll(row.getChildren());
        else actionRow.getChildren().add(actions);
        actionRow.setHgap(10);
        actionRow.setVgap(10);
        actionRow.getStyleClass().add("action-row");
        actionRow.setAlignment(Pos.CENTER_LEFT);
        VBox toolbar = new VBox(11, filterRow, actionRow);
        toolbar.getStyleClass().add("module-toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        if (filters instanceof HBox filterBox && filterBox.getChildren().stream().anyMatch(node -> node instanceof TextField)) {
            Node field = filterBox.getChildren().stream().filter(node -> node instanceof TextField).findFirst().orElse(null);
            if (field instanceof TextField textField) {
                textField.setMinWidth(190);
                textField.setPrefWidth(260);
                textField.setPrefHeight(42);
                HBox.setHgrow(field, Priority.ALWAYS);
            }
        }
        for (Node node : filterRow.getChildren()) if (node instanceof Button button) standardiserBouton(button);
        for (Node node : actionRow.getChildren()) if (node instanceof Button button) standardiserBouton(button);
        VBox panel = new VBox(0, table);
        panel.getStyleClass().add("panel"); panel.setPadding(new Insets(12));
        VBox.setVgrow(panel, Priority.ALWAYS);
        box.getChildren().addAll(heading, toolbar, panel, status);
        box.setPadding(new Insets(0, 2, 8, 2));
        return box;
    }

    private Node information(String title, String subtitle) {
        return new VBox(8, sectionTitle(title), muted(subtitle));
    }

    @SafeVarargs
    private final <T> TableView<T> table(Column<T>... columns) {
        TableView<T> table = new TableView<>();
        table.getStyleClass().add("lux-table");
        table.setPlaceholder(new Label("Aucune donnée à afficher."));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(520);
        for (Column<T> definition : columns) {
            TableColumn<T, String> column = creerColonne(definition);
            column.setMinWidth(110);
            column.setPrefWidth(Math.max(150, Math.min(280, definition.title().length() * 10.0 + 55)));
            table.getColumns().add(column);
        }
        LargeurColonnes.suivre(table);
        return table;
    }

    private <T> TableColumn<T, String> creerColonne(Column<T> definition) {
        TableColumn<T, String> column = new TableColumn<>();
        Label header = new Label(definition.title());
        header.getStyleClass().add("table-heading");
        TooltipTroncature.suivre(header);
        column.setGraphic(header);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(String.valueOf(definition.value().apply(cell.getValue()))));
        column.setCellFactory(ignored -> new TableCell<>() {
            { TooltipTroncature.suivre(this); }
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
        return column;
    }

    private <T> TableColumn<T, String> colonneBouton(String titre, String texte, Consumer<T> action) {
        TableColumn<T, String> column = creerColonne(new Column<>(titre, ignored -> ""));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Button button = secondary(texte);
            {
                setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
                button.setOnAction(event -> {
                    T item = getTableRow() == null ? null : getTableRow().getItem();
                    if (item != null) action.accept(item);
                });
            }
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty ? null : button);
            }
        });
        column.setMinWidth(145); column.setPrefWidth(155);
        return column;
    }

    private final <T> Column<T> column(String title, Function<T, ?> value) { return new Column<>(title, value); }

    private Dialog<ButtonType> dialog(String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title); dialog.initOwner(owner);
        dialog.getDialogPane().getStylesheets().add(CSS);
        dialog.getDialogPane().getStyleClass().addAll("lux-dialog", "lux-form-dialog");
        dialog.getDialogPane().setMinWidth(620);
        dialog.getDialogPane().setPrefWidth(760);
        dialog.setResizable(true);
        dialog.setOnShown(event -> Platform.runLater(() -> installerInfobulles(dialog.getDialogPane())));
        return dialog;
    }

    private void installerInfobulles(Node node) {
        if (node instanceof javafx.scene.control.Labeled labeled) TooltipTroncature.suivre(labeled);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) installerInfobulles(child);
        }
    }

    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("form-grid");
        grid.setHgap(16); grid.setVgap(15); grid.setPadding(new Insets(20));
        grid.setMaxWidth(Double.MAX_VALUE);
        ColumnConstraints left = new ColumnConstraints(); left.setPercentWidth(50); left.setHgrow(Priority.ALWAYS); left.setFillWidth(true);
        ColumnConstraints right = new ColumnConstraints(); right.setPercentWidth(50); right.setHgrow(Priority.ALWAYS); right.setFillWidth(true);
        grid.getColumnConstraints().setAll(left, right);
        return grid;
    }
    private void row(GridPane grid, int row, String label, Node field) {
        int gridRow = row / 2;
        int column = row % 2;
        VBox cell = formField(label, field);
        grid.add(cell, column, gridRow);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        GridPane.setFillWidth(cell, true);
    }
    private void rowFull(GridPane grid, int row, String label, Node field) {
        VBox cell = formField(label, field);
        grid.add(cell, 0, row, 2, 1);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        GridPane.setFillWidth(cell, true);
    }
    private VBox formField(String label, Node field) {
        Label caption = new Label(label); caption.getStyleClass().add("form-label");
        VBox group = new VBox(7, caption, field);
        group.getStyleClass().add("form-field");
        if (field instanceof Region region) {
            region.setMinWidth(0); region.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(region, Priority.NEVER);
        }
        return group;
    }
    private TextField input(String value) { TextField field = new TextField(value); field.getStyleClass().add("lux-input"); field.setPrefWidth(330); field.setMaxWidth(Double.MAX_VALUE); return field; }
    private VBox champVente(String titre, Node control) {
        Label label = new Label(titre);
        label.getStyleClass().add("form-label");
        VBox field = new VBox(5, label, control);
        field.getStyleClass().add("sale-field");
        return field;
    }
    private TextField searchField(String prompt) { TextField field = input(""); field.setPromptText(prompt); field.setPrefWidth(300); return field; }
    private Button primary(String label) { Button button = new Button(label); button.getStyleClass().add("primary-button"); return button; }
    private Button secondary(String label) { Button button = new Button(label); button.getStyleClass().add("secondary-button"); return button; }
    private Button boutonRetour(String aide) {
        Button button = new Button();
        button.setGraphic(Icones.creer(Icones.RETOUR, 20, "button-svg-icon"));
        button.setTooltip(new Tooltip(aide));
        button.setAccessibleText(aide);
        button.getStyleClass().addAll("secondary-button", "icon-only-button", "back-button");
        button.setMinSize(42, 42); button.setPrefSize(42, 42); button.setMaxSize(42, 42);
        return button;
    }
    private Button secondaryAvecIcone(String label, String icone) {
        Button button = secondary(label);
        button.setGraphic(Icones.creer(icone, 17, "button-svg-icon"));
        button.setGraphicTextGap(8);
        return button;
    }
    private Button boutonRecherche() { return secondaryAvecIcone("Rechercher", Icones.RECHERCHER); }
    private Button primaryAvecIcone(String label, String icone) {
        Button button = primary(label);
        button.setGraphic(Icones.creer(icone, 16, "button-svg-icon"));
        button.setGraphicTextGap(8);
        return button;
    }
    private Button boutonActualiser() {
        Button button = secondary("Actualiser");
        button.setGraphic(Icones.creer(Icones.ACTUALISER, 16, "button-svg-icon"));
        button.setGraphicTextGap(8);
        return button;
    }
    private void standardiserBouton(Button button) {
        button.setMinHeight(44);
        button.setPrefHeight(44);
        button.setMaxHeight(44);
        button.setWrapText(false);
    }
    private Label sectionTitle(String text) { Label label = new Label(text); label.getStyleClass().add("section-title"); return label; }
    private Label muted(String text) { Label label = new Label(text); label.getStyleClass().add("muted"); return label; }
    private Label status() { Label label = new Label(); label.getStyleClass().add("status-muted"); return label; }
    private Region growingRegion() { Region region = new Region(); HBox.setHgrow(region, Priority.ALWAYS); return region; }
    private boolean estGestionnaire() { return user.getRole() == Role.ADMIN || user.getRole() == Role.ASSISTANT_PHARMACIEN; }
    private String safe(String text) { return text == null ? "" : text; }
    private String dash(String text) { return text == null || text.isBlank() ? "—" : text; }
    private String money(BigDecimal value) { return value == null ? "0,00 DH" : value.setScale(2).toPlainString() + " DH"; }

    private <T> void background(Callable<T> operation, Consumer<T> success, Consumer<Throwable> failure) {
        Task<T> task = new Task<>() { @Override protected T call() throws Exception { return operation.call(); } };
        task.setOnSucceeded(event -> success.accept(task.getValue()));
        task.setOnFailed(event -> failure.accept(root(task.getException())));
        Thread worker = new Thread(task, "alpha-module-operation"); worker.setDaemon(true); worker.start();
    }
    private Throwable root(Throwable error) {
        while (error != null && error.getCause() != null) error = error.getCause();
        return error;
    }
    private void erreur(Label label, Throwable error) {
        Throwable detail = root(error);
        String message = detail == null ? null : detail.getMessage();
        String lower = message == null ? "" : message.toLowerCase(java.util.Locale.ROOT);
        if (detail instanceof java.sql.SQLException sql) {
            if (sql.getErrorCode() == 1062 || ("23000".equals(sql.getSQLState())
                    && lower.contains("duplicate"))) {
                message = "Un élément identique existe déjà. Vérifie le nom saisi ou sélectionne la fiche existante.";
            } else if (sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                message = "La connexion à la base de données a été interrompue. Vérifie MySQL puis réessaie.";
            } else if (sql.getErrorCode() == 1054 || sql.getErrorCode() == 1146) {
                message = "La structure de la base n’est pas à jour. Relance l’application pour appliquer les mises à niveau.";
            } else {
                message = "La base de données a refusé l’opération : "
                        + (message == null || message.isBlank() ? "vérifie les champs et réessaie." : message);
            }
        } else if (message == null) {
            message = "Une erreur inattendue est survenue. Réessaie; si elle persiste, communique l’heure de l’erreur à l’administrateur.";
        }
        setStatus(label, message, true);
    }
    private void setStatus(Label label, String text, boolean error) {
        if (error) {
            label.setText("");
            notification.accept(text);
            return;
        }
        label.setText(text);
        label.getStyleClass().setAll("status-muted");
    }

    private static final class LigneSaisieVente {
        private final Label number;
        private final SelecteurRecherche<Medicament> product;
        private final TextField quantity;
        private final Label details;
        private final Button remove;

        private LigneSaisieVente(Label number, SelecteurRecherche<Medicament> product, TextField quantity,
                                 Label details, Button remove) {
            this.number = number;
            this.product = product;
            this.quantity = quantity;
            this.details = details;
            this.remove = remove;
        }
    }

    private static final class LigneSaisieAppro {
        private final Label number;
        private final SelecteurRecherche<Medicament> product;
        private final TextField quantity;
        private final TextField cost;
        private final Button remove;
        private String newMedicineName;
        private String newReference;
        private BigDecimal newSalePrice;
        private int newThreshold;
        private java.time.LocalDate newExpiry;
        private TypeProduit newType;
        private String newCategories;

        private LigneSaisieAppro(Label number, SelecteurRecherche<Medicament> product,
                                 TextField quantity, TextField cost, Button remove) {
            this.number = number; this.product = product; this.quantity = quantity;
            this.cost = cost; this.remove = remove;
        }
    }

    /** Champ de recherche filtrée pour les référentiels susceptibles de contenir beaucoup d'éléments. */
    private static final class SelecteurRecherche<T> {
        private final VBox root = new VBox(6);
        private final TextField search = new TextField();
        private final ListView<T> suggestions = new ListView<>();
        private final Label chosen = new Label();
        private final Button change = new Button("× Modifier");
        private final HBox badge = new HBox(8, chosen, change);
        private final Label empty = new Label("Aucun résultat. Essaie un autre nom ou identifiant.");
        private String emptyMessage = "Aucun résultat. Essaie un autre nom ou identifiant.";
        private List<T> options;
        private final Function<T, String> display;
        private final Function<T, String> keys;
        private Consumer<T> onChanged = ignored -> { };
        private Consumer<String> onSearchTextChanged = ignored -> { };
        private T value;

        private SelecteurRecherche(String prompt, List<T> options,
                                   Function<T, String> display, Function<T, String> keys) {
            this.options = List.copyOf(options);
            this.display = display;
            this.keys = keys;
            root.getStyleClass().add("search-selector");
            search.getStyleClass().add("lux-input");
            search.setPromptText(prompt);
            search.setPrefHeight(42);
            suggestions.getStyleClass().add("search-suggestions");
            suggestions.setMinHeight(136);
            suggestions.setPrefHeight(136);
            suggestions.setMaxHeight(136);
            suggestions.setFixedCellSize(34);
            suggestions.setVisible(false);
            suggestions.setManaged(false);
            suggestions.setCellFactory(list -> new ListCell<>() {
                { TooltipTroncature.suivre(this); }
                @Override protected void updateItem(T item, boolean emptyCell) {
                    super.updateItem(item, emptyCell);
                    setText(emptyCell || item == null ? null : SelecteurRecherche.this.display.apply(item));
                }
            });
            chosen.getStyleClass().add("customer-selection");
            change.getStyleClass().add("secondary-button");
            badge.getStyleClass().add("customer-badge");
            badge.setAlignment(Pos.CENTER_LEFT);
            badge.setVisible(false);
            badge.setManaged(false);
            HBox.setHgrow(chosen, Priority.ALWAYS);
            empty.getStyleClass().add("status-muted");
            empty.setVisible(false);
            empty.setManaged(false);
            root.getChildren().addAll(search, suggestions, empty, badge);

            search.textProperty().addListener((observable, oldText, newText) -> {
                filtrer(newText); onSearchTextChanged.accept(newText);
            });
            suggestions.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1) {
                    T selected = suggestions.getSelectionModel().getSelectedItem();
                    if (selected != null) choisir(selected);
                }
            });
            search.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.DOWN && !suggestions.getItems().isEmpty()) {
                    suggestions.getSelectionModel().selectFirst();
                    suggestions.requestFocus();
                    event.consume();
                } else if (event.getCode() == KeyCode.ENTER && !suggestions.getItems().isEmpty()) {
                    choisir(suggestions.getItems().get(0));
                    event.consume();
                }
            });
            suggestions.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ENTER) {
                    T selected = suggestions.getSelectionModel().getSelectedItem();
                    if (selected != null) choisir(selected);
                    event.consume();
                } else if (event.getCode() == KeyCode.ESCAPE) {
                    search.requestFocus();
                    event.consume();
                }
            });
            root.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) newScene.windowProperty().addListener((windowObs, oldWindow, window) -> {
                    if (window instanceof Stage stage) Platform.runLater(stage::sizeToScene);
                });
            });
            change.setOnAction(event -> clear());
        }

        private void filtrer(String queryValue) {
            String query = normaliser(queryValue);
            if (query.isBlank() || value != null) {
                suggestions.getItems().clear();
                afficher(suggestions, false);
                afficher(empty, false);
                return;
            }
            List<T> matches = options.stream()
                    .filter(item -> normaliser(keys.apply(item)).contains(query))
                    .limit(8).toList();
            suggestions.getItems().setAll(matches);
            afficher(suggestions, !matches.isEmpty());
            empty.setText(emptyMessage);
            afficher(empty, matches.isEmpty());
            if (!matches.isEmpty() && root.getScene() != null) Platform.runLater(() -> {
                if (root.getScene().getWindow() instanceof Stage stage) stage.sizeToScene();
            });
        }

        private void choisir(T item) {
            value = item;
            chosen.setText(display.apply(item));
            afficher(badge, true);
            afficher(search, false);
            afficher(suggestions, false);
            afficher(empty, false);
            onChanged.accept(value);
        }

        private void clear() {
            value = null;
            search.clear();
            afficher(badge, false);
            afficher(search, true);
            suggestions.getItems().clear();
            afficher(suggestions, false);
            afficher(empty, false);
            search.requestFocus();
            onChanged.accept(null);
        }

        private void afficher(Node node, boolean visible) {
            node.setVisible(visible);
            node.setManaged(visible);
        }

        private String normaliser(String text) {
            String value = text == null ? "" : text;
            return Normalizer.normalize(value, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT).trim();
        }

        private Node node() { return root; }
        private T getValue() { return value; }
        private String getSearchText() { return search.getText(); }
        private boolean hasSuggestions() { return !suggestions.getItems().isEmpty(); }
        private void requestFocus() { if (value == null) search.requestFocus(); else change.requestFocus(); }
        private void setOptions(List<T> options) {
            this.options = options == null ? List.of() : List.copyOf(options);
            filtrer(search.getText());
            onSearchTextChanged.accept(search.getText());
        }
        private void setOnChanged(Consumer<T> listener) { onChanged = listener == null ? ignored -> { } : listener; }
        private void setOnSearchTextChanged(Consumer<String> listener) {
            onSearchTextChanged = listener == null ? ignored -> { } : listener;
        }
        private void setEmptyMessage(String message) { emptyMessage = message; }
    }

    private void confirmer(String message, Runnable confirm) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(owner); alert.setHeaderText("Confirmer l’opération");
        alert.getDialogPane().getStylesheets().add(CSS);
        alert.showAndWait().filter(ButtonType.OK::equals).ifPresent(button -> confirm.run());
    }

    private record Column<T>(String title, Function<T, ?> value) { }
    private record OptionsAppro(List<Fournisseur> fournisseurs) { }
    private record OptionsVente(List<Client> clients, List<Medicament> medicaments) { }
}
