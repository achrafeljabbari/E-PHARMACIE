package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.AuthentificationController;
import ma.alphapharmacie.model.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Fenetre de connexion Java Swing. */
public final class LoginView extends JFrame {
    private final JTextField champLogin = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JButton boutonConnexion = new JButton("Se connecter");
    private AuthentificationController controller;

    public LoginView() {
        super("Connexion - ALPHA PHARMACIE");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(440, 290);
        setResizable(false);
        setLocationRelativeTo(null);

        JLabel titre = new JLabel("ALPHA PHARMACIE", SwingConstants.CENTER);
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 22f));
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(18, 32, 12, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0;
        formulaire.add(new JLabel("Login"), c);
        c.gridx = 1;
        formulaire.add(champLogin, c);
        c.gridx = 0; c.gridy = 1;
        formulaire.add(new JLabel("Mot de passe"), c);
        c.gridx = 1;
        formulaire.add(champMotDePasse, c);

        boutonConnexion.addActionListener(event -> demanderConnexion());
        champMotDePasse.addActionListener(event -> demanderConnexion());
        JPanel actions = new JPanel();
        actions.add(boutonConnexion);

        add(titre, BorderLayout.NORTH);
        add(formulaire, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }

    public void setController(AuthentificationController controller) {
        this.controller = controller;
    }

    private void demanderConnexion() {
        if (controller == null) {
            afficherErreur("Le service de connexion n'est pas disponible.");
            return;
        }
        controller.connecter(champLogin.getText(), champMotDePasse.getPassword());
    }

    public void setChargement(boolean chargement) {
        boutonConnexion.setEnabled(!chargement);
        champLogin.setEnabled(!chargement);
        champMotDePasse.setEnabled(!chargement);
        boutonConnexion.setText(chargement ? "Connexion..." : "Se connecter");
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Connexion", JOptionPane.ERROR_MESSAGE);
        champMotDePasse.setText("");
        champMotDePasse.requestFocusInWindow();
    }

    public void afficherMenu(Utilisateur utilisateur) {
        dispose();
        MenuPrincipalView menu = new MenuPrincipalView(utilisateur, () -> {
            champMotDePasse.setText("");
            champLogin.requestFocusInWindow();
            setLocationRelativeTo(null);
            setVisible(true);
        });
        menu.setVisible(true);
    }
}
