package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Fournisseur;
import ma.alphapharmacie.model.LigneApprovisionnement;
import ma.alphapharmacie.model.Medicament;

import javax.swing.JButton;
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
import java.util.ArrayList;
import java.util.List;

/** Saisie multi-lignes d'une commande fournisseur en attente. */
final class ApprovisionnementFormDialog extends JDialog {
    private final JComboBox<Fournisseur> fournisseur;
    private final JComboBox<Medicament> medicament;
    private final JTextField quantite = new JTextField("1", 8);
    private final JTextField cout = new JTextField("0,00", 10);
    private final List<LigneApprovisionnement> lignes = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID produit", "Medicament", "Quantite", "Cout unitaire", "Sous-total"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) { return columnIndex == 0 || columnIndex == 2 ? Integer.class : String.class; }
    };
    private final JTable tableau = new JTable(modele);
    private Saisie resultat;

    ApprovisionnementFormDialog(GestionApprovisionnementsView parent, List<Fournisseur> fournisseurs,
                                List<Medicament> medicaments) {
        super(parent, "Nouvel approvisionnement", Dialog.ModalityType.APPLICATION_MODAL);
        this.fournisseur = new JComboBox<>(fournisseurs.toArray(Fournisseur[]::new));
        this.medicament = new JComboBox<>(medicaments.toArray(Medicament[]::new));
        JPanel selection = new JPanel(new GridBagLayout());
        selection.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 14, 8, 14));
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 5, 4, 5); c.fill = GridBagConstraints.HORIZONTAL;
        ajouter(selection, c, 0, "Fournisseur actif", fournisseur);
        ajouter(selection, c, 1, "Medicament actif", medicament);
        ajouter(selection, c, 2, "Quantite a recevoir", quantite);
        ajouter(selection, c, 3, "Cout unitaire", cout);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tableau.setRowHeight(23);
        JButton ajouter = new JButton("Ajouter la ligne");
        JButton retirer = new JButton("Retirer la ligne");
        JPanel lignesPanel = new JPanel(new BorderLayout(6, 6));
        JPanel actionsLignes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actionsLignes.add(ajouter); actionsLignes.add(retirer);
        lignesPanel.add(actionsLignes, BorderLayout.NORTH);
        lignesPanel.add(new JScrollPane(tableau), BorderLayout.CENTER);
        lignesPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 14, 8, 14));

        JButton enregistrer = new JButton("Creer en attente");
        JButton annuler = new JButton("Annuler");
        JPanel actions = new JPanel(); actions.add(enregistrer); actions.add(annuler);
        ajouter.addActionListener(event -> ajouterLigne());
        retirer.addActionListener(event -> retirerLigne());
        enregistrer.addActionListener(event -> valider());
        annuler.addActionListener(event -> dispose());

        add(selection, BorderLayout.NORTH); add(lignesPanel, BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer); setSize(780, 470); setMinimumSize(new java.awt.Dimension(680, 400));
        setLocationRelativeTo(parent);
    }

    Saisie afficher() { setVisible(true); return resultat; }

    private void ajouter(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component component) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1; panel.add(component, c);
    }

    private void ajouterLigne() {
        Medicament selection = (Medicament) medicament.getSelectedItem();
        if (selection == null) { erreur("Selectionnez un medicament actif."); return; }
        int qte;
        BigDecimal montant;
        try { qte = Integer.parseInt(quantite.getText().trim()); }
        catch (NumberFormatException exception) { erreur("La quantite doit etre un entier positif."); return; }
        try { montant = new BigDecimal(cout.getText().trim().replace(',', '.')); }
        catch (NumberFormatException exception) { erreur("Saisissez un cout unitaire valide."); return; }
        if (qte <= 0 || montant.signum() < 0) { erreur("La quantite doit etre positive et le cout non negatif."); return; }
        if (lignes.stream().anyMatch(ligne -> ligne.idMedicament() == selection.id())) {
            erreur("Ce medicament est deja dans la commande."); return;
        }
        LigneApprovisionnement ligne = new LigneApprovisionnement(
                selection.id(), selection.nom(), qte, montant);
        lignes.add(ligne);
        modele.addRow(new Object[]{ligne.idMedicament(), ligne.nomMedicament(), ligne.quantite(),
                ligne.coutUnitaire().toPlainString(), ligne.sousTotal().toPlainString()});
    }

    private void retirerLigne() {
        int selected = tableau.getSelectedRow();
        if (selected < 0) { erreur("Selectionnez d'abord une ligne a retirer."); return; }
        int index = tableau.convertRowIndexToModel(selected);
        lignes.remove(index); modele.removeRow(index);
    }

    private void valider() {
        Fournisseur selected = (Fournisseur) fournisseur.getSelectedItem();
        if (selected == null) { erreur("Selectionnez un fournisseur actif."); return; }
        if (lignes.isEmpty()) { erreur("Ajoutez au moins un medicament a la commande."); return; }
        resultat = new Saisie(selected.id(), List.copyOf(lignes));
        dispose();
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Approvisionnement", JOptionPane.ERROR_MESSAGE);
    }

    record Saisie(int idFournisseur, List<LigneApprovisionnement> lignes) { }
}
