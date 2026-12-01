package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionVentesController;
import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.dao.VenteDAO;
import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.model.Vente;
import ma.alphapharmacie.service.GestionVentesService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class VentesView extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final JTextField recherche = new JTextField(22);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton nouvelle = new JButton("Nouvelle vente");
    private final JButton details = new JButton("Voir les details");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(new Object[]{
            "ID", "Date", "Client", "Enregistree par", "Lignes", "Total", "Etat"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) { return columnIndex == 0 || columnIndex == 4 ? Integer.class : String.class; }
    };
    private final JTable tableau = new JTable(modele);
    private final GestionVentesController controller;
    private final Timer timer;
    private List<Vente> ventes = List.of();
    private boolean chargement;

    public VentesView(Utilisateur utilisateur) {
        super("Ventes - ALPHA PHARMACIE");
        if (utilisateur == null || !utilisateur.isActif()) throw new SecurityException("Un compte actif est necessaire.");
        controller = new GestionVentesController(new GestionVentesService(
                new VenteDAO(), new ClientDAO(), new MedicamentDAO()), this, utilisateur);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); setSize(1050, 545);
        setMinimumSize(new java.awt.Dimension(850, 440)); setLocationRelativeTo(null);
        JLabel titre = new JLabel("Ventes et historique"); titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 21f));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (ID, client, login, date ou etat)"));
        recherchePanel.add(recherche); recherchePanel.add(actualiser);
        JPanel haut = new JPanel(new BorderLayout(8, 8)); haut.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        haut.add(titre, BorderLayout.NORTH); haut.add(recherchePanel, BorderLayout.SOUTH);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(25); tableau.setAutoCreateRowSorter(true);
        int[] widths = {45, 125, 170, 120, 60, 130, 100};
        for (int i = 0; i < widths.length; i++) tableau.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane liste = new JScrollPane(tableau); liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9)); actions.add(nouvelle); actions.add(details); actions.add(statut);
        JLabel aide = new JLabel("Chaque vente est validee et son stock est deduit dans une transaction.");
        aide.setBorder(BorderFactory.createEmptyBorder(0, 18, 12, 18));
        JPanel bas = new JPanel(new BorderLayout()); bas.add(actions, BorderLayout.NORTH); bas.add(aide, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH); add(liste, BorderLayout.CENTER); add(bas, BorderLayout.SOUTH);
        nouvelle.addActionListener(event -> controller.nouvelleVente()); actualiser.addActionListener(event -> charger());
        details.addActionListener(event -> { Vente v = selectionner(); if (v != null) controller.details(v.id()); });
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
        });
        timer = new Timer(300, event -> charger()); timer.setRepeats(false);
        actualiserBoutons(); charger();
    }

    public void ouvrirFormulaire(List<Client> clients, List<Medicament> medicaments) {
        VenteFormDialog.Saisie saisie = new VenteFormDialog(this, clients, medicaments).afficher();
        if (saisie != null) controller.vendre(saisie.idClient(), saisie.lignes());
    }

    public void ouvrirNouvelleVente() { controller.nouvelleVente(); }

    private Vente selectionner() {
        int row = tableau.getSelectedRow(); if (row < 0) { afficherInformation("Selectionnez une vente."); return null; }
        int index = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(index, 0);
        return ventes.stream().filter(vente -> vente.id() == id).findFirst().orElse(null);
    }
    private Vente selectionnerSansMessage() {
        int row = tableau.getSelectedRow(); if (row < 0) return null;
        int index = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(index, 0);
        return ventes.stream().filter(vente -> vente.id() == id).findFirst().orElse(null);
    }
    private void charger() { controller.charger(recherche.getText()); }

    public void afficherVentes(List<Vente> resultat) {
        ventes = List.copyOf(resultat); modele.setRowCount(0);
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        for (Vente vente : ventes) modele.addRow(new Object[]{vente.id(), vente.date() == null ? "" : DATE.format(vente.date()),
                vente.nomClient() == null ? "Sans fiche client" : vente.nomClient(), vente.loginUtilisateur(),
                vente.nombreLignes(), monnaie.format(vente.montantTotal()), vente.statut()});
        statut.setText(ventes.size() + " vente(s)"); actualiserBoutons();
    }

    public void afficherDetails(List<LigneVente> lignes) {
        DefaultTableModel detailsModele = new DefaultTableModel(
                new Object[]{"ID produit", "Medicament", "Quantite", "Prix applique", "Sous-total"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        BigDecimal total = BigDecimal.ZERO;
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        for (LigneVente ligne : lignes) {
            BigDecimal montant = ligne.sousTotal(); total = total.add(montant);
            detailsModele.addRow(new Object[]{ligne.idMedicament(), ligne.nomMedicament(), ligne.quantite(),
                    monnaie.format(ligne.prixUnitaire()), monnaie.format(montant)});
        }
        JTable detailTableau = new JTable(detailsModele); detailTableau.setRowHeight(24);
        JPanel contenu = new JPanel(new BorderLayout(6, 6)); contenu.add(new JScrollPane(detailTableau), BorderLayout.CENTER);
        contenu.add(new JLabel("Total : " + monnaie.format(total)), BorderLayout.SOUTH);
        JDialog dialog = new JDialog(this, "Details de la vente", true);
        dialog.add(contenu); dialog.setSize(680, 340); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }

    public void afficherErreur(String message) { JOptionPane.showMessageDialog(this, message, "Ventes", JOptionPane.ERROR_MESSAGE); }
    public void afficherSucces(String message) { JOptionPane.showMessageDialog(this, message, "Ventes", JOptionPane.INFORMATION_MESSAGE); }
    public void afficherInformation(String message) { JOptionPane.showMessageDialog(this, message, "Ventes", JOptionPane.INFORMATION_MESSAGE); }
    public void setChargement(boolean valeur) {
        chargement = valeur; recherche.setEnabled(!valeur); actualiser.setEnabled(!valeur); nouvelle.setEnabled(!valeur);
        if (valeur) statut.setText("Chargement..."); actualiserBoutons();
    }
    public String getRecherche() { return recherche.getText(); }
    private void actualiserBoutons() { details.setEnabled(tableau.getSelectedRow() >= 0 && !chargement); }
}
