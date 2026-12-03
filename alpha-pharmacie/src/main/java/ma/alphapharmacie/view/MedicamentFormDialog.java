package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.TypeProduit;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;

/** Formulaire de creation ou de modification d'une fiche medicament. */
final class MedicamentFormDialog extends JDialog {
    private final JTextField nom = new JTextField(28);
    private final JTextField prix = new JTextField(16);
    private final JTextField seuil = new JTextField(8);
    private final JTextField expiration = new JTextField(16);
    private final JComboBox<TypeProduit> type = new JComboBox<>(TypeProduit.values());
    private final JTextArea description = new JTextArea(5, 28);
    private SaisieMedicament resultat;

    MedicamentFormDialog(GestionMedicamentsView parent, Medicament existant) {
        super(parent, existant == null ? "Nouveau medicament" : "Modifier le medicament",
                Dialog.ModalityType.APPLICATION_MODAL);
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 8, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        ajouterLigne(champs, c, 0, "Nom du medicament", nom);
        ajouterLigne(champs, c, 1, "Type", type);
        ajouterLigne(champs, c, 2, "Prix de vente", prix);
        ajouterLigne(champs, c, 3, "Seuil minimal", seuil);
        ajouterLigne(champs, c, 4, "Date d'expiration (AAAA-MM-JJ)", expiration);
        ajouterLigne(champs, c, 5, "Description", new JScrollPane(description));

        JLabel informationStock = new JLabel(existant == null
                ? "Le stock initial sera 0; les receptions l'augmenteront ensuite."
                : "Quantite disponible : " + existant.quantiteDisponible()
                    + " (mise a jour lors des ventes et receptions).");
        informationStock.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 5, 8, 5));

        if (existant != null) {
            nom.setText(existant.nom());
            prix.setText(existant.prixVente().toPlainString());
            seuil.setText(Integer.toString(existant.seuilMinimum()));
            expiration.setText(existant.dateExpiration() == null ? ""
                    : DateTimeFormatter.ISO_LOCAL_DATE.format(existant.dateExpiration()));
            type.setSelectedItem(existant.typeProduit());
            description.setText(existant.description() == null ? "" : existant.description());
        } else {
            seuil.setText("0");
            type.setSelectedItem(TypeProduit.PHARMACIE);
        }

        JButton enregistrer = new JButton("Enregistrer");
        JButton annuler = new JButton("Annuler");
        enregistrer.addActionListener(event -> valider());
        annuler.addActionListener(event -> dispose());
        JPanel boutons = new JPanel();
        boutons.add(enregistrer);
        boutons.add(annuler);
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.add(champs, BorderLayout.CENTER);
        contenu.add(informationStock, BorderLayout.SOUTH);
        add(contenu, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    SaisieMedicament afficher() {
        setVisible(true);
        return resultat;
    }

    private void ajouterLigne(JPanel panel, GridBagConstraints c, int ligne,
                              String libelle, java.awt.Component champ) {
        c.gridy = ligne; c.gridx = 0; c.weightx = 0;
        panel.add(new JLabel(libelle), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(champ, c);
    }

    private void valider() {
        resultat = new SaisieMedicament(nom.getText(), description.getText(), prix.getText(),
                seuil.getText(), expiration.getText(), (TypeProduit) type.getSelectedItem());
        dispose();
    }

    record SaisieMedicament(String nom, String description, String prix, String seuil,
                            String expiration, TypeProduit type) { }
}
