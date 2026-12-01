package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionClientsController;
import ma.alphapharmacie.dao.ClientDAO;
import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionClientsService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ClientsView extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final JTextField recherche = new JTextField(22);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton nouveau = new JButton("Nouveau client");
    private final JButton modifier = new JButton("Modifier");
    private final JButton supprimer = new JButton("Supprimer");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(new Object[]{
            "ID", "Nom", "Prenom", "Telephone", "E-mail", "Adresse", "Cree le"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) { return columnIndex == 0 ? Integer.class : String.class; }
    };
    private final JTable tableau = new JTable(modele);
    private final GestionClientsController controller;
    private final Timer timer;
    private List<Client> clients = List.of();
    private boolean chargement;

    public ClientsView(Utilisateur utilisateur) {
        super("Gestion des clients - ALPHA PHARMACIE");
        if (utilisateur == null || !utilisateur.isActif()) throw new SecurityException("Un compte actif est necessaire.");
        controller = new GestionClientsController(new GestionClientsService(new ClientDAO()), this, utilisateur);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); setSize(1060, 540);
        setMinimumSize(new java.awt.Dimension(850, 440)); setLocationRelativeTo(null);
        JLabel titre = new JLabel("Gestion des clients"); titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 21f));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (ID, nom, telephone ou e-mail)"));
        recherchePanel.add(recherche); recherchePanel.add(actualiser);
        JPanel haut = new JPanel(new BorderLayout(8, 8)); haut.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        haut.add(titre, BorderLayout.NORTH); haut.add(recherchePanel, BorderLayout.SOUTH);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(25); tableau.setAutoCreateRowSorter(true);
        int[] widths = {45, 120, 120, 110, 180, 260, 120};
        for (int i = 0; i < widths.length; i++) tableau.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane liste = new JScrollPane(tableau); liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9));
        actions.add(nouveau); actions.add(modifier); actions.add(supprimer); actions.add(statut);
        add(haut, BorderLayout.NORTH); add(liste, BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);
        nouveau.addActionListener(event -> ouvrirFormulaire(null)); actualiser.addActionListener(event -> charger());
        modifier.addActionListener(event -> { Client c = selectionner(); if (c != null) ouvrirFormulaire(c); });
        supprimer.addActionListener(event -> confirmerSuppression());
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { timer.restart(); }
        });
        timer = new Timer(300, event -> charger()); timer.setRepeats(false);
        actualiserBoutons(); charger();
    }

    private void ouvrirFormulaire(Client existant) {
        ClientFormDialog.Saisie saisie = new ClientFormDialog(this, existant).afficher();
        if (saisie == null) return;
        if (existant == null) controller.creer(saisie.nom(), saisie.prenom(), saisie.telephone(), saisie.email(), saisie.adresse());
        else controller.modifier(existant.id(), saisie.nom(), saisie.prenom(), saisie.telephone(), saisie.email(), saisie.adresse());
    }

    private void confirmerSuppression() {
        Client client = selectionner(); if (client == null) return;
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Supprimer le client « " + client.nom() + " » ? La base refusera la suppression s'il existe deja une vente liee.",
                "Suppression du client", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmation == JOptionPane.YES_OPTION) controller.supprimer(client.id());
    }

    private Client selectionner() {
        int row = tableau.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un client."); return null; }
        int index = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(index, 0);
        return clients.stream().filter(client -> client.id() == id).findFirst().orElse(null);
    }
    private Client selectionnerSansMessage() {
        int row = tableau.getSelectedRow(); if (row < 0) return null;
        int index = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(index, 0);
        return clients.stream().filter(client -> client.id() == id).findFirst().orElse(null);
    }
    private void charger() { controller.charger(recherche.getText()); }

    public void afficherClients(List<Client> resultat) {
        clients = List.copyOf(resultat); modele.setRowCount(0);
        for (Client c : clients) modele.addRow(new Object[]{c.id(), c.nom(), vide(c.prenom()), vide(c.telephone()),
                vide(c.email()), vide(c.adresse()), c.dateCreation() == null ? "" : DATE.format(c.dateCreation())});
        statut.setText(clients.size() + " client(s)"); actualiserBoutons();
    }
    public void afficherErreur(String message) { JOptionPane.showMessageDialog(this, message, "Clients", JOptionPane.ERROR_MESSAGE); }
    public void afficherSucces(String message) { JOptionPane.showMessageDialog(this, message, "Clients", JOptionPane.INFORMATION_MESSAGE); }
    public void setChargement(boolean valeur) {
        chargement = valeur; recherche.setEnabled(!valeur); actualiser.setEnabled(!valeur); nouveau.setEnabled(!valeur);
        if (valeur) statut.setText("Chargement..."); actualiserBoutons();
    }
    public String getRecherche() { return recherche.getText(); }
    private void actualiserBoutons() {
        boolean selected = tableau.getSelectedRow() >= 0;
        modifier.setEnabled(selected && !chargement); supprimer.setEnabled(selected && !chargement);
    }
    private String vide(String valeur) { return valeur == null ? "-" : valeur; }
}
