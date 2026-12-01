package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.AuthentificationController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/** Formulaire de premiere installation, propose seulement si aucun compte n'existe. */
public final class InitialAdminView extends JFrame {
    private final AuthentificationController controller;
    private final Runnable onCreated;
    private final JTextField champNom = new JTextField(22);
    private final JTextField champPrenom = new JTextField(22);
    private final JTextField champLogin = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JPasswordField champConfirmation = new JPasswordField(22);
    private final JButton boutonCreer = new JButton("Creer le compte administrateur");

    public InitialAdminView(AuthentificationController controller, Runnable onCreated) {
        super("Premiere installation - ALPHA PHARMACIE");
        this.controller = controller;
        this.onCreated = onCreated;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(510, 390);
        setResizable(false);
        setLocationRelativeTo(null);

        JLabel introduction = new JLabel(
                "Aucun compte n'existe. Creez le premier compte ADMIN.");
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        ajouterLigne(formulaire, c, 0, "Nom", champNom);
        ajouterLigne(formulaire, c, 1, "Prenom", champPrenom);
        ajouterLigne(formulaire, c, 2, "Login", champLogin);
        ajouterLigne(formulaire, c, 3, "Mot de passe (8 caracteres minimum)", champMotDePasse);
        ajouterLigne(formulaire, c, 4, "Confirmer le mot de passe", champConfirmation);

        boutonCreer.addActionListener(event -> creerCompte());
        JPanel bas = new JPanel();
        bas.add(boutonCreer);
        add(introduction, BorderLayout.NORTH);
        add(formulaire, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    private void ajouterLigne(JPanel panel, GridBagConstraints c, int ligne,
                              String libelle, java.awt.Component champ) {
        c.gridy = ligne; c.gridx = 0; c.weightx = 0;
        panel.add(new JLabel(libelle), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(champ, c);
    }

    private void creerCompte() {
        char[] motDePasse = champMotDePasse.getPassword();
        char[] confirmation = champConfirmation.getPassword();
        if (!Arrays.equals(motDePasse, confirmation)) {
            Arrays.fill(motDePasse, '\0');
            Arrays.fill(confirmation, '\0');
            afficherErreur("Les mots de passe ne correspondent pas.");
            return;
        }
        Arrays.fill(confirmation, '\0');
        boutonCreer.setEnabled(false);
        controller.creerAdministrateurInitial(
                champNom.getText(), champPrenom.getText(), champLogin.getText(), motDePasse,
                () -> {
                    JOptionPane.showMessageDialog(this,
                            "Compte administrateur cree. Connectez-vous avec ce compte.",
                            "Premiere installation", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                    onCreated.run();
                },
                this::afficherErreur,
                () -> boutonCreer.setEnabled(true));
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Premiere installation", JOptionPane.ERROR_MESSAGE);
        champMotDePasse.setText("");
        champConfirmation.setText("");
    }
}
