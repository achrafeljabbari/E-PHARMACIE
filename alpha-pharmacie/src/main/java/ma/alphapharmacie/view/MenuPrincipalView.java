package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/** Coquille principale luxueuse inspiree du prototype et reliee aux modules Swing actifs. */
public final class MenuPrincipalView extends JFrame {
    private final Utilisateur utilisateur;
    private final Runnable actionDeconnexion;
    private final List<JButton> boutonsNavigation = new ArrayList<>();
    private final JPanel espace = new JPanel(new BorderLayout());
    private final TableauBordView tableauBord;

    public MenuPrincipalView(Utilisateur utilisateur, Runnable actionDeconnexion) {
        super("ALPHA PHARMACIE");
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour ouvrir l'application.");
        }
        this.utilisateur = utilisateur;
        this.actionDeconnexion = actionDeconnexion;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1420, 900);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        tableauBord = new TableauBordView(utilisateur);
        JPanel contenu = new JPanel(new BorderLayout(0, 18));
        contenu.setBackground(LuxuryTheme.BACKGROUND);
        contenu.setBorder(BorderFactory.createEmptyBorder(28, 32, 20, 32));
        contenu.add(entete(), BorderLayout.NORTH);
        espace.setOpaque(false);
        espace.add(tableauBord, BorderLayout.CENTER);
        contenu.add(espace, BorderLayout.CENTER);
        contenu.add(piedDePage(), BorderLayout.SOUTH);

        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(Color.WHITE);
        racine.add(barreLaterale(), BorderLayout.WEST);
        racine.add(contenu, BorderLayout.CENTER);
        setContentPane(racine);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { deconnecter(); }
        });
    }

    private JPanel barreLaterale() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 16));
        sidebar.setBackground(LuxuryTheme.PURPLE);
        sidebar.setPreferredSize(new Dimension(252, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 15, 15, 15));

        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new javax.swing.BoxLayout(haut, javax.swing.BoxLayout.Y_AXIS));
        haut.add(marque());
        JLabel role = etiquette("ESPACE DE TRAVAIL");
        role.setBorder(BorderFactory.createEmptyBorder(20, 9, 9, 5));
        haut.add(role);
        JPanel badgeRole = new JPanel(new BorderLayout(0, 6));
        badgeRole.setBackground(new Color(89, 71, 133));
        badgeRole.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel caption = new JLabel("PROFIL CONNECTE");
        caption.setForeground(new Color(214, 205, 236)); caption.setFont(caption.getFont().deriveFont(Font.BOLD, 9f));
        JLabel valeur = new JLabel(utilisateur.getRole().getLibelle());
        valeur.setForeground(Color.WHITE); valeur.setFont(valeur.getFont().deriveFont(Font.BOLD, 13f));
        badgeRole.add(caption, BorderLayout.NORTH); badgeRole.add(valeur, BorderLayout.CENTER);
        badgeRole.setAlignmentX(LEFT_ALIGNMENT);
        haut.add(badgeRole);
        JLabel menu = etiquette("MENU PRINCIPAL");
        menu.setBorder(BorderFactory.createEmptyBorder(21, 9, 8, 5));
        haut.add(menu);
        for (NavItem item : navigationSelonRole(utilisateur.getRole())) {
            JButton bouton = boutonNavigation(item);
            boutonsNavigation.add(bouton);
            haut.add(bouton);
            haut.add(javax.swing.Box.createVerticalStrut(4));
        }
        activerBouton(0);

        JPanel bas = new JPanel(new BorderLayout(9, 0));
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(120, 104, 153)),
                BorderFactory.createEmptyBorder(13, 5, 3, 2)));
        JLabel avatar = new JLabel(initiales(), SwingConstants.CENTER);
        avatar.setOpaque(true); avatar.setBackground(new Color(201, 184, 232));
        avatar.setForeground(LuxuryTheme.PURPLE); avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, 11f));
        avatar.setPreferredSize(new Dimension(36, 36));
        JPanel identite = new JPanel(new BorderLayout(0, 3)); identite.setOpaque(false);
        JLabel nom = new JLabel(utilisateur.getPrenom() + " " + utilisateur.getNom());
        nom.setForeground(Color.WHITE); nom.setFont(nom.getFont().deriveFont(Font.BOLD, 12f));
        JLabel roleLabel = new JLabel(utilisateur.getRole().getLibelle());
        roleLabel.setForeground(new Color(207, 196, 228)); roleLabel.setFont(roleLabel.getFont().deriveFont(10f));
        identite.add(nom, BorderLayout.NORTH); identite.add(roleLabel, BorderLayout.SOUTH);
        JButton quitter = new JButton("⏻");
        quitter.setToolTipText("Se deconnecter"); quitter.setForeground(Color.WHITE);
        quitter.setBackground(new Color(89, 71, 133)); quitter.setBorderPainted(false); quitter.setFocusPainted(false);
        quitter.addActionListener(event -> deconnecter());
        bas.add(avatar, BorderLayout.WEST); bas.add(identite, BorderLayout.CENTER); bas.add(quitter, BorderLayout.EAST);

        sidebar.add(haut, BorderLayout.NORTH); sidebar.add(bas, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel marque() {
        JPanel brand = new JPanel(new BorderLayout(10, 0)); brand.setOpaque(false);
        JLabel symbole = new JLabel("✚", SwingConstants.CENTER);
        symbole.setOpaque(true); symbole.setBackground(Color.WHITE); symbole.setForeground(LuxuryTheme.PURPLE);
        symbole.setFont(symbole.getFont().deriveFont(Font.BOLD, 22f)); symbole.setPreferredSize(new Dimension(40, 40));
        JPanel texte = new JPanel(new BorderLayout(0, 2)); texte.setOpaque(false);
        JLabel alpha = new JLabel("ALPHA"); alpha.setForeground(Color.WHITE); alpha.setFont(alpha.getFont().deriveFont(Font.BOLD, 15f));
        JLabel pharmacie = new JLabel("P H A R M A C I E"); pharmacie.setForeground(new Color(214, 205, 236));
        pharmacie.setFont(pharmacie.getFont().deriveFont(Font.PLAIN, 9f));
        texte.add(alpha, BorderLayout.NORTH); texte.add(pharmacie, BorderLayout.SOUTH);
        brand.add(symbole, BorderLayout.WEST); brand.add(texte, BorderLayout.CENTER);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        return brand;
    }

    private JPanel entete() {
        JPanel top = new JPanel(new BorderLayout(12, 0)); top.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout(0, 5)); titres.setOpaque(false);
        JLabel chemin = new JLabel("ALPHA PHARMACIE  /  TABLEAU DE BORD");
        chemin.setForeground(LuxuryTheme.MUTED); chemin.setFont(chemin.getFont().deriveFont(Font.BOLD, 10f));
        JLabel accueil = new JLabel("Bonjour, " + utilisateur.getPrenom());
        accueil.setForeground(LuxuryTheme.TEXT); accueil.setFont(accueil.getFont().deriveFont(Font.BOLD, 27f));
        JLabel sousTitre = new JLabel(sousTitreSelonRole(utilisateur.getRole()));
        sousTitre.setForeground(LuxuryTheme.MUTED); sousTitre.setFont(sousTitre.getFont().deriveFont(13f));
        JPanel texte = new JPanel(new BorderLayout(0, 4)); texte.setOpaque(false);
        texte.add(accueil, BorderLayout.NORTH); texte.add(sousTitre, BorderLayout.CENTER);
        titres.add(chemin, BorderLayout.NORTH); titres.add(texte, BorderLayout.CENTER);
        JPanel profil = new JPanel(new BorderLayout(9, 0)); profil.setOpaque(false);
        JLabel rond = new JLabel(initiales(), SwingConstants.CENTER); rond.setOpaque(true);
        rond.setBackground(LuxuryTheme.PURPLE); rond.setForeground(Color.WHITE);
        rond.setFont(rond.getFont().deriveFont(Font.BOLD, 11f)); rond.setPreferredSize(new Dimension(38, 38));
        JLabel nom = new JLabel(utilisateur.getPrenom() + " " + utilisateur.getNom());
        nom.setForeground(LuxuryTheme.TEXT); nom.setFont(nom.getFont().deriveFont(Font.BOLD, 12f));
        profil.add(rond, BorderLayout.WEST); profil.add(nom, BorderLayout.CENTER);
        top.add(titres, BorderLayout.CENTER); top.add(profil, BorderLayout.EAST);
        return top;
    }

    private JPanel piedDePage() {
        JPanel pied = new JPanel(new BorderLayout()); pied.setOpaque(false);
        JLabel gauche = new JLabel("© 2026 ALPHA PHARMACIE");
        JLabel droite = new JLabel("Espace " + utilisateur.getRole().getLibelle());
        gauche.setForeground(new Color(170, 163, 179)); droite.setForeground(new Color(170, 163, 179));
        gauche.setFont(gauche.getFont().deriveFont(10f)); droite.setFont(droite.getFont().deriveFont(10f));
        pied.add(gauche, BorderLayout.WEST); pied.add(droite, BorderLayout.EAST);
        return pied;
    }

    private JButton boutonNavigation(NavItem item) {
        JButton bouton = new JButton("  " + item.icone() + "    " + item.libelle());
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 43));
        bouton.setPreferredSize(new Dimension(214, 43));
        bouton.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
        bouton.setFocusPainted(false); bouton.setContentAreaFilled(false); bouton.setOpaque(false);
        bouton.setForeground(new Color(222, 215, 237));
        bouton.setFont(bouton.getFont().deriveFont(Font.BOLD, 12f));
        bouton.addActionListener(event -> naviguer(item));
        return bouton;
    }

    private void naviguer(NavItem item) {
        if (item.id().equals("dashboard")) {
            activerBouton(0);
            return;
        }
        int index = navigationSelonRole(utilisateur.getRole()).indexOf(item);
        activerBouton(index);
        switch (item.id()) {
            case "medicaments" -> ouvrir(new GestionMedicamentsView(utilisateur));
            case "clients" -> ouvrir(new ClientsView(utilisateur));
            case "ventes" -> ouvrir(new VentesView(utilisateur));
            case "nouvelle_vente" -> {
                VentesView vue = new VentesView(utilisateur); ouvrir(vue); vue.ouvrirNouvelleVente();
            }
            case "fournisseurs" -> ouvrir(new FournisseursView(utilisateur));
            case "approvisionnements" -> ouvrir(new GestionApprovisionnementsView(utilisateur));
            case "utilisateurs" -> ouvrir(new GestionUtilisateursView(utilisateur));
            default -> { }
        }
    }

    private void ouvrir(JFrame fenetre) {
        fenetre.setLocationRelativeTo(this);
        fenetre.setVisible(true);
    }

    private void activerBouton(int indexActif) {
        for (int i = 0; i < boutonsNavigation.size(); i++) {
            JButton bouton = boutonsNavigation.get(i);
            boolean actif = i == indexActif;
            bouton.setOpaque(actif);
            bouton.setContentAreaFilled(actif);
            bouton.setBackground(actif ? Color.WHITE : LuxuryTheme.PURPLE);
            bouton.setForeground(actif ? LuxuryTheme.PURPLE : new Color(222, 215, 237));
        }
    }

    private List<NavItem> navigationSelonRole(Role role) {
        List<NavItem> items = new ArrayList<>();
        items.add(new NavItem("dashboard", "⌂", "Tableau de bord"));
        if (role == Role.ADMIN) {
            items.add(new NavItem("medicaments", "✚", "Medicaments et stocks"));
            items.add(new NavItem("ventes", "▤", "Ventes"));
            items.add(new NavItem("clients", "♙", "Clients"));
            items.add(new NavItem("fournisseurs", "▣", "Fournisseurs"));
            items.add(new NavItem("approvisionnements", "⇧", "Approvisionnements"));
            items.add(new NavItem("utilisateurs", "♧", "Utilisateurs"));
        } else if (role == Role.ASSISTANT_PHARMACIEN) {
            items.add(new NavItem("medicaments", "✚", "Medicaments et stocks"));
            items.add(new NavItem("approvisionnements", "⇧", "Approvisionnements"));
            items.add(new NavItem("fournisseurs", "▣", "Fournisseurs"));
            items.add(new NavItem("ventes", "▤", "Ventes"));
            items.add(new NavItem("clients", "♙", "Clients"));
        } else {
            items.add(new NavItem("nouvelle_vente", "＋", "Nouvelle vente"));
            items.add(new NavItem("ventes", "▤", "Historique des ventes"));
            items.add(new NavItem("clients", "♙", "Clients"));
            items.add(new NavItem("medicaments", "✚", "Catalogue medicaments"));
        }
        return items;
    }

    private JLabel etiquette(String texte) {
        JLabel label = new JLabel(texte);
        label.setForeground(new Color(189, 178, 215)); label.setFont(label.getFont().deriveFont(Font.BOLD, 9f));
        return label;
    }

    private String sousTitreSelonRole(Role role) {
        return switch (role) {
            case ADMIN -> "Indicateurs et outils de gestion de votre pharmacie.";
            case ASSISTANT_PHARMACIEN -> "Stocks, produits, approvisionnements et ventes.";
            case CAISSIER -> "Votre espace de caisse, clients et catalogue.";
        };
    }

    private String initiales() {
        String p = utilisateur.getPrenom() == null || utilisateur.getPrenom().isBlank()
                ? "A" : utilisateur.getPrenom().substring(0, 1).toUpperCase();
        String n = utilisateur.getNom() == null || utilisateur.getNom().isBlank()
                ? "P" : utilisateur.getNom().substring(0, 1).toUpperCase();
        return p + n;
    }

    private void deconnecter() {
        dispose();
        actionDeconnexion.run();
    }

    private record NavItem(String id, String icone, String libelle) { }
}
