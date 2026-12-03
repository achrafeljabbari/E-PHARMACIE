package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Client;

import javax.swing.JButton;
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

final class ClientFormDialog extends JDialog {
    private final JTextField nom = new JTextField(25);
    private final JTextField prenom = new JTextField(25);
    private final JTextField telephone = new JTextField(25);
    private final JTextField email = new JTextField(25);
    private final JTextArea adresse = new JTextArea(3, 25);
    private Saisie resultat;

    ClientFormDialog(ClientsView parent, Client existant) {
        super(parent, existant == null ? "Nouveau client" : "Modifier le client", Dialog.ModalityType.APPLICATION_MODAL);
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 8, 18));
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(5, 5, 5, 5); c.fill = GridBagConstraints.HORIZONTAL;
        ajouter(formulaire, c, 0, "Nom", nom); ajouter(formulaire, c, 1, "Prenom (optionnel)", prenom);
        ajouter(formulaire, c, 2, "Telephone", telephone); ajouter(formulaire, c, 3, "E-mail", email);
        ajouter(formulaire, c, 4, "Adresse", new JScrollPane(adresse));
        if (existant != null) {
            nom.setText(existant.nom()); prenom.setText(existant.prenom());
            telephone.setText(existant.telephone()); email.setText(existant.email()); adresse.setText(existant.adresse());
        }
        JButton enregistrer = new JButton("Enregistrer"); JButton annuler = new JButton("Annuler");
        enregistrer.addActionListener(event -> {
            resultat = new Saisie(nom.getText(), prenom.getText(), telephone.getText(), email.getText(), adresse.getText());
            dispose();
        });
        annuler.addActionListener(event -> dispose());
        JPanel actions = new JPanel(); actions.add(enregistrer); actions.add(annuler);
        add(formulaire, BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer); pack(); setResizable(false); setLocationRelativeTo(parent);
    }

    Saisie afficher() { setVisible(true); return resultat; }
    private void ajouter(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1; panel.add(field, c);
    }
    record Saisie(String nom, String prenom, String telephone, String email, String adresse) { }
}
