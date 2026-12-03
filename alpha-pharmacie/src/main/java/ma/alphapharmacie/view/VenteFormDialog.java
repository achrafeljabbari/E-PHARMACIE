package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Client;
import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Medicament;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

final class VenteFormDialog extends JDialog {
    private final JCheckBox associerClient = new JCheckBox("Associer un client");
    private final JComboBox<Client> client;
    private final JComboBox<Medicament> medicament;
    private final JTextField quantite = new JTextField("1", 8);
    private final List<LigneVente> lignes = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID produit", "Medicament", "Disponible", "Quantite", "Prix unitaire", "Sous-total"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 || columnIndex == 2 || columnIndex == 3 ? Integer.class : String.class;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel total = new JLabel("Total : 0,00");
    private Saisie resultat;

    VenteFormDialog(VentesView parent, List<Client> clients, List<Medicament> medicaments) {
        super(parent, "Nouvelle vente", Dialog.ModalityType.APPLICATION_MODAL);
        client = new JComboBox<>(clients.toArray(Client[]::new));
        medicament = new JComboBox<>(medicaments.toArray(Medicament[]::new));
        JPanel choix = new JPanel(new GridBagLayout());
        choix.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 6, 14));
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 5, 4, 5); c.fill = GridBagConstraints.HORIZONTAL;
        ajouter(choix, c, 0, "Client", associerClient);
        ajouter(choix, c, 1, "Fiche client", client);
        ajouter(choix, c, 2, "Medicament disponible", medicament);
        ajouter(choix, c, 3, "Quantite", quantite);
        client.setEnabled(false);
        associerClient.setEnabled(!clients.isEmpty());
        associerClient.addActionListener(event -> client.setEnabled(associerClient.isSelected()));
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(23);
        JButton ajouter = new JButton("Ajouter le produit"); JButton retirer = new JButton("Retirer le produit");
        JPanel ligneActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ligneActions.add(ajouter); ligneActions.add(retirer); ligneActions.add(total);
        JPanel lignesPanel = new JPanel(new BorderLayout(5, 5));
        lignesPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 14, 8, 14));
        lignesPanel.add(ligneActions, BorderLayout.NORTH); lignesPanel.add(new JScrollPane(tableau), BorderLayout.CENTER);
        JLabel note = new JLabel("La vente est validee avec le prix actuel en base; le stock est controle et deduit automatiquement.");
        note.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 15, 8, 15));
        JButton valider = new JButton("Valider la vente"); JButton annuler = new JButton("Annuler");
        JPanel bas = new JPanel(new BorderLayout()); JPanel boutons = new JPanel(); boutons.add(valider); boutons.add(annuler);
        bas.add(note, BorderLayout.NORTH); bas.add(boutons, BorderLayout.SOUTH);
        ajouter.addActionListener(event -> ajouterLigne()); retirer.addActionListener(event -> retirerLigne());
        valider.addActionListener(event -> validerVente()); annuler.addActionListener(event -> dispose());
        add(choix, BorderLayout.NORTH); add(lignesPanel, BorderLayout.CENTER); add(bas, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(valider); setSize(850, 535); setMinimumSize(new java.awt.Dimension(720, 450));
        setLocationRelativeTo(parent);
    }

    Saisie afficher() { setVisible(true); return resultat; }

    private void ajouter(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1; panel.add(field, c);
    }

    private void ajouterLigne() {
        Medicament selection = (Medicament) medicament.getSelectedItem();
        if (selection == null) { erreur("Aucun medicament n'est disponible."); return; }
        int qte;
        try { qte = Integer.parseInt(quantite.getText().trim()); }
        catch (NumberFormatException exception) { erreur("La quantite doit etre un entier positif."); return; }
        if (qte <= 0) { erreur("La quantite doit etre positive."); return; }
        if (qte > selection.quantiteDisponible()) {
            erreur("Stock disponible pour " + selection.nom() + " : " + selection.quantiteDisponible() + "."); return;
        }
        if (lignes.stream().anyMatch(ligne -> ligne.idMedicament() == selection.id())) {
            erreur("Ce medicament est deja dans la vente."); return;
        }
        LigneVente ligne = new LigneVente(selection.id(), selection.nom(), qte, selection.prixVente());
        lignes.add(ligne);
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        modele.addRow(new Object[]{selection.id(), selection.nom(), selection.quantiteDisponible(), qte,
                monnaie.format(selection.prixVente()), monnaie.format(ligne.sousTotal())});
        actualiserTotal();
    }

    private void retirerLigne() {
        int row = tableau.getSelectedRow();
        if (row < 0) { erreur("Selectionnez d'abord un produit."); return; }
        int index = tableau.convertRowIndexToModel(row); lignes.remove(index); modele.removeRow(index); actualiserTotal();
    }

    private void actualiserTotal() {
        BigDecimal somme = lignes.stream().map(LigneVente::sousTotal)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        total.setText("Total : " + NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA")).format(somme));
    }

    private void validerVente() {
        if (lignes.isEmpty()) { erreur("Ajoutez au moins un produit."); return; }
        Client fiche = associerClient.isSelected() ? (Client) client.getSelectedItem() : null;
        if (associerClient.isSelected() && fiche == null) { erreur("Selectionnez un client."); return; }
        String clientLabel = fiche == null ? "sans fiche client" : "pour " + fiche;
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Valider la vente " + clientLabel + " pour " + total.getText().replace("Total : ", "") + " ?",
                "Confirmation de vente", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) return;
        resultat = new Saisie(fiche == null ? null : fiche.id(), List.copyOf(lignes));
        dispose();
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Nouvelle vente", JOptionPane.ERROR_MESSAGE);
    }

    record Saisie(Integer idClient, List<LigneVente> lignes) { }
}
