package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.TableauBordController;
import ma.alphapharmacie.dao.TableauBordDAO;
import ma.alphapharmacie.model.MedicamentStockFaible;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.TableauBord;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.TableauBordService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Dashboard integre a l'espace de travail, avec des donnees reelles du backend. */
public final class TableauBordView extends JPanel {
    private final Utilisateur utilisateur;
    private final JPanel cartes = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JLabel medicaments = valeur();
    private final JLabel clients = valeur();
    private final JLabel fournisseurs = valeur();
    private final JLabel ventes = valeur();
    private final JLabel chiffreAffaires = valeur();
    private final JLabel stockFaible = valeur();
    private final JLabel miseAJour = new JLabel("Chargement des donnees...");
    private final JButton actualiser = new JButton("Actualiser");
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Medicament", "Type", "Disponible", "Seuil minimal", "A reapprovisionner"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 || columnIndex >= 3 ? Integer.class : String.class;
        }
    };
    private final TableauBordController controller;

    public TableauBordView(Utilisateur utilisateur) {
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour consulter le tableau de bord.");
        }
        this.utilisateur = utilisateur;
        controller = new TableauBordController(new TableauBordService(new TableauBordDAO()), this, utilisateur);
        cartes.setLayout(new GridLayout(2, utilisateur.getRole() == Role.ADMIN ? 3 : 2, 14, 14));
        setLayout(new BorderLayout(0, 16));
        setBackground(LuxuryTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JPanel entete = new JPanel(new BorderLayout(10, 8));
        entete.setOpaque(false);
        JLabel titre = new JLabel("Vue d'ensemble");
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 23f));
        JLabel sousTitre = new JLabel(texteSelonRole(utilisateur.getRole()));
        sousTitre.setForeground(LuxuryTheme.MUTED);
        JPanel textes = new JPanel(new BorderLayout(0, 4));
        textes.setOpaque(false); textes.add(titre, BorderLayout.NORTH); textes.add(sousTitre, BorderLayout.SOUTH);
        JPanel outils = new JPanel(new BorderLayout(5, 5));
        outils.setOpaque(false); outils.add(actualiser, BorderLayout.EAST); outils.add(miseAJour, BorderLayout.SOUTH);
        miseAJour.setHorizontalAlignment(SwingConstants.RIGHT);
        miseAJour.setForeground(LuxuryTheme.MUTED);
        entete.add(textes, BorderLayout.WEST); entete.add(outils, BorderLayout.EAST);

        cartes.setOpaque(false);
        ajouterCartesVisibles();

        JTable tableau = new JTable(modele); tableau.setRowHeight(27); tableau.setAutoCreateRowSorter(true);
        tableau.setFillsViewportHeight(true);
        tableau.getTableHeader().setFont(tableau.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        tableau.getTableHeader().setBackground(LuxuryTheme.PURPLE_LIGHT);
        tableau.getTableHeader().setForeground(LuxuryTheme.PURPLE);
        tableau.getColumnModel().getColumn(0).setPreferredWidth(48);
        tableau.getColumnModel().getColumn(1).setPreferredWidth(260);
        tableau.getColumnModel().getColumn(2).setPreferredWidth(150);
        JScrollPane scroll = new JScrollPane(tableau);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(235, 231, 241)));
        JPanel stocks = new JPanel(new BorderLayout(0, 10));
        stocks.setBackground(Color.WHITE);
        stocks.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(235, 231, 241)),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        JLabel titreStock = new JLabel("A surveiller — stocks sous le seuil minimal");
        titreStock.setFont(titreStock.getFont().deriveFont(Font.BOLD, 15f));
        stocks.add(titreStock, BorderLayout.NORTH); stocks.add(scroll, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        contenu.add(cartes, BorderLayout.NORTH); contenu.add(stocks, BorderLayout.CENTER);
        add(entete, BorderLayout.NORTH); add(contenu, BorderLayout.CENTER);
        actualiser.addActionListener(event -> controller.actualiser());
        controller.actualiser();
    }

    private void ajouterCartesVisibles() {
        if (utilisateur.getRole() == Role.ADMIN) {
            cartes.add(carte("Medicaments actifs", medicaments, new Color(243, 240, 248), LuxuryTheme.PURPLE));
            cartes.add(carte("Clients", clients, new Color(234, 245, 239), LuxuryTheme.GREEN));
            cartes.add(carte("Fournisseurs actifs", fournisseurs, new Color(238, 243, 252), LuxuryTheme.BLUE));
            cartes.add(carte("Ventes validees", ventes, new Color(255, 242, 229), LuxuryTheme.ORANGE));
            cartes.add(carte("Chiffre d'affaires cumule", chiffreAffaires, new Color(243, 240, 248), LuxuryTheme.PURPLE));
            cartes.add(carte("Medicaments sous le seuil", stockFaible, new Color(252, 235, 236), LuxuryTheme.RED));
        } else if (utilisateur.getRole() == Role.ASSISTANT_PHARMACIEN) {
            cartes.add(carte("Medicaments actifs", medicaments, new Color(243, 240, 248), LuxuryTheme.PURPLE));
            cartes.add(carte("Fournisseurs actifs", fournisseurs, new Color(238, 243, 252), LuxuryTheme.BLUE));
            cartes.add(carte("Ventes validees", ventes, new Color(255, 242, 229), LuxuryTheme.ORANGE));
            cartes.add(carte("Medicaments sous le seuil", stockFaible, new Color(252, 235, 236), LuxuryTheme.RED));
        } else {
            cartes.add(carte("Medicaments actifs", medicaments, new Color(243, 240, 248), LuxuryTheme.PURPLE));
            cartes.add(carte("Clients", clients, new Color(234, 245, 239), LuxuryTheme.GREEN));
            cartes.add(carte("Ventes validees", ventes, new Color(238, 243, 252), LuxuryTheme.BLUE));
            cartes.add(carte("Medicaments sous le seuil", stockFaible, new Color(255, 242, 229), LuxuryTheme.ORANGE));
        }
    }

    private JPanel carte(String titre, JLabel valeur, Color fond, Color couleurValeur) {
        JPanel carte = new JPanel(new BorderLayout(4, 10)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(fond); g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g.dispose();
            }
        };
        carte.setOpaque(false);
        carte.setBorder(BorderFactory.createEmptyBorder(16, 17, 14, 17));
        JLabel label = new JLabel(titre);
        label.setForeground(new Color(116, 107, 137)); label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        valeur.setForeground(couleurValeur);
        carte.add(label, BorderLayout.NORTH); carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private JLabel valeur() {
        JLabel label = new JLabel("—");
        label.setFont(label.getFont().deriveFont(Font.BOLD, 27f));
        return label;
    }

    private String texteSelonRole(Role role) {
        return switch (role) {
            case ADMIN -> "Indicateurs de gestion de la pharmacie, issus de la base de donnees.";
            case ASSISTANT_PHARMACIEN -> "Suivi du catalogue, des fournisseurs, des ventes et des stocks.";
            case CAISSIER -> "Suivi de la caisse, des clients, du catalogue et des stocks disponibles.";
        };
    }

    public void afficher(TableauBord donnees) {
        NumberFormat nombre = NumberFormat.getIntegerInstance(Locale.forLanguageTag("fr-MA"));
        medicaments.setText(nombre.format(donnees.nombreMedicaments()));
        clients.setText(nombre.format(donnees.nombreClients()));
        fournisseurs.setText(nombre.format(donnees.nombreFournisseurs()));
        ventes.setText(nombre.format(donnees.nombreVentesValidees()));
        chiffreAffaires.setText(NumberFormat.getCurrencyInstance(Locale.forLanguageTag("fr-MA"))
                .format(donnees.chiffreAffaires()));
        stockFaible.setText(nombre.format(donnees.nombreStocksFaibles()));
        modele.setRowCount(0);
        for (MedicamentStockFaible produit : donnees.medicamentsStockFaible()) {
            modele.addRow(new Object[]{produit.id(), produit.nom(), produit.type(),
                    produit.quantiteDisponible(), produit.seuilMinimum(),
                    produit.seuilMinimum() - produit.quantiteDisponible()});
        }
        miseAJour.setText("Mis a jour a " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
    }

    public void setChargement(boolean valeur) {
        actualiser.setEnabled(!valeur);
        if (valeur) miseAJour.setText("Chargement...");
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Tableau de bord", JOptionPane.ERROR_MESSAGE);
    }
}
