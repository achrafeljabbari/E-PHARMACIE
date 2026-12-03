package ma.alphapharmacie;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.Screen;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import ma.alphapharmacie.dao.TableauBordDAO;
import ma.alphapharmacie.dao.UtilisateurDAO;
import ma.alphapharmacie.dao.ApprovisionnementDAO;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.dao.VenteDAO;
import ma.alphapharmacie.dao.RapportPeriodeDAO;
import ma.alphapharmacie.config.SchemaMigrator;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.MedicamentStockFaible;
import ma.alphapharmacie.model.PerformanceEmploye;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TableauBord;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.model.RapportVentesPeriode;
import ma.alphapharmacie.model.StatistiqueProduitVendu;
import ma.alphapharmacie.model.StatistiqueCategorieVente;
import ma.alphapharmacie.service.AuthentificationService;
import ma.alphapharmacie.service.GestionApprovisionnementsService;
import ma.alphapharmacie.service.GestionVentesService;
import ma.alphapharmacie.service.RapportPeriodeService;
import ma.alphapharmacie.service.TableauBordService;
import ma.alphapharmacie.view.JavaFxModules;
import ma.alphapharmacie.view.Icones;
import ma.alphapharmacie.view.LargeurColonnes;
import ma.alphapharmacie.view.TooltipTroncature;
import ma.alphapharmacie.view.JavaFxDateRangePicker;
import java.io.InputStream;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** JavaFX application shell. Business rules and JDBC remain in the existing services and DAOs. */
public final class JavaFxApp extends Application {
    private static final String CSS = JavaFxApp.class.getResource("/ma/alphapharmacie/view/luxe.css")
            .toExternalForm();

    private final AuthentificationService authentification = new AuthentificationService(new UtilisateurDAO());
    private final TableauBordService tableauBordService = new TableauBordService(new TableauBordDAO());
    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("fr-MA"));
    private Stage stage;
    private Label loginFeedback;
    private Button loginButton;
    private Label dashboardFeedback;
    private Button refreshButton;
    private TableView<MedicamentStockFaible> stockTable;
    private TableView<ActiviteRecente> recentTable;
    private TableView<PerformanceEmploye> performanceTable;
    private Label recentFeedback;
    private VBox recentSalesFeed;
    private Timeline recentSalesTimeline;
    private StackPane pageHost;
    private Label breadcrumb;
    private Label pageTitle;
    private Label pageSubtitle;
    private Label toastMessage;
    private PauseTransition toastTimer;
    private final java.util.Map<String, Label> metricValues = new java.util.LinkedHashMap<>();
    private long indicateursRequest;
    private long activiteRequest;
    private long rapportRequest;
    private boolean sidebarCollapsed;
    private String pageActive = "dashboard";
    private Timeline sidebarAnimation;
    private SplitPane mainSplit;
    private Runnable appliquerModeSidebar;
    private boolean animationSidebar;
    private double largeurSidebarOuverte = 292;

    @Override
    public void start(Stage primaryStage) {
        chargerPolices();
        stage = primaryStage;
        stage.initStyle(StageStyle.DECORATED);
        stage.setTitle("ALPHA PHARMACIE");
        stage.setResizable(true);
        javafx.geometry.Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setMinWidth(Math.min(760, screen.getWidth() * 0.88));
        stage.setMinHeight(Math.min(560, screen.getHeight() * 0.75));
        VBox loading = new VBox(13, heading("ALPHA PHARMACIE"),
                muted("Connexion à la base de données…"));
        loading.setAlignment(Pos.CENTER);
        loading.getStyleClass().add("login-form");
        loading.setMaxWidth(410);
        stage.setScene(authScene(loading));
        installerInfobulles(stage.getScene().getRoot());
        stage.setWidth(Math.min(1180, screen.getWidth() * 0.88));
        stage.setHeight(Math.min(760, screen.getHeight() * 0.88));
        stage.centerOnScreen();
        stage.show();
        verifierPremiereInstallation();
    }

    private void verifierPremiereInstallation() {
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() throws Exception {
                SchemaMigrator.appliquer();
                return authentification.existeAuMoinsUnCompte();
            }
        };
        task.setOnSucceeded(event -> {
            if (task.getValue()) afficherConnexion(null);
            else afficherCreationAdmin();
        });
        task.setOnFailed(event -> {
            afficherConnexion("Impossible de vérifier les comptes. Vérifie la connexion à MySQL.");
            task.getException().printStackTrace(System.err);
        });
        new Thread(task, "alpha-startup-check").start();
    }

    private void afficherConnexion(String message) {
        loginFeedback = new Label(message == null ? "" : message);
        loginFeedback.getStyleClass().add("feedback-error");
        TextField login = new TextField();
        login.setPromptText("Ton identifiant");
        login.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 15px;");
        login.setPrefHeight(54);
        PasswordField password = new PasswordField();
        password.setPromptText("Ton mot de passe");
        password.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 15px;");
        password.setPrefHeight(54);
        loginButton = primaryButton("Se connecter");
        Label loginTitle = heading("Connexion");
        loginTitle.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 38px; -fx-font-weight: 600;");

        VBox card = new VBox(14,
                loginTitle, muted("Connectez-vous à votre espace de travail."),
                login, password, loginFeedback, loginButton);
        card.getStyleClass().add("login-form");
        card.setMaxWidth(460);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setOnAction(event -> connecter(login, password));
        password.setOnAction(event -> connecter(login, password));

        stage.setScene(authScene(card));
        installerInfobulles(stage.getScene().getRoot());
        stage.setTitle("Connexion — ALPHA PHARMACIE");
        login.requestFocus();
    }

    private void connecter(TextField login, PasswordField password) {
        String identifiant = login.getText();
        char[] secret = password.getText().toCharArray();
        password.clear();
        loginButton.setDisable(true);
        loginButton.setText("Connexion…");
        Task<Optional<Utilisateur>> task = new Task<>() {
            @Override protected Optional<Utilisateur> call() throws Exception {
                return authentification.authentifier(identifiant, secret);
            }
        };
        task.setOnSucceeded(event -> {
            loginButton.setDisable(false);
            loginButton.setText("Se connecter");
            if (task.getValue().isPresent()) afficherEspace(task.getValue().get());
            else loginFeedback.setText("Identifiant ou mot de passe incorrect, ou compte inactif.");
        });
        task.setOnFailed(event -> {
            loginButton.setDisable(false);
            loginButton.setText("Se connecter");
            loginFeedback.setText("Connexion à la base impossible. Vérifie MySQL.");
            task.getException().printStackTrace(System.err);
        });
        new Thread(task, "alpha-login").start();
    }

    private void afficherCreationAdmin() {
        TextField nom = new TextField(); nom.setPromptText("Nom");
        TextField prenom = new TextField(); prenom.setPromptText("Prénom");
        TextField login = new TextField(); login.setPromptText("Identifiant administrateur");
        PasswordField password = new PasswordField(); password.setPromptText("8 caractères minimum");
        PasswordField confirmation = new PasswordField(); confirmation.setPromptText("Confirmer le mot de passe");
        Label feedback = new Label("Aucun compte n’existe. Crée le premier compte ADMIN.");
        feedback.getStyleClass().add("feedback-info");
        Button create = primaryButton("Créer le compte administrateur");
        create.setMaxWidth(Double.MAX_VALUE);
        create.setOnAction(event -> {
            if (!password.getText().equals(confirmation.getText())) {
                feedback.setText("Les mots de passe ne correspondent pas.");
                feedback.getStyleClass().setAll("feedback-error");
                return;
            }
            String nomCompte = nom.getText();
            String prenomCompte = prenom.getText();
            String loginCompte = login.getText();
            char[] secret = password.getText().toCharArray();
            create.setDisable(true);
            create.setText("Création en cours…");
            Task<Void> task = new Task<>() {
                @Override protected Void call() throws Exception {
                    authentification.creerAdministrateurInitial(
                            nomCompte, prenomCompte, loginCompte, secret);
                    return null;
                }
            };
            task.setOnSucceeded(done -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION,
                        "Le compte administrateur a été créé. Connecte-toi avec cet identifiant.");
                alert.setHeaderText("Première installation terminée");
                alert.showAndWait();
                afficherConnexion(null);
            });
            task.setOnFailed(done -> {
                feedback.setText(task.getException() instanceof IllegalArgumentException
                        ? task.getException().getMessage()
                        : "La création a échoué. Vérifie les informations et la connexion MySQL.");
                feedback.getStyleClass().setAll("feedback-error");
                password.clear(); confirmation.clear();
                create.setDisable(false); create.setText("Créer le compte administrateur");
                task.getException().printStackTrace(System.err);
            });
            new Thread(task, "alpha-create-admin").start();
        });

        Label setupTitle = heading("Première installation");
        setupTitle.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 32px; -fx-font-weight: 600;");
        VBox card = new VBox(12, setupTitle,
                muted("Créez le compte qui administrera ALPHA PHARMACIE."),
                formLabel("NOM"), nom, formLabel("PRÉNOM"), prenom,
                formLabel("IDENTIFIANT"), login, formLabel("MOT DE PASSE"), password,
                formLabel("CONFIRMATION"), confirmation, feedback, create);
        card.getStyleClass().add("login-form");
        card.setMaxWidth(460);
        stage.setScene(authScene(card));
        installerInfobulles(stage.getScene().getRoot());
        stage.setTitle("Première installation — ALPHA PHARMACIE");
    }

    private Scene authScene(Node form) {
        if (form instanceof Region region) region.setMaxHeight(Region.USE_PREF_SIZE);

        VBox illustration = new VBox(16);
        illustration.getStyleClass().add("login-art");
        Label caption = new Label("ALPHA PHARMACIE · GESTION INTELLIGENTE");
        caption.getStyleClass().add("login-caption");
        Label tagline = heading("Votre pharmacie.\nEn toute maîtrise.");
        tagline.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 39px; -fx-font-weight: 700;");
        Label description = muted("Stocks, ventes, équipe et approvisionnements réunis dans un espace simple et sécurisé.");
        description.setWrapText(true);
        description.setMaxWidth(330);
        illustration.getChildren().addAll(logoImage(310), tagline, description);
        illustration.setAlignment(Pos.CENTER);

        VBox left = new VBox();
        left.getStyleClass().add("login-left");
        Label footerCaption = new Label("Une gestion plus claire, chaque jour.");
        footerCaption.getStyleClass().add("login-caption");
        Region topSpace = new Region(); VBox.setVgrow(topSpace, Priority.ALWAYS);
        Region bottomSpace = new Region(); VBox.setVgrow(bottomSpace, Priority.ALWAYS);
        left.getChildren().addAll(caption, topSpace, illustration, bottomSpace, footerCaption);

        ImageView loginLogo = logoImage(142, true);
        Label professional = new Label("Espace professionnel"); professional.getStyleClass().add("professional-label");
        HBox rightTop = new HBox(14, loginLogo, growingRegion(), professional);
        rightTop.setAlignment(Pos.CENTER_LEFT);
        rendreDeplacable(rightTop);
        Label copyright = new Label("© 2026 ALPHA PHARMACIE"); copyright.getStyleClass().add("login-footer");
        Label version = new Label("Application de gestion"); version.getStyleClass().add("login-footer");
        HBox rightFooter = new HBox(copyright, growingRegion(), version);
        BorderPane right = new BorderPane();
        right.getStyleClass().add("login-right");
        right.setPadding(new Insets(38, 46, 28, 46));
        right.setTop(rightTop);
        right.setCenter(new StackPane(form));
        right.setBottom(rightFooter);
        HBox shell = new HBox(left, right);
        shell.getStyleClass().add("login-shell");
        left.setPrefWidth(620); right.setPrefWidth(620);
        HBox.setHgrow(left, Priority.ALWAYS); HBox.setHgrow(right, Priority.ALWAYS);
        shell.setMaxWidth(1240); shell.setMaxHeight(820);

        StackPane background = new StackPane(shell);
        background.getStyleClass().add("auth-background");
        StackPane.setAlignment(shell, Pos.CENTER);
        Scene scene = new Scene(background);
        scene.getStylesheets().add(CSS);
        return scene;
    }

    private void afficherEspace(Utilisateur user) {
        if (user == null || !user.isActif()) {
            afficherConnexion("Un compte actif est nécessaire.");
            return;
        }
        // Une nouvelle session repart sur le tableau de bord. Sinon la navigation
        // pouvait conserver l'onglet choisi lors de la session précédente.
        pageActive = "dashboard";
        metricValues.clear();
        SplitPane shell = new SplitPane(creerSidebar(user), creerContenu(user));
        shell.getStyleClass().addAll("app-shell", "app-split-pane");
        shell.setDividerPositions(sidebarCollapsed ? 0.075 : Math.min(0.42, largeurSidebarOuverte / Math.max(1, stage.getWidth())));
        mainSplit = shell;
        shell.setResizableWithParent(shell.getItems().get(0), true);
        shell.setResizableWithParent(shell.getItems().get(1), true);
        shell.getDividers().get(0).positionProperty().addListener((obs, oldValue, newValue) -> {
            if (animationSidebar || shell.getWidth() <= 0) return;
            double largeur = newValue.doubleValue() * shell.getWidth();
            if (largeur < 150 && !sidebarCollapsed) setSidebarCollapsed(true, false);
            else if (largeur > 174 && sidebarCollapsed) setSidebarCollapsed(false, false);
            if (!sidebarCollapsed && largeur >= 174) largeurSidebarOuverte = Math.max(174, Math.min(460, largeur));
        });
        StackPane backdrop = new StackPane(shell);
        backdrop.getStyleClass().add("app-backdrop");
        Scene scene = new Scene(backdrop);
        scene.getStylesheets().add(CSS);
        stage.setTitle("ALPHA PHARMACIE — " + user.getRole().getLibelle());
        stage.setScene(scene);
        installerInfobulles(stage.getScene().getRoot());
        stage.centerOnScreen();
    }

    private StackPane creerSidebar(Utilisateur user) {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(sidebarCollapsed ? 92 : largeurSidebarOuverte);
        sidebar.setMinWidth(0);
        sidebar.setMaxWidth(Double.MAX_VALUE);
        sidebar.setPadding(new Insets(24, 14, 18, 14));
        sidebar.setFillWidth(true);

        ImageView brandLogo = logoImage(sidebarCollapsed ? 48 : 196, true);
        Button collapse = new Button();
        collapse.setGraphic(Icones.creer(Icones.MENU_REPLIER, 19, "sidebar-toggle-icon"));
        collapse.getStyleClass().add("sidebar-toggle");
        collapse.setTooltip(new Tooltip(sidebarCollapsed ? "Agrandir le menu" : "Réduire le menu"));
        Region brandSpacer = new Region(); HBox.setHgrow(brandSpacer, Priority.ALWAYS);
        HBox brand = new HBox(8, brandLogo, brandSpacer, collapse);
        brand.getStyleClass().add("sidebar-brand-row");
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPrefHeight(72);
        brand.setMinHeight(72);
        brand.setMaxHeight(72);
        VBox.setMargin(brand, new Insets(0, 0, 13, 0));
        Label workspace = sidebarLabel("ESPACE DE TRAVAIL");
        Label menuTitle = sidebarLabel("MENU PRINCIPAL");
        menuTitle.setPadding(new Insets(17, 8, 5, 8));
        workspace.setVisible(!sidebarCollapsed); workspace.setManaged(!sidebarCollapsed);
        menuTitle.setVisible(!sidebarCollapsed); menuTitle.setManaged(!sidebarCollapsed);

        VBox nav = new VBox(5);
        List<Label> navLabels = new ArrayList<>();
        List<HBox> navRows = new ArrayList<>();
        List<Node> navIcons = new ArrayList<>();
        List<Button> navButtons = new ArrayList<>();
        for (NavItem item : navigation(user.getRole())) {
            Button button = new Button();
            button.getStyleClass().addAll("nav-button");
            Node icon = Icones.estConnue(item.icon())
                    ? Icones.creer(item.icon(), 21, "nav-svg-icon")
                    : navGlyph(item.icon());
            navIcons.add(icon);
            Label text = new Label(item.label()); text.getStyleClass().add("nav-label");
            navLabels.add(text);
            HBox row = new HBox(12, icon, text);
            navRows.add(row);
            row.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
            button.setGraphic(row);
            button.setMaxWidth(Double.MAX_VALUE);
            navButtons.add(button);
            if (sidebarCollapsed) {
                text.setVisible(false); text.setManaged(false);
                button.setTooltip(new Tooltip(item.label()));
                button.setStyle("-fx-alignment: center; -fx-padding: 0;");
            }
            if (item.id().equals(pageActive)) button.getStyleClass().add("active");
            button.setOnAction(event -> {
                for (Node child : nav.getChildren()) child.getStyleClass().remove("active");
                button.getStyleClass().add("active");
                pageActive = item.id();
                afficherPage(item.id(), user);
            });
            nav.getChildren().add(button);
        }
        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        Button logout = new Button(sidebarCollapsed ? "" : "Se déconnecter");
        logout.setGraphic(Icones.creer(Icones.DECONNEXION, 16, "logout-svg-icon"));
        logout.setGraphicTextGap(9);
        logout.getStyleClass().add("logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        if (sidebarCollapsed) {
            logout.setTooltip(new Tooltip("Se déconnecter"));
            logout.setStyle("-fx-alignment: center; -fx-padding: 10 0;");
        }
        logout.setOnAction(event -> afficherConnexion(null));
        VBox identity = new VBox(2, whiteRole(user.getPrenom() + " " + user.getNom()), paleBrand(user.getRole().getLibelle()));
        identity.setVisible(!sidebarCollapsed); identity.setManaged(!sidebarCollapsed);
        HBox profile = new HBox(10, avatar(initiales(user)), identity);
        profile.getStyleClass().add("profile-block");
        profile.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        VBox.setMargin(profile, new Insets(7, 0, 3, 0));

        appliquerModeSidebar = () -> {
                boolean compact = sidebarCollapsed;
                collapse.setTooltip(new Tooltip(compact ? "Agrandir le menu" : "Réduire le menu"));
                brandLogo.setFitWidth(compact ? 42 : 196);
                brandLogo.setVisible(!compact); brandLogo.setManaged(!compact);
                brand.setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
                brandSpacer.setVisible(!compact); brandSpacer.setManaged(!compact);
                collapse.setMinWidth(compact ? 38 : 36);
                workspace.setVisible(!compact); workspace.setManaged(!compact);
                menuTitle.setVisible(!compact); menuTitle.setManaged(!compact);
                identity.setVisible(!compact); identity.setManaged(!compact);
                profile.setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
                logout.setText(compact ? "" : "Se déconnecter");
                logout.setTooltip(compact ? new Tooltip("Se déconnecter") : null);
                logout.setStyle(compact ? "-fx-alignment: center; -fx-padding: 10 0;" : null);
                for (int i = 0; i < navLabels.size(); i++) {
                    Label label = navLabels.get(i);
                    label.setVisible(!compact); label.setManaged(!compact);
                    navRows.get(i).setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
                    navIcons.get(i).setScaleX(compact ? 1.15 : 1.0);
                    navIcons.get(i).setScaleY(compact ? 1.15 : 1.0);
                    Button navButton = navButtons.get(i);
                    navButton.setTooltip(compact ? new Tooltip(navigation(user.getRole()).get(i).label()) : null);
                    navButton.getStyleClass().remove("nav-collapsed");
                    if (compact) navButton.getStyleClass().add("nav-collapsed");
                    navButton.setStyle(compact ? "-fx-alignment: center; -fx-padding: 0;" : null);
                }
        };
        collapse.setOnAction(event -> setSidebarCollapsed(!sidebarCollapsed, true));

        sidebar.getChildren().addAll(brand, workspace, menuTitle, nav, spacer, logout, profile);
        StackPane sidebarFrame = new StackPane(sidebar);
        sidebarFrame.getStyleClass().add("sidebar-frame");
        sidebarFrame.setPickOnBounds(false);
        sidebarFrame.setMinWidth(92);
        sidebarFrame.setPrefWidth(sidebarCollapsed ? 92 : largeurSidebarOuverte);
        sidebarFrame.setMaxWidth(460);
        sidebarFrame.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            if (animationSidebar) return;
            if (newWidth.doubleValue() < 150 && !sidebarCollapsed) setSidebarCollapsed(true, false);
            else if (newWidth.doubleValue() > 174 && sidebarCollapsed) setSidebarCollapsed(false, false);
            if (!sidebarCollapsed && newWidth.doubleValue() >= 174)
                largeurSidebarOuverte = Math.max(174, Math.min(460, newWidth.doubleValue()));
        });
        return sidebarFrame;
    }

    private void setSidebarCollapsed(boolean compact, boolean animated) {
        if (sidebarCollapsed == compact) return;
        sidebarCollapsed = compact;
        if (appliquerModeSidebar != null && (!animated || !compact)) appliquerModeSidebar.run();
        if (!animated || mainSplit == null || mainSplit.getDividers().isEmpty()) {
            if (appliquerModeSidebar != null) appliquerModeSidebar.run();
            return;
        }
        if (sidebarAnimation != null) sidebarAnimation.stop();
        double width = compact ? 92 : largeurSidebarOuverte;
        double splitWidth = Math.max(1, mainSplit.getWidth());
        double position = Math.max(0.06, Math.min(0.46, width / splitWidth));
        animationSidebar = true;
        sidebarAnimation = new Timeline(new KeyFrame(Duration.millis(240),
                new KeyValue(mainSplit.getDividers().get(0).positionProperty(), position)));
        sidebarAnimation.setOnFinished(event -> {
            animationSidebar = false;
            if (appliquerModeSidebar != null) appliquerModeSidebar.run();
        });
        sidebarAnimation.play();
    }

    private VBox creerContenu(Utilisateur user) {
        VBox content = new VBox(24);
        content.getStyleClass().add("content-area");
        content.setPadding(new Insets(20, 24, 18, 24));
        HBox header = new HBox(16);
        header.getStyleClass().add("topbar");
        header.setAlignment(Pos.CENTER_LEFT);
        breadcrumb = eyebrow("ALPHA PHARMACIE  /  ACCUEIL");
        breadcrumb.setVisible(false);
        breadcrumb.setManaged(false);
        pageTitle = heading("Tableau de bord");
        pageSubtitle = muted(sousTitre(user.getRole()));
        pageSubtitle.setVisible(false);
        pageSubtitle.setManaged(false);
        VBox titleBlock = new VBox(pageTitle);
        titleBlock.setMinWidth(0);
        pageTitle.setWrapText(true);
        pageSubtitle.setWrapText(true);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);
        header.getChildren().add(titleBlock);
        rendreDeplacable(header);

        pageHost = new StackPane();
        VBox.setVgrow(pageHost, Priority.ALWAYS);
        HBox footer = new HBox();
        footer.getStyleClass().add("footer");
        footer.getChildren().addAll(new Label("© 2026 ALPHA PHARMACIE"),
                new Label("Espace " + user.getRole().getLibelle()));
        Region grow = new Region(); HBox.setHgrow(grow, Priority.ALWAYS);
        footer.getChildren().add(1, grow);
        content.getChildren().addAll(header, pageHost, footer);
        afficherPage("dashboard", user);
        return content;
    }

    private void afficherPage(String id, Utilisateur user) {
        pageActive = id;
        if (recentSalesTimeline != null) recentSalesTimeline.stop();
        Node page;
        if ("dashboard".equals(id)) {
            breadcrumb.setText("ALPHA PHARMACIE  /  ACCUEIL");
            pageTitle.setText("Tableau de bord");
            pageSubtitle.setText(sousTitre(user.getRole()));
            page = creerDashboard(user);
            chargerIndicateurs(user);
            chargerActivite(user);
            if (user.getRole() == Role.ADMIN) {
                recentSalesTimeline = new Timeline(new KeyFrame(Duration.seconds(8), event -> chargerActivite(user)));
                recentSalesTimeline.setCycleCount(Timeline.INDEFINITE);
                recentSalesTimeline.play();
            }
        } else {
            NavItem selected = navigation(user.getRole()).stream().filter(item -> item.id().equals(id)).findFirst().orElse(null);
            breadcrumb.setText("ALPHA PHARMACIE  /  " + (selected == null ? id : selected.label().toUpperCase(Locale.ROOT)));
            pageTitle.setText(selected == null ? "Espace de travail" : selected.label());
            pageSubtitle.setText("Consultez et mettez à jour les informations de votre pharmacie.");
            page = new JavaFxModules(user, stage,
                    () -> { chargerIndicateurs(user); chargerActivite(user); }, this::afficherToast).page(id);
        }
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("dashboard-scroll");
        pageHost.getChildren().setAll(scroll);
        installerInfobulles(scroll);
    }

    private void afficherToast(String message) {
        if (pageHost == null || message == null || message.isBlank()) return;
        if (toastMessage == null) {
            toastMessage = new Label();
            toastMessage.getStyleClass().add("app-toast");
            toastMessage.setWrapText(true);
            toastMessage.setMaxWidth(560);
            StackPane.setAlignment(toastMessage, Pos.TOP_CENTER);
            StackPane.setMargin(toastMessage, new Insets(16, 18, 0, 18));
            toastMessage.setOnMouseClicked(event -> pageHost.getChildren().remove(toastMessage));
            toastTimer = new PauseTransition(Duration.seconds(5));
            toastTimer.setOnFinished(event -> pageHost.getChildren().remove(toastMessage));
        }
        toastMessage.setText("⚠   " + message + "     ×");
        if (!pageHost.getChildren().contains(toastMessage)) pageHost.getChildren().add(toastMessage);
        installerInfobulles(toastMessage);
        toastTimer.playFromStart();
    }

    private VBox creerDashboard(Utilisateur user) {
        Label feedback = new Label("Chargement des données de la pharmacie…");
        feedback.getStyleClass().add("status-muted");
        dashboardFeedback = feedback;
        refreshButton = new Button("Actualiser");
        refreshButton.setGraphic(Icones.creer(Icones.ACTUALISER, 16, "button-svg-icon"));
        refreshButton.setGraphicTextGap(8);
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(event -> { chargerIndicateurs(user); chargerActivite(user); });
        Label dashboardTitle = sectionTitle("Vue d’ensemble");
        Label dashboardSub = muted("Les chiffres clés et les éléments à surveiller au quotidien.");
        VBox heading = new VBox(4, dashboardTitle, dashboardSub);
        HBox titleRow = new HBox(10, heading, growingRegion(), refreshButton);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        GridPane cards = new GridPane();
        cards.setHgap(15); cards.setVgap(15);
        List<MetricDef> definitions = indicateurs(user.getRole());
        List<Node> metricCards = definitions.stream().map(this::metricCard).map(node -> (Node) node).toList();
        int[] activeColumns = {0};
        Runnable layoutCards = () -> {
            int columns = cards.getWidth() >= 1120 && metricCards.size() == 5 ? 5
                    : cards.getWidth() >= 900 ? 4
                    : cards.getWidth() >= 540 ? 2 : 1;
            if (columns == activeColumns[0]) return;
            activeColumns[0] = columns;
            cards.getChildren().clear();
            cards.getColumnConstraints().clear();
            for (int c = 0; c < columns; c++) {
                ColumnConstraints constraint = new ColumnConstraints();
                constraint.setPercentWidth(100.0 / columns);
                constraint.setHgrow(Priority.ALWAYS);
                cards.getColumnConstraints().add(constraint);
            }
            for (int i = 0; i < metricCards.size(); i++) {
                cards.add(metricCards.get(i), i % columns, i / columns);
            }
        };
        cards.widthProperty().addListener((observable, oldWidth, newWidth) -> layoutCards.run());
        Platform.runLater(layoutCards);

        VBox stockPanel = null;
        if (user.getRole() == Role.ADMIN) {
            stockTable = creerTableStocks();
            stockPanel = new VBox(13,
                    new HBox(8, sectionTitle("À surveiller — stocks faibles"), growingRegion(),
                            muted("Sous le seuil minimum")), stockTable);
            stockPanel.getStyleClass().add("panel");
            stockPanel.setPadding(new Insets(20));
        } else stockTable = null;
        recentTable = creerTableActivite(user.getRole());
        recentFeedback = new Label("Chargement des opérations récentes…");
        recentFeedback.getStyleClass().add("status-muted");
        String recentTitle = "Ventes récentes";
        VBox recentPanel;
        if (user.getRole() == Role.ADMIN) {
            recentSalesFeed = new VBox(10);
            recentSalesFeed.setFillWidth(true);
            ScrollPane feedScroll = new ScrollPane(recentSalesFeed);
            feedScroll.setFitToWidth(true); feedScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            feedScroll.setPrefViewportHeight(410); feedScroll.setMinHeight(250);
            feedScroll.getStyleClass().add("dashboard-scroll");
            recentPanel = new VBox(13,
                    new HBox(8, sectionTitle("Ventes récentes"), growingRegion(), muted("Mise à jour en direct")),
                    feedScroll, recentFeedback);
        } else {
            recentPanel = new VBox(13,
                    new HBox(8, sectionTitle(recentTitle), growingRegion(), muted("Dernières opérations")),
                    recentTable, recentFeedback);
        }
        recentPanel.getStyleClass().add("panel");
        recentPanel.setPadding(new Insets(20));
        GridPane lowerPanels = new GridPane();
        lowerPanels.setHgap(16);
        lowerPanels.setVgap(16);
        VBox weakStockPanel = stockPanel;
        Runnable layoutPanels = () -> {
            lowerPanels.getChildren().clear();
            lowerPanels.getColumnConstraints().clear();
            lowerPanels.getRowConstraints().clear();
            boolean sideBySide = lowerPanels.getWidth() >= 1120;
            boolean admin = user.getRole() == Role.ADMIN;
            int columns = admin && sideBySide ? 2 : 1;
            for (int column = 0; column < columns; column++) {
                ColumnConstraints constraint = new ColumnConstraints();
                constraint.setPercentWidth(admin && sideBySide
                        ? (column == 0 ? 64 : 36) : 100.0 / columns);
                constraint.setHgrow(Priority.ALWAYS);
                lowerPanels.getColumnConstraints().add(constraint);
            }
            if (admin && sideBySide) {
                lowerPanels.add(weakStockPanel, 0, 0);
                lowerPanels.add(recentPanel, 1, 0);
            } else if (admin) {
                lowerPanels.add(weakStockPanel, 0, 0);
                lowerPanels.add(recentPanel, 0, 1);
            } else lowerPanels.add(recentPanel, 0, 0);
        };
        lowerPanels.widthProperty().addListener((observable, oldWidth, newWidth) -> layoutPanels.run());
        Platform.runLater(layoutPanels);
        if (stockPanel != null) stockPanel.setMinWidth(0);
        recentPanel.setMinWidth(0);
        VBox box = new VBox(18, titleRow, cards, lowerPanels, feedback);
        if (user.getRole() == Role.ADMIN) {
            performanceTable = creerTablePerformances();
            VBox performancePanel = new VBox(13,
                    new HBox(8, sectionTitle("Performance de l’équipe"), growingRegion(),
                            muted("Ventes, chiffre d’affaires et clients par utilisateur")), performanceTable);
            performancePanel.getStyleClass().add("panel");
            performancePanel.setPadding(new Insets(20));
            box.getChildren().add(2, performancePanel);
            box.getChildren().add(creerRapportPeriode(user));
        }
        box.setPadding(new Insets(0, 2, 5, 2));
        return box;
    }

    private VBox creerRapportPeriode(Utilisateur user) {
        JavaFxDateRangePicker periode = new JavaFxDateRangePicker();
        periode.setRange(LocalDate.now(), LocalDate.now());
        Button day = new Button("Aujourd’hui");
        Button week = new Button("7 jours");
        Button month = new Button("30 jours");
        Button apply = new Button("Afficher la période");
        apply.getStyleClass().add("primary-button");
        apply.setMinWidth(210); apply.setPrefWidth(230);
        day.getStyleClass().add("secondary-button"); week.getStyleClass().add("secondary-button");
        month.getStyleClass().add("secondary-button");
        for (Button button : new Button[]{day, week, month, apply}) {
            button.setMinHeight(44); button.setPrefHeight(44);
        }
        VBox summary = new VBox(10);
        summary.setFillWidth(true);
        TableView<Vente> history = new TableView<>();
        history.getStyleClass().add("lux-table");
        history.setPlaceholder(new Label("Aucune activité pour cette période."));
        history.getColumns().addAll(
                colonneVenteRapport("RÉF.", sale -> "VTE-" + sale.id()),
                colonneVenteRapport("DATE", sale -> sale.date() == null ? "—"
                        : sale.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))),
                colonneVenteRapport("CLIENT", sale -> sale.nomClient() == null ? "Client comptoir" : sale.nomClient()),
                colonneVenteRapport("MONTANT", sale -> money(sale.montantTotal())),
                colonneVenteRapport("STATUT", Vente::statut),
                colonneVenteRapport("VALIDÉE PAR (LOGIN)", Vente::loginUtilisateur));
        history.setPrefHeight(260);
        LargeurColonnes.suivre(history);
        TableView<StatistiqueProduitVendu> bestSellers = new TableView<>();
        bestSellers.getStyleClass().add("lux-table");
        bestSellers.getColumns().addAll(
                colonneRapport("MÉDICAMENT", StatistiqueProduitVendu::medicament),
                colonneRapport("CATÉGORIE", row -> row.categories() == null || row.categories().isBlank() ? "—" : row.categories()),
                colonneRapport("UNITÉS VENDUES", row -> Long.toString(row.unites())),
                colonneRapport("CHIFFRE D’AFFAIRES", row -> money(row.chiffreAffaires())));
        bestSellers.setPrefHeight(260);
        LargeurColonnes.suivre(bestSellers);
        TableView<StatistiqueCategorieVente> categorySales = new TableView<>();
        categorySales.getStyleClass().add("lux-table");
        categorySales.getColumns().addAll(
                colonneCategorie("CATÉGORIE", StatistiqueCategorieVente::categorie),
                colonneCategorie("UNITÉS VENDUES", row -> Long.toString(row.unites())),
                colonneCategorie("CHIFFRE D’AFFAIRES", row -> money(row.chiffreAffaires())));
        categorySales.setPrefHeight(260);
        LargeurColonnes.suivre(categorySales);
        Label reportStatus = muted("Sélectionne un jour ou une période pour afficher son historique.");
        Button[] controls = {day, week, month, apply};
        Runnable[] load = {() -> {
            LocalDate start = periode.getStart(), end = periode.getEnd();
            controls[3].setDisable(true);
            long request = ++rapportRequest;
            Task<RapportVentesPeriode> task = new Task<>() {
                @Override protected RapportVentesPeriode call() throws Exception {
                    return new RapportPeriodeService(new RapportPeriodeDAO()).charger(user, start, end);
                }
            };
            task.setOnSucceeded(event -> {
                if (request != rapportRequest) return;
                controls[3].setDisable(false);
                RapportVentesPeriode report = task.getValue();
                summary.getChildren().setAll(new HBox(12,
                        carteRapport("Ventes validées", Long.toString(report.ventesValidees())),
                        carteRapport("Chiffre d’affaires", money(report.chiffreAffaires())),
                        carteRapport("Activités", Integer.toString(report.activites().size()))));
                List<ActiviteRecente> entries = report.activites().stream().map(vente -> activiteVente(vente)).toList();
                List<Vente> rows = report.activites();
                history.getItems().setAll(rows);
                bestSellers.getItems().setAll(report.meilleuresVentes());
                categorySales.getItems().setAll(report.categories());
                reportStatus.setText("Période du " + start.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " au " + end.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " · " + report.ventesValidees() + " vente(s) validée(s), "
                        + entries.size() + " activité(s) au total.");
            });
            task.setOnFailed(event -> {
                if (request != rapportRequest) return;
                controls[3].setDisable(false);
                reportStatus.setText(task.getException() == null ? "Impossible de charger cette période."
                        : task.getException().getMessage());
            });
            Thread worker = new Thread(task, "alpha-dashboard-period-report"); worker.setDaemon(true); worker.start();
        }};
        periode.setOnRangeChanged(selected -> load[0].run());
        day.setOnAction(event -> periode.setRange(LocalDate.now(), LocalDate.now()));
        week.setOnAction(event -> periode.setRange(LocalDate.now().minusDays(6), LocalDate.now()));
        month.setOnAction(event -> periode.setRange(LocalDate.now().minusDays(29), LocalDate.now()));
        apply.setOnAction(event -> load[0].run());
        HBox presets = new HBox(12, day, week, month);
        presets.setAlignment(Pos.CENTER);
        presets.setMaxWidth(Double.MAX_VALUE);
        Region flexible = new Region();
        HBox.setHgrow(flexible, Priority.ALWAYS);
        HBox dateActions = new HBox(16, periode, flexible, apply);
        dateActions.setAlignment(Pos.BOTTOM_LEFT);
        VBox range = new VBox(14, dateActions, presets);
        range.setAlignment(Pos.CENTER_LEFT);
        range.setFillWidth(true);
        range.setMaxWidth(Double.MAX_VALUE);
        HBox applyRow = new HBox(apply);
        applyRow.setAlignment(Pos.CENTER_RIGHT);
        Runnable arrangerFiltres = () -> {
            boolean compact = range.getWidth() < periode.prefWidth(-1) + apply.prefWidth(-1) + 16;
            if (compact) {
                dateActions.getChildren().setAll(periode);
                range.getChildren().setAll(dateActions, applyRow, presets);
            } else {
                dateActions.getChildren().setAll(periode, flexible, apply);
                range.getChildren().setAll(dateActions, presets);
            }
        };
        range.widthProperty().addListener((obs, oldWidth, newWidth) -> Platform.runLater(arrangerFiltres));
        Platform.runLater(arrangerFiltres);
        VBox historyPanel = new VBox(10, titreAvecIcone(Icones.HISTORIQUE_ACTIVITE, "Historique des activités"), history);
        historyPanel.getStyleClass().add("panel"); historyPanel.setPadding(new Insets(16));
        VBox bestPanel = new VBox(10, titreAvecIcone(Icones.BEST_SELLER, "Meilleures ventes"), bestSellers);
        bestPanel.getStyleClass().add("panel"); bestPanel.setPadding(new Insets(16));
        VBox categoryPanel = new VBox(10, titreAvecIcone(Icones.CATEGORIE, "Catégories les plus vendues"), categorySales);
        categoryPanel.getStyleClass().add("panel"); categoryPanel.setPadding(new Insets(16));
        VBox panel = new VBox(15, new HBox(10, sectionTitle("Calendrier d’activité"), growingRegion()),
                muted("Choisis une seule journée ou une période. L’historique inclut les ventes validées, en cours et annulées."),
                range, summary, historyPanel, bestPanel, categoryPanel, reportStatus);
        panel.getStyleClass().add("panel"); panel.setPadding(new Insets(20));
        load[0].run();
        return panel;
    }

    private VBox carteRapport(String title, String value) {
        Label label = muted(title); Label number = sectionTitle(value);
        VBox card = new VBox(8, label, number); card.getStyleClass().add("metric-card");
        card.setPadding(new Insets(14)); HBox.setHgrow(card, Priority.ALWAYS); return card;
    }

    private HBox titreAvecIcone(String icone, String titre) {
        HBox heading = new HBox(9, Icones.creer(icone, 21, "report-heading-icon"), sectionTitle(titre));
        heading.setAlignment(Pos.CENTER_LEFT);
        return heading;
    }

    private <T> TableColumn<T, String> colonneRapport(String title, java.util.function.Function<T, String> value) {
        TableColumn<T, String> column = colonneAvecTitre(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(this::celluleAvecAide);
        return column;
    }

    private <T> TableColumn<T, String> colonneCategorie(String title, java.util.function.Function<T, String> value) {
        TableColumn<T, String> column = colonneAvecTitre(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(this::celluleAvecAide);
        return column;
    }

    private TableColumn<Vente, String> colonneVenteRapport(String title,
                                                            java.util.function.Function<Vente, String> value) {
        TableColumn<Vente, String> column = colonneAvecTitre(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(this::celluleAvecAide);
        return column;
    }

    private VBox metricCard(MetricDef definition) {
        VBox card = new VBox(12);
        card.getStyleClass().addAll("metric-card", definition.style());
        Label title = new Label(definition.title());
        title.getStyleClass().add("metric-title");
        title.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 13px; -fx-font-weight: 500;");
        title.setWrapText(true);
        Node icon = Icones.estConnue(definition.icon())
                ? Icones.creer(definition.icon(), 20, "metric-svg-icon")
                : new Label(definition.icon());
        icon.getStyleClass().add("metric-icon");
        HBox top = new HBox(8, title, growingRegion(), icon);
        top.setAlignment(Pos.CENTER_LEFT);
        Label value = new Label("—");
        value.getStyleClass().add("metric-value");
        value.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 27px; -fx-font-weight: 600;");
        metricValues.put(definition.key(), value);
        Label note = new Label(definition.note());
        note.getStyleClass().add("metric-note");
        note.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 12px; -fx-font-weight: 400;");
        note.setWrapText(true);
        card.getChildren().addAll(top, value, note);
        return card;
    }

    private TableView<MedicamentStockFaible> creerTableStocks() {
        TableView<MedicamentStockFaible> table = new TableView<>();
        table.getStyleClass().add("lux-table");
        table.setPlaceholder(new Label("Aucun médicament sous le seuil minimum."));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        TableColumn<MedicamentStockFaible, Number> id = colonneAvecTitre("ID");
        id.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().id()));
        TableColumn<MedicamentStockFaible, String> name = colonneAvecTitre("MÉDICAMENT");
        name.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().nom()));
        TableColumn<MedicamentStockFaible, String> type = colonneAvecTitre("TYPE");
        type.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().type()));
        TableColumn<MedicamentStockFaible, Number> quantity = colonneAvecTitre("QUANTITÉ");
        quantity.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().quantiteDisponible()));
        TableColumn<MedicamentStockFaible, Number> minimum = colonneAvecTitre("SEUIL");
        minimum.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().seuilMinimum()));
        TableColumn<MedicamentStockFaible, Number> missing = colonneAvecTitre("UNITÉS MANQUANTES");
        missing.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(
                cell.getValue().seuilMinimum() - cell.getValue().quantiteDisponible()));
        id.setCellFactory(this::celluleAvecAide);
        name.setCellFactory(this::celluleAvecAide);
        type.setCellFactory(this::celluleAvecAide);
        quantity.setCellFactory(this::celluleAvecAide);
        minimum.setCellFactory(this::celluleAvecAide);
        missing.setCellFactory(this::celluleAvecAide);
        id.setPrefWidth(85); id.setMinWidth(75);
        name.setPrefWidth(220); name.setMinWidth(180);
        type.setPrefWidth(140); type.setMinWidth(120);
        quantity.setPrefWidth(115); quantity.setMinWidth(100);
        minimum.setPrefWidth(105); minimum.setMinWidth(90);
        missing.setPrefWidth(185); missing.setMinWidth(165);
        table.getColumns().add(id);
        table.getColumns().add(name);
        table.getColumns().add(type);
        table.getColumns().add(quantity);
        table.getColumns().add(minimum);
        table.getColumns().add(missing);
        table.setPrefHeight(280);
        LargeurColonnes.suivre(table);
        return table;
    }

    private TableView<ActiviteRecente> creerTableActivite(Role role) {
        TableView<ActiviteRecente> table = new TableView<>();
        table.getStyleClass().add("lux-table");
        table.setPlaceholder(new Label("Aucune opération récente."));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(colonneActivite("RÉF.", ActiviteRecente::reference));
        table.getColumns().add(colonneActivite("DATE", ActiviteRecente::date));
        table.getColumns().add(colonneActivite("DÉTAIL", ActiviteRecente::detail));
        table.getColumns().add(colonneActivite("MONTANT", ActiviteRecente::montant));
        table.getColumns().add(colonneActivite("ÉTAT", ActiviteRecente::statut));
        if (role == Role.ADMIN) table.getColumns().add(colonneActivite("RÉALISÉE PAR", ActiviteRecente::utilisateur));
        table.getColumns().get(0).setPrefWidth(125);
        table.getColumns().get(1).setPrefWidth(155);
        table.getColumns().get(2).setPrefWidth(230);
        table.getColumns().get(3).setPrefWidth(140);
        table.getColumns().get(4).setPrefWidth(135);
        table.setPrefHeight(280);
        LargeurColonnes.suivre(table);
        return table;
    }

    private TableColumn<ActiviteRecente, String> colonneActivite(String title,
                                                                 java.util.function.Function<ActiviteRecente, String> value) {
        TableColumn<ActiviteRecente, String> column = colonneAvecTitre(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(this::celluleAvecAide);
        return column;
    }

    private TableView<PerformanceEmploye> creerTablePerformances() {
        TableView<PerformanceEmploye> table = new TableView<>();
        table.getStyleClass().add("lux-table");
        table.setPlaceholder(new Label("Aucune activité enregistrée pour l’équipe."));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(colonnePerformance("EMPLOYÉ", PerformanceEmploye::nom));
        table.getColumns().add(colonnePerformance("RÔLE", p -> libelleRole(p.role())));
        TableColumn<PerformanceEmploye, String> ventes = colonnePerformance(
                "NOMBRE DE VENTES", p -> Long.toString(p.nombreVentes()));
        ventes.setComparator((gauche, droite) -> Long.compare(Long.parseLong(gauche), Long.parseLong(droite)));
        ventes.setSortType(TableColumn.SortType.DESCENDING);
        table.getColumns().add(ventes);
        table.getColumns().add(colonnePerformance("CHIFFRE D’AFFAIRES", p -> money(p.chiffreAffaires())));
        table.getColumns().add(colonnePerformance("CLIENTS ENREGISTRÉS", p -> Long.toString(p.clientsEnregistres())));
        TableColumn<PerformanceEmploye, Void> details = colonneAvecTitre("DÉTAILS");
        details.setCellFactory(ignored -> new TableCell<>() {
            private final Button button = new Button("Voir détails");
            {
                button.getStyleClass().add("secondary-button");
                button.setOnAction(event -> {
                    PerformanceEmploye employee = getTableRow() == null ? null : getTableRow().getItem();
                    if (employee == null) return;
                    Alert alert = new Alert(Alert.AlertType.INFORMATION,
                            "Rôle : " + libelleRole(employee.role())
                                    + "\nVentes validées : " + employee.nombreVentes()
                                    + "\nChiffre d’affaires : " + money(employee.chiffreAffaires())
                                    + "\nClients enregistrés : " + employee.clientsEnregistres(), ButtonType.OK);
                    alert.initOwner(stage); alert.setTitle("Statistiques de l’employé");
                    alert.setHeaderText(employee.nom());
                    if (!stage.getScene().getStylesheets().isEmpty())
                        alert.getDialogPane().getStylesheets().add(stage.getScene().getStylesheets().get(0));
                    alert.getDialogPane().getStyleClass().add("lux-dialog");
                    alert.showAndWait();
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty); setGraphic(empty ? null : button);
            }
        });
        table.getColumns().add(details);
        table.getSortOrder().add(ventes);
        table.setPrefHeight(280);
        LargeurColonnes.suivre(table);
        return table;
    }

    private TableColumn<PerformanceEmploye, String> colonnePerformance(String title,
            java.util.function.Function<PerformanceEmploye, String> value) {
        TableColumn<PerformanceEmploye, String> column = colonneAvecTitre(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(this::celluleAvecAide);
        return column;
    }

    private String money(java.math.BigDecimal value) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("fr-MA"))
                .format(value == null ? java.math.BigDecimal.ZERO : value);
    }

    private String libelleRole(String role) {
        return switch (role) {
            case "ADMIN" -> "Administrateur";
            case "ASSISTANT_PHARMACIEN" -> "Pharmacien";
            case "CAISSIER" -> "Caissier";
            default -> role;
        };
    }

    private <S, T> TableColumn<S, T> colonneAvecTitre(String title) {
        TableColumn<S, T> column = new TableColumn<>();
        Label header = new Label(title);
        header.getStyleClass().add("table-heading");
        TooltipTroncature.suivre(header);
        column.setGraphic(header);
        return column;
    }

    private <S, T> TableCell<S, T> celluleAvecAide(TableColumn<S, T> column) {
        return new TableCell<>() {
            { TooltipTroncature.suivre(this); }
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        };
    }

    private void chargerActivite(Utilisateur user) {
        long request = ++activiteRequest;
        Task<List<ActiviteRecente>> task = new Task<>() {
            @Override protected List<ActiviteRecente> call() throws Exception {
                GestionVentesService service = new GestionVentesService(new VenteDAO(), new ClientDAO(), new MedicamentDAO());
                return service.lister(user, "").stream().limit(5)
                        .map(JavaFxApp.this::activiteVente).toList();
            }
        };
        task.setOnSucceeded(event -> {
            if (request != activiteRequest) return;
            recentTable.getItems().setAll(task.getValue());
            recentFeedback.setText(task.getValue().size() + " opération(s) récente(s).");
            if (user.getRole() == Role.ADMIN && recentSalesFeed != null) {
                recentSalesFeed.getChildren().setAll(task.getValue().stream()
                        .map(this::carteVenteRecente).toList());
            }
        });
        task.setOnFailed(event -> {
            if (request != activiteRequest) return;
            recentFeedback.setText("Impossible de charger l’activité.");
            task.getException().printStackTrace(System.err);
        });
        Thread worker = new Thread(task, "alpha-dashboard-activity"); worker.setDaemon(true); worker.start();
    }

    private ActiviteRecente activiteVente(Vente vente) {
        String date = vente.date() == null ? "—" : vente.date().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
        return new ActiviteRecente("VTE-" + vente.id(), date,
                vente.nomClient() == null ? "Client comptoir" : vente.nomClient(),
                vente.montantTotal().setScale(2).toPlainString() + " DH", vente.statut(), vente.loginUtilisateur(),
                vente.fournisseurs() == null ? "—" : vente.fournisseurs());
    }

    private VBox carteVenteRecente(ActiviteRecente sale) {
        Label reference = new Label(sale.reference());
        reference.getStyleClass().add("metric-title");
        Label detail = new Label(sale.detail());
        detail.getStyleClass().add("muted"); detail.setWrapText(true);
        Label amount = new Label(sale.montant());
        amount.getStyleClass().add("metric-value");
        Label status = new Label(sale.statut() + "  ·  " + sale.date());
        status.getStyleClass().add("status-muted");
        Label validator = new Label("Validée par : " + (sale.utilisateur() == null || sale.utilisateur().isBlank()
                ? "Identifiant indisponible" : sale.utilisateur()));
        validator.getStyleClass().add("status-muted");
        HBox top = new HBox(8, reference, growingRegion(), amount);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(7, top, detail, status, validator);
        card.getStyleClass().add("metric-card");
        card.setPadding(new Insets(12, 14, 12, 14));
        return card;
    }

    private ActiviteRecente activiteApprovisionnement(Approvisionnement order) {
        String date = order.date() == null ? "—" : order.date().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
        return new ActiviteRecente("APP-" + order.id(), date, order.nomFournisseur(),
                order.montantTotal().setScale(2).toPlainString() + " DH", order.statut(), "", order.nomFournisseur());
    }

    private void chargerIndicateurs(Utilisateur user) {
        long request = ++indicateursRequest;
        refreshButton.setDisable(true);
        dashboardFeedback.setText("Chargement des données de la pharmacie…");
        Task<TableauBord> task = new Task<>() {
            @Override protected TableauBord call() throws Exception { return tableauBordService.charger(user); }
        };
        task.setOnSucceeded(event -> {
            if (request != indicateursRequest) return;
            refreshButton.setDisable(false);
            afficherIndicateurs(task.getValue());
            dashboardFeedback.setText("Mis à jour à " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        });
        task.setOnFailed(event -> {
            if (request != indicateursRequest) return;
            refreshButton.setDisable(false);
            dashboardFeedback.setText("Impossible de charger les indicateurs. Vérifie MySQL.");
            task.getException().printStackTrace(System.err);
        });
        new Thread(task, "alpha-dashboard").start();
    }

    private void afficherIndicateurs(TableauBord data) {
        afficherIndicateur("medicaments", numberFormat.format(data.nombreMedicaments()));
        afficherIndicateur("clients", numberFormat.format(data.nombreClients()));
        afficherIndicateur("fournisseurs", numberFormat.format(data.nombreFournisseurs()));
        afficherIndicateur("ventes", numberFormat.format(data.nombreVentesValidees()));
        afficherIndicateur("ca", money(data.chiffreAffaires()));
        afficherIndicateur("stocks", numberFormat.format(data.nombreStocksFaibles()));
        if (stockTable != null) stockTable.getItems().setAll(data.medicamentsStockFaible());
        if (performanceTable != null) performanceTable.getItems().setAll(data.performancesEmployes());
    }

    private void afficherIndicateur(String cle, String valeur) {
        Label indicateur = metricValues.get(cle);
        // Certains rôles n'ont pas toutes les cartes (ex. le caissier n'a pas celle des fournisseurs).
        if (indicateur != null) indicateur.setText(valeur);
    }

    private List<NavItem> navigation(Role role) {
        List<NavItem> items = new ArrayList<>();
        items.add(new NavItem("dashboard", Icones.DASHBOARD, "Tableau de bord"));
        if (role == Role.ADMIN) {
            items.add(new NavItem("medicaments", Icones.CATALOGUE, "Médicaments et stocks"));
            items.add(new NavItem("ventes", Icones.HISTORIQUE, "Ventes"));
            items.add(new NavItem("clients", Icones.CLIENTS_MENU, "Clients"));
            items.add(new NavItem("fournisseurs", Icones.FOURNISSEUR, "Fournisseurs"));
            items.add(new NavItem("approvisionnements", Icones.APPROVISIONNEMENT, "Approvisionnements"));
            items.add(new NavItem("utilisateurs", Icones.UTILISATEUR, "Utilisateurs"));
        } else if (role == Role.ASSISTANT_PHARMACIEN) {
            items.add(new NavItem("medicaments", Icones.CATALOGUE, "Médicaments et stocks"));
            items.add(new NavItem("approvisionnements", Icones.APPROVISIONNEMENT, "Approvisionnements"));
            items.add(new NavItem("fournisseurs", Icones.FOURNISSEUR, "Fournisseurs"));
            items.add(new NavItem("ventes", Icones.HISTORIQUE, "Ventes"));
            items.add(new NavItem("clients", Icones.CLIENTS_MENU, "Clients"));
        } else {
            items.add(new NavItem("nouvelle_vente", Icones.NOUVELLE_VENTE, "Nouvelle vente"));
            items.add(new NavItem("ventes", Icones.HISTORIQUE, "Historique des ventes"));
            items.add(new NavItem("clients", Icones.CLIENTS_MENU, "Clients"));
            items.add(new NavItem("medicaments", Icones.CATALOGUE, "Catalogue médicaments"));
        }
        if (role != Role.CAISSIER)
            items.add(new NavItem("besoins", Icones.DEMANDE, "Médicaments demandés"));
        return items;
    }

    private List<MetricDef> indicateurs(Role role) {
        if (role == Role.ADMIN) return List.of(
                new MetricDef("medicaments", "Médicaments actifs", Icones.MEDICAMENT, "soft-purple", "Produits disponibles"),
                new MetricDef("clients", "Clients", Icones.CLIENTS, "soft-green", "Clients enregistrés"),
                new MetricDef("fournisseurs", "Fournisseurs actifs", Icones.FOURNISSEUR, "soft-blue", "Partenaires enregistrés"),
                new MetricDef("ventes", "Nombre de ventes", Icones.VENTES, "soft-orange", "Ventes validées dans la pharmacie"),
                new MetricDef("ca", "Chiffre d’affaires cumulé", Icones.CHIFFRE_AFFAIRES, "soft-purple", "Montant total des ventes"),
                new MetricDef("stocks", "Médicaments sous le seuil", Icones.STOCK_FAIBLE, "soft-red", "Produits à réapprovisionner"));
        if (role == Role.ASSISTANT_PHARMACIEN) return List.of(
                new MetricDef("medicaments", "Médicaments actifs", Icones.MEDICAMENT, "soft-purple", "Produits disponibles"),
                new MetricDef("fournisseurs", "Fournisseurs actifs", Icones.FOURNISSEUR, "soft-blue", "Partenaires enregistrés"),
                new MetricDef("ventes", "Nombre de ventes", Icones.VENTES, "soft-orange", "Ventes effectuées par vous"),
                new MetricDef("ca", "Mon chiffre d’affaires", Icones.CHIFFRE_AFFAIRES, "soft-purple", "Montant de vos ventes validées"),
                new MetricDef("clients", "Mes clients enregistrés", Icones.CLIENTS, "soft-green", "Fiches créées par vous"),
                new MetricDef("stocks", "Médicaments sous le seuil", Icones.STOCK_FAIBLE, "soft-red", "Stock commun à la pharmacie"));
        return List.of(
                new MetricDef("medicaments", "Médicaments actifs", Icones.MEDICAMENT, "soft-purple", "Produits disponibles"),
                new MetricDef("clients", "Mes clients enregistrés", Icones.CLIENTS, "soft-green", "Fiches créées par vous"),
                new MetricDef("ventes", "Nombre de ventes", Icones.VENTES, "soft-blue", "Ventes effectuées par vous"),
                new MetricDef("ca", "Mon chiffre d’affaires", Icones.CHIFFRE_AFFAIRES, "soft-purple", "Montant de vos ventes validées"),
                new MetricDef("stocks", "Médicaments sous le seuil", Icones.STOCK_FAIBLE, "soft-orange", "Stock commun à la pharmacie"));
    }

    private void rendreDeplacable(Node zone) {
        double[] decalage = new double[2];
        boolean[] glisser = new boolean[1];
        zone.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, event -> {
            Node target = event.getTarget() instanceof Node node ? node : null;
            while (target != null && target != zone) {
                target = target.getParent();
            }
            decalage[0] = event.getScreenX() - stage.getX();
            decalage[1] = event.getScreenY() - stage.getY();
            glisser[0] = !stage.isMaximized();
        });
        zone.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_DRAGGED, event -> {
            if (!glisser[0] || stage.isMaximized()) return;
            stage.setX(event.getScreenX() - decalage[0]);
            stage.setY(event.getScreenY() - decalage[1]);
        });
        zone.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_RELEASED, event -> glisser[0] = false);
    }

    private Label paleBrand(String text) { Label label = new Label(text); label.getStyleClass().add("brand-subtitle"); return label; }
    private Label whiteRole(String text) { Label label = new Label(text); label.getStyleClass().add("sidebar-role"); return label; }
    private Label sidebarLabel(String text) { Label label = new Label(text); label.getStyleClass().add("sidebar-label"); return label; }
    private Label navGlyph(String text) { Label label = new Label(text); label.getStyleClass().add("nav-icon"); return label; }
    private Label formLabel(String text) { Label label = new Label(text); label.getStyleClass().add("form-label"); label.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 13px; -fx-font-weight: 500;"); return label; }
    private Label eyebrow(String text) { Label label = new Label(text); label.getStyleClass().add("eyebrow"); label.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 11px; -fx-font-weight: 500;"); return label; }
    private Label heading(String text) { Label label = new Label(text); label.getStyleClass().add("page-heading"); label.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 24px; -fx-font-weight: 600;"); return label; }
    private Label sectionTitle(String text) { Label label = new Label(text); label.getStyleClass().add("section-title"); label.setStyle("-fx-font-family: 'Cabinet Grotesk'; -fx-font-size: 20px; -fx-font-weight: 600;"); return label; }
    private Label muted(String text) { Label label = new Label(text); label.getStyleClass().add("muted"); label.setStyle("-fx-font-family: 'Outfit'; -fx-font-size: 13px; -fx-font-weight: 400;"); return label; }
    private Button primaryButton(String text) { Button button = new Button(text); button.getStyleClass().add("primary-button"); return button; }
    private Region growingRegion() { Region region = new Region(); HBox.setHgrow(region, Priority.ALWAYS); return region; }

    private Label avatar(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("avatar");
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private ImageView logoImage(double width) {
        return logoImage(width, false);
    }

    private ImageView logoImage(double width, boolean darkText) {
        String file = darkText ? "alpha-pharmacy-logo-dark.png" : "alpha-pharmacy-logo.png";
        Image image = new Image(JavaFxApp.class.getResourceAsStream(
                "/ma/alphapharmacie/view/assets/" + file));
        ImageView view = new ImageView(image);
        view.setFitWidth(width);
        view.setFitHeight(width * 351.0 / 1023.0);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setAccessibleText("Logo Alpha Pharmacy");
        return view;
    }

    private void chargerPolices() {
        String[] polices = {"Outfit-Regular.ttf", "Outfit-Medium.ttf", "Outfit-SemiBold.ttf", "Outfit-Bold.ttf",
                "CabinetGrotesk-Regular.ttf", "CabinetGrotesk-Medium.ttf", "CabinetGrotesk-Bold.ttf"};
        for (String police : polices) {
            String ressource = "/ma/alphapharmacie/view/assets/" + police;
            try (InputStream flux = JavaFxApp.class.getResourceAsStream(ressource)) {
                if (flux != null) Font.loadFont(flux, 14);
            } catch (Exception ex) {
                System.err.println("Impossible de charger la police " + police + " : " + ex.getMessage());
            }
        }
    }

    private void installerInfobulles(Node node) {
        Platform.runLater(() -> parcourirEtInstallerInfobulles(node));
    }

    private void parcourirEtInstallerInfobulles(Node node) {
        if (node instanceof javafx.scene.control.Labeled labeled) TooltipTroncature.suivre(labeled);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) parcourirEtInstallerInfobulles(child);
        }
    }

    private String initiales(Utilisateur user) {
        String first = user.getPrenom() == null || user.getPrenom().isBlank() ? "A" : user.getPrenom().substring(0, 1);
        String last = user.getNom() == null || user.getNom().isBlank() ? "P" : user.getNom().substring(0, 1);
        return (first + last).toUpperCase(Locale.ROOT);
    }

    private void afficherProfil(Utilisateur user) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Mon profil");
        dialog.setHeaderText(user.getPrenom() + " " + user.getNom());
        GridPane details = new GridPane();
        details.setHgap(22);
        details.setVgap(13);
        details.setMinWidth(420);
        details.getStyleClass().add("profile-details");
        ajouterLigneProfil(details, 0, "Identifiant", user.getLogin());
        ajouterLigneProfil(details, 1, "Rôle", user.getRole().getLibelle());
        ajouterLigneProfil(details, 2, "Téléphone", user.getTelephone());
        ajouterLigneProfil(details, 3, "E-mail", user.getEmail());
        ajouterLigneProfil(details, 4, "Compte", user.isActif() ? "Actif" : "Désactivé");
        ajouterLigneProfil(details, 5, "Créé le", user.getDateCreation() == null ? null
                : user.getDateCreation().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm")));
        dialog.getDialogPane().setContent(details);
        dialog.getDialogPane().setPrefWidth(Math.min(560, Math.max(430, stage.getWidth() * 0.5)));
        ButtonType edit = new ButtonType("Modifier mes informations", javafx.scene.control.ButtonBar.ButtonData.LEFT);
        dialog.getDialogPane().getButtonTypes().addAll(edit, ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(CSS);
        dialog.getDialogPane().getStyleClass().addAll("lux-dialog", "profile-dialog");
        if (dialog.showAndWait().filter(edit::equals).isPresent()) editerProfil(user);
    }

    private void editerProfil(Utilisateur user) {
        Dialog<ButtonType> dialog = new Dialog<>(); dialog.initOwner(stage);
        dialog.setTitle("Modifier mes informations");
        TextField first = new TextField(user.getPrenom());
        TextField last = new TextField(user.getNom());
        TextField login = new TextField(user.getLogin());
        TextField phone = new TextField(user.getTelephone() == null ? "" : user.getTelephone());
        TextField email = new TextField(user.getEmail() == null ? "" : user.getEmail());
        GridPane form = new GridPane(); form.setHgap(16); form.setVgap(15); form.setPadding(new Insets(20));
        form.getStyleClass().add("form-grid");
        form.getColumnConstraints().setAll(new ColumnConstraints(), new ColumnConstraints());
        String[] labels = {"Prénom", "Nom", "Identifiant", "Téléphone", "E-mail (facultatif)"};
        TextField[] fields = {first, last, login, phone, email};
        for (int i = 0; i < fields.length; i++) {
            Label label = formLabel(labels[i]); label.getStyleClass().add("form-label");
            fields[i].getStyleClass().add("lux-input");
            fields[i].setPromptText(labels[i]); fields[i].setMaxWidth(Double.MAX_VALUE);
            VBox field = new VBox(7, label, fields[i]); field.getStyleClass().add("form-field");
            if (i == fields.length - 1) form.add(field, 0, 2, 2, 1);
            else form.add(field, i % 2, i / 2);
            GridPane.setHgrow(field, Priority.ALWAYS);
        }
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setMinWidth(620); dialog.getDialogPane().setPrefSize(740, 410);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResizable(true);
        dialog.getDialogPane().getStylesheets().add(CSS);
        dialog.getDialogPane().getStyleClass().addAll("lux-dialog", "lux-form-dialog");
        if (dialog.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        String firstName = first.getText().trim(), lastName = last.getText().trim();
        String userLogin = login.getText().trim(), telephone = phone.getText().trim(), mail = email.getText().trim();
        if (firstName.isEmpty() || lastName.isEmpty() || userLogin.isEmpty() || telephone.isEmpty()
                || firstName.length() > 80 || lastName.length() > 80 || userLogin.length() > 60 || telephone.length() > 20
                || mail.length() > 120 || (!mail.isEmpty() && !mail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            afficherToast("Vérifie les champs obligatoires et les formats de tes informations."); return;
        }
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                new UtilisateurDAO().modifierMonProfil(user.getIdUtilisateur(), lastName, firstName,
                        userLogin, telephone, mail.isEmpty() ? null : mail);
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            Utilisateur updated = new Utilisateur(user.getIdUtilisateur(), lastName, firstName,
                    userLogin, telephone, mail.isEmpty() ? null : mail, user.getDateCreation(),
                    true, user.getRole(), null);
            afficherEspace(updated);
            afficherToast("Tes informations ont été mises à jour.");
        });
        task.setOnFailed(event -> afficherToast("La mise à jour a échoué. Vérifie l’identifiant choisi."));
        Thread worker = new Thread(task, "alpha-profile-update"); worker.setDaemon(true); worker.start();
    }

    private void ajouterLigneProfil(GridPane grid, int row, String title, String value) {
        Label key = new Label(title);
        key.getStyleClass().add("profile-detail-label");
        TooltipTroncature.suivre(key);
        Label content = new Label(value == null || value.isBlank() ? "Non renseigné" : value);
        content.getStyleClass().add("profile-detail-value");
        TooltipTroncature.suivre(content);
        grid.add(key, 0, row);
        grid.add(content, 1, row);
    }

    private String sousTitre(Role role) {
        return switch (role) {
            case ADMIN -> "Voici les indicateurs de votre pharmacie et les éléments à suivre.";
            case ASSISTANT_PHARMACIEN -> "Suivi du catalogue, des fournisseurs, des ventes et des stocks.";
            case CAISSIER -> "Votre espace de caisse, les clients et le catalogue disponible.";
        };
    }

    private void afficherErreur(String texte) {
        Alert alert = new Alert(Alert.AlertType.ERROR, texte);
        alert.setHeaderText("ALPHA PHARMACIE");
        alert.showAndWait();
    }

    private record NavItem(String id, String icon, String label) { }
    private record MetricDef(String key, String title, String icon, String style, String note) { }
    private record ActiviteRecente(String reference, String date, String detail, String montant,
                                   String statut, String utilisateur, String fournisseurs) { }
}
