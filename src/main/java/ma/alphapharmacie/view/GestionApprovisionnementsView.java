package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionApprovisionnementsController;
import ma.alphapharmacie.dao.ApprovisionnementDAO;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.model.Approvisionnement;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionApprovisionnementsService;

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

/** Liste, creation et reception des commandes fournisseurs. */
public final class GestionApprovisionnementsView extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final JTextField recherche = new JTextField(22);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton nouveau = new JButton("Nouvel approvisionnement");
    private final JButton details = new JButton("Voir les details");
    private final JButton recevoir = new JButton("Recevoir");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(new Object[]{
            "ID", "Date", "Fournisseur", "Cree par", "Lignes", "Montant total", "Etat"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) { return columnIndex == 0 || columnIndex == 4 ? Integer.class : String.class; }
    };
    private final JTable tableau = new JTable(modele);
    private final GestionApprovisionnementsController controller;
    private List<Approvisionnement> approvisionnements = List.of();
    private final Timer timer;
    private boolean chargement;

    public GestionApprovisionnementsView(Utilisateur utilisateur) {
        super("Approvisionnements et receptions - ALPHA PHARMACIE");
        if (utilisateur == null || !utilisateur.isActif()
                || (utilisateur.getRole() != Role.ADMIN && utilisateur.getRole() != Role.ASSISTANT_PHARMACIEN)) {
            throw new SecurityException("Les approvisionnements sont reserves a l'administrateur et a l'assistant pharmacien.");
        }
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); setSize(1050, 540);
        setMinimumSize(new java.awt.Dimension(860, 440)); setLocationRelativeTo(null);
        controller = new GestionApprovisionnementsController(
                new GestionApprovisionnementsService(new ApprovisionnementDAO(),
                        new FournisseurDAO(), new MedicamentDAO()), this, utilisateur);

        JLabel titre = new JLabel("Approvisionnements fournisseurs");
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 21f));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (ID, fournisseur, date ou etat)"));
        recherchePanel.add(recherche); recherchePanel.add(actualiser);
        JPanel haut = new JPanel(new BorderLayout(8, 8));
        haut.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        haut.add(titre, BorderLayout.NORTH); haut.add(recherchePanel, BorderLayout.SOUTH);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(25);
        tableau.setAutoCreateRowSorter(true);
        int[] widths = {45, 125, 190, 120, 60, 130, 100};
        for (int i = 0; i < widths.length; i++) tableau.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane liste = new JScrollPane(tableau); liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9));
        actions.add(nouveau); actions.add(details); actions.add(recevoir); actions.add(statut);
        JLabel aide = new JLabel("Une commande est en attente jusqu'a sa reception; seule la reception augmente les quantites en stock.");
        aide.setBorder(BorderFactory.createEmptyBorder(0, 18, 12, 18));
        JPanel bas = new JPanel(new BorderLayout()); bas.add(actions, BorderLayout.NORTH); bas.add(aide, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH); add(liste, BorderLayout.CENTER); add(bas, BorderLayout.SOUTH);

        nouveau.addActionListener(event -> controller.nouveau());
        actualiser.addActionListener(event -> charger());
        details.addActionListener(event -> { Approvisionnement a = selectionner(); if (a != null) controller.details(a.id()); });
        recevoir.addActionListener(event -> demanderReception());
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
        });
        timer = new Timer(300, event -> charger()); timer.setRepeats(false);
        actualiserBoutons(); charger();
    }

    public void ouvrirFormulaire(List<Fournisseur> fournisseurs, List<Medicament> medicaments) {
        ApprovisionnementFormDialog.Saisie saisie =
                new ApprovisionnementFormDialog(this, fournisseurs, medicaments).afficher();
        if (saisie != null) controller.creer(saisie.idFournisseur(), saisie.lignes());
    }

    private void demanderReception() {
        Approvisionnement selection = selectionner(); if (selection == null) return;
        if (!"En attente".equals(selection.statut())) {
            afficherInformation("Cet approvisionnement a deja ete recu."); return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Confirmer la reception de l'approvisionnement #" + selection.id()
                        + " ? Les quantites seront ajoutees au stock.",
                "Reception du stock", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) controller.recevoir(selection.id());
    }

    private Approvisionnement selectionner() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) { afficherInformation("Selectionnez un approvisionnement."); return null; }
        int index = tableau.convertRowIndexToModel(ligne); int id = (Integer) modele.getValueAt(index, 0);
        return approvisionnements.stream().filter(a -> a.id() == id).findFirst().orElse(null);
    }

    private Approvisionnement selectionnerSansMessage() {
        int row = tableau.getSelectedRow(); if (row < 0) return null;
        int idx = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(idx, 0);
        return approvisionnements.stream().filter(a -> a.id() == id).findFirst().orElse(null);
    }

    private void charger() { controller.charger(recherche.getText()); }

    public void afficherApprovisionnements(List<Approvisionnement> resultat) {
        approvisionnements = List.copyOf(resultat); modele.setRowCount(0);
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        for (Approvisionnement a : approvisionnements) {
            modele.addRow(new Object[]{a.id(), a.date() == null ? "" : DATE.format(a.date()),
                    a.nomFournisseur(), a.loginUtilisateur(), a.nombreLignes(),
                    monnaie.format(a.montantTotal()), a.statut()});
        }
        statut.setText(approvisionnements.size() + " commande(s)"); actualiserBoutons();
    }

    public void afficherDetails(List<LigneApprovisionnement> lignes) {
        DefaultTableModel detailsModele = new DefaultTableModel(
                new Object[]{"ID produit", "Medicament", "Quantite", "Cout unitaire", "Sous-total"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        BigDecimal total = BigDecimal.ZERO;
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        for (LigneApprovisionnement ligne : lignes) {
            BigDecimal sousTotal = ligne.sousTotal(); total = total.add(sousTotal);
            detailsModele.addRow(new Object[]{ligne.idMedicament(), ligne.nomMedicament(), ligne.quantite(),
                    monnaie.format(ligne.coutUnitaire()), monnaie.format(sousTotal)});
        }
        JTable detailTableau = new JTable(detailsModele); detailTableau.setRowHeight(24);
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(detailTableau), BorderLayout.CENTER);
        panel.add(new JLabel("Total : " + monnaie.format(total)), BorderLayout.SOUTH);
        JDialog dialog = new JDialog(this, "Details de l'approvisionnement", true);
        dialog.add(panel); dialog.setSize(660, 340); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }

    public void afficherErreur(String message) { JOptionPane.showMessageDialog(this, message, "Approvisionnements", JOptionPane.ERROR_MESSAGE); }
    public void afficherSucces(String message) { JOptionPane.showMessageDialog(this, message, "Approvisionnements", JOptionPane.INFORMATION_MESSAGE); }
    public void afficherInformation(String message) { JOptionPane.showMessageDialog(this, message, "Approvisionnements", JOptionPane.INFORMATION_MESSAGE); }
    public void setChargement(boolean valeur) {
        chargement = valeur; recherche.setEnabled(!valeur); actualiser.setEnabled(!valeur);
        nouveau.setEnabled(!valeur); if (valeur) statut.setText("Chargement..."); actualiserBoutons();
    }
    public String getRecherche() { return recherche.getText(); }
    private void actualiserBoutons() {
        Approvisionnement selection = selectionnerSansMessage();
        details.setEnabled(selection != null && !chargement);
        recevoir.setEnabled(selection != null && !chargement && "En attente".equals(selection.statut()));
    }
}
