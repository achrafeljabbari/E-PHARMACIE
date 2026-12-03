package ma.alphapharmacie.view;

import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/** Formulaire modal de creation ou de modification d'un compte. */
final class UtilisateurFormDialog extends JDialog {
    private final JTextField nom = new JTextField(24);
    private final JTextField prenom = new JTextField(24);
    private final JTextField login = new JTextField(24);
    private final JTextField telephone = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final JPasswordField motDePasse = new JPasswordField(24);
    private final JPasswordField confirmation = new JPasswordField(24);
    private SaisieUtilisateur resultat;

    UtilisateurFormDialog(GestionUtilisateursView parent, Utilisateur existant) {
        super(parent, existant == null ? "Nouveau compte" : "Modifier le compte", Dialog.ModalityType.APPLICATION_MODAL);
        boolean creation = existant == null;
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 8, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.weightx = 0;
        ajouterLigne(champs, c, 0, "Nom", nom);
        ajouterLigne(champs, c, 1, "Prenom", prenom);
        ajouterLigne(champs, c, 2, "Login", login);
        ajouterLigne(champs, c, 3, "Telephone", telephone);
        ajouterLigne(champs, c, 4, "E-mail", email);
        ajouterLigne(champs, c, 5, "Role", role);
        ajouterLigne(champs, c, 6, creation ? "Mot de passe" : "Nouveau mot de passe (optionnel)", motDePasse);
        ajouterLigne(champs, c, 7, "Confirmation", confirmation);

        if (existant != null) {
            nom.setText(existant.getNom());
            prenom.setText(existant.getPrenom());
            login.setText(existant.getLogin());
            telephone.setText(existant.getTelephone());
            email.setText(existant.getEmail());
            role.setSelectedItem(existant.getRole());
            motDePasse.setToolTipText("Laissez vide pour conserver le mot de passe actuel.");
            if (existant.getIdUtilisateur() == parent.getAdministrateur().getIdUtilisateur()) {
                role.setEnabled(false);
            }
        } else {
            role.setSelectedIndex(-1);
        }

        JButton enregistrer = new JButton("Enregistrer");
        JButton annuler = new JButton("Annuler");
        enregistrer.addActionListener(event -> valider(creation));
        annuler.addActionListener(event -> dispose());
        JPanel boutons = new JPanel();
        boutons.add(enregistrer);
        boutons.add(annuler);
        add(champs, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    SaisieUtilisateur afficher() {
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

    private void valider(boolean creation) {
        char[] secret = motDePasse.getPassword();
        char[] confirmationSecret = confirmation.getPassword();
        if (role.getSelectedItem() == null) {
            effacer(secret, confirmationSecret);
            afficherErreur("Selectionnez un role.");
            return;
        }
        boolean secretSaisi = secret.length > 0;
        if ((creation && !secretSaisi) || secretSaisi != (confirmationSecret.length > 0)) {
            effacer(secret, confirmationSecret);
            afficherErreur(creation
                    ? "Saisissez le mot de passe et sa confirmation."
                    : "Pour changer le mot de passe, remplissez les deux champs.");
            return;
        }
        if (secretSaisi && !Arrays.equals(secret, confirmationSecret)) {
            effacer(secret, confirmationSecret);
            afficherErreur("Les mots de passe ne correspondent pas.");
            return;
        }
        effacer(confirmationSecret);
        resultat = new SaisieUtilisateur(nom.getText(), prenom.getText(), login.getText(),
                telephone.getText(), email.getText(), (Role) role.getSelectedItem(), secret);
        dispose();
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Compte utilisateur", JOptionPane.ERROR_MESSAGE);
    }

    private void effacer(char[]... champs) {
        for (char[] champ : champs) Arrays.fill(champ, '\0');
    }

    record SaisieUtilisateur(String nom, String prenom, String login,
                             String telephone, String email, Role role, char[] motDePasse) { }
}
