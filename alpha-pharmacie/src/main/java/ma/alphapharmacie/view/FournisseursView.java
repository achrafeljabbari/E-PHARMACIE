package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionFournisseursController;
import ma.alphapharmacie.dao.FournisseurDAO;
import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionFournisseursService;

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
import java.util.List;

public final class FournisseursView extends JFrame {
    private final JTextField recherche = new JTextField(23);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton nouveau = new JButton("Nouveau fournisseur");
    private final JButton modifier = new JButton("Modifier");
    private final JButton etat = new JButton("Archiver");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(new Object[]{
            "ID", "Nom", "Telephone", "E-mail", "Adresse", "Etat"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) { return columnIndex == 0 ? Integer.class : String.class; }
    };
    private final JTable tableau = new JTable(modele);
    private List<Fournisseur> fournisseurs = List.of();
    private final GestionFournisseursController controller;
    private final Timer timer;
    private boolean chargement;

    public FournisseursView(Utilisateur utilisateur) {
        super("Gestion des fournisseurs - ALPHA PHARMACIE");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); setSize(980, 520);
        setMinimumSize(new java.awt.Dimension(800, 430)); setLocationRelativeTo(null);
        controller = new GestionFournisseursController(
                new GestionFournisseursService(new FournisseurDAO()), this, utilisateur);
        JLabel titre = new JLabel("Gestion des fournisseurs");
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 21f));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (ID, nom, telephone ou e-mail)"));
        recherchePanel.add(recherche); recherchePanel.add(actualiser);
        JPanel haut = new JPanel(new BorderLayout(8, 8));
        haut.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        haut.add(titre, BorderLayout.NORTH); haut.add(recherchePanel, BorderLayout.SOUTH);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(25);
        tableau.setAutoCreateRowSorter(true);
        int[] widths = {45, 190, 120, 190, 280, 80};
        for (int i = 0; i < widths.length; i++) tableau.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane liste = new JScrollPane(tableau);
        liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9));
        actions.add(nouveau); actions.add(modifier); actions.add(etat); actions.add(statut);
        add(haut, BorderLayout.NORTH); add(liste, BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);

        actualiser.addActionListener(event -> charger());
        nouveau.addActionListener(event -> ouvrirFormulaire(null));
        modifier.addActionListener(event -> { Fournisseur f = selectionner(); if (f != null) ouvrirFormulaire(f); });
        etat.addActionListener(event -> basculerEtat());
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { planifier(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { planifier(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { planifier(); }
        });
        timer = new Timer(300, event -> charger()); timer.setRepeats(false);
        actualiserBoutons(); charger();
    }

    private void ouvrirFormulaire(Fournisseur existant) {
        FournisseurFormDialog.Saisie saisie = new FournisseurFormDialog(this, existant).afficher();
        if (saisie == null) return;
        if (existant == null) controller.creer(saisie.nom(), saisie.telephone(), saisie.email(), saisie.adresse());
        else controller.modifier(existant.id(), saisie.nom(), saisie.telephone(), saisie.email(), saisie.adresse());
    }

    private void basculerEtat() {
        Fournisseur fournisseur = selectionner(); if (fournisseur == null) return;
        boolean actif = !fournisseur.actif();
        int choix = JOptionPane.showConfirmDialog(this,
                "Confirmer " + (actif ? "la reactivation de" : "l'archivage de") + " « " + fournisseur.nom() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) controller.changerEtat(fournisseur.id(), actif);
    }

    private Fournisseur selectionner() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un fournisseur."); return null; }
        int index = tableau.convertRowIndexToModel(ligne); int id = (Integer) modele.getValueAt(index, 0);
        return fournisseurs.stream().filter(f -> f.id() == id).findFirst().orElse(null);
    }

    private void planifier() { timer.restart(); }
    private void charger() { controller.charger(recherche.getText()); }

    public void afficherFournisseurs(List<Fournisseur> resultat) {
        fournisseurs = List.copyOf(resultat); modele.setRowCount(0);
        for (Fournisseur f : fournisseurs) modele.addRow(new Object[]{f.id(), f.nom(), vide(f.telephone()),
                vide(f.email()), vide(f.adresse()), f.actif() ? "Actif" : "Archive"});
        statut.setText(fournisseurs.size() + " fournisseur(s)"); actualiserBoutons();
    }

    public void afficherErreur(String message) { JOptionPane.showMessageDialog(this, message, "Fournisseurs", JOptionPane.ERROR_MESSAGE); }
    public void afficherSucces(String message) { JOptionPane.showMessageDialog(this, message, "Fournisseurs", JOptionPane.INFORMATION_MESSAGE); }
    public void setChargement(boolean valeur) {
        chargement = valeur; recherche.setEnabled(!valeur); actualiser.setEnabled(!valeur);
        nouveau.setEnabled(!valeur); if (valeur) statut.setText("Chargement..."); actualiserBoutons();
    }
    public String getRecherche() { return recherche.getText(); }

    private void actualiserBoutons() {
        boolean selection = tableau.getSelectedRow() >= 0;
        modifier.setEnabled(selection && !chargement); etat.setEnabled(selection && !chargement);
        Fournisseur f = selection ? selectionnerSansMessage() : null;
        etat.setText(f == null || f.actif() ? "Archiver" : "Reactiver");
    }
    private Fournisseur selectionnerSansMessage() {
        int row = tableau.getSelectedRow(); if (row < 0) return null;
        int idx = tableau.convertRowIndexToModel(row); int id = (Integer) modele.getValueAt(idx, 0);
        return fournisseurs.stream().filter(f -> f.id() == id).findFirst().orElse(null);
    }
    private String vide(String valeur) { return valeur == null ? "-" : valeur; }
}
