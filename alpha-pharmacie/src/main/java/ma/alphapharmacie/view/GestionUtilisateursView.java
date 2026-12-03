package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionUtilisateursController;
import ma.alphapharmacie.dao.UtilisateurDAO;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionUtilisateursService;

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

/** Ecran d'administration des comptes, accessible aux administrateurs actifs. */
public final class GestionUtilisateursView extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final Utilisateur administrateur;
    private final JTextField recherche = new JTextField(24);
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonNouveau = new JButton("Nouveau compte");
    private final JButton boutonModifier = new JButton("Modifier");
    private final JButton boutonEtat = new JButton("Desactiver");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Prenom", "Login", "Telephone", "E-mail", "Role", "Etat", "Cree le"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Integer.class : String.class;
        }
    };
    private final JTable tableau = new JTable(modele);
    private List<Utilisateur> utilisateurs = List.of();
    private GestionUtilisateursController controller;
    private Timer temporisateurRecherche;
    private boolean chargement;

    public GestionUtilisateursView(Utilisateur administrateur) {
        super("Gestion des utilisateurs - ALPHA PHARMACIE");
        if (administrateur == null || !administrateur.isActif() || administrateur.getRole() != Role.ADMIN) {
            throw new SecurityException("La gestion des comptes est reservee a un administrateur actif.");
        }
        this.administrateur = administrateur;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1120, 570);
        setMinimumSize(new java.awt.Dimension(900, 470));
        setLocationRelativeTo(null);

        controller = new GestionUtilisateursController(
                new GestionUtilisateursService(new UtilisateurDAO()), this);

        JLabel titre = new JLabel("Gestion des utilisateurs", SwingConstants.LEFT);
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 22f));
        JPanel entete = new JPanel(new BorderLayout(8, 8));
        entete.setBorder(BorderFactory.createEmptyBorder(16, 18, 10, 18));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (nom, login, e-mail, role ou ID)"));
        recherchePanel.add(recherche);
        recherchePanel.add(boutonActualiser);
        entete.add(titre, BorderLayout.NORTH);
        entete.add(recherchePanel, BorderLayout.SOUTH);

        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setRowHeight(25);
        tableau.setAutoCreateRowSorter(true);
        tableau.getColumnModel().getColumn(0).setPreferredWidth(48);
        tableau.getColumnModel().getColumn(1).setPreferredWidth(110);
        tableau.getColumnModel().getColumn(2).setPreferredWidth(110);
        tableau.getColumnModel().getColumn(3).setPreferredWidth(105);
        tableau.getColumnModel().getColumn(4).setPreferredWidth(100);
        tableau.getColumnModel().getColumn(5).setPreferredWidth(160);
        tableau.getColumnModel().getColumn(6).setPreferredWidth(160);
        tableau.getColumnModel().getColumn(7).setPreferredWidth(80);
        JScrollPane liste = new JScrollPane(tableau);
        liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        actions.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        actions.add(boutonNouveau);
        actions.add(boutonModifier);
        actions.add(boutonEtat);
        actions.add(statut);
        add(entete, BorderLayout.NORTH);
        add(liste, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        boutonActualiser.addActionListener(event -> actualiser());
        boutonNouveau.addActionListener(event -> ouvrirFormulaire(null));
        boutonModifier.addActionListener(event -> {
            Utilisateur selection = selectionner();
            if (selection != null) ouvrirFormulaire(selection);
        });
        boutonEtat.addActionListener(event -> basculerEtat());
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
        });
        temporisateurRecherche = new Timer(300, event -> actualiser());
        temporisateurRecherche.setRepeats(false);
        actualiserBoutons();
        actualiser();
    }

    private void planifierRecherche() {
        if (temporisateurRecherche != null) temporisateurRecherche.restart();
    }

    private void ouvrirFormulaire(Utilisateur existant) {
        UtilisateurFormDialog.SaisieUtilisateur saisie =
                new UtilisateurFormDialog(this, existant).afficher();
        if (saisie == null) return;
        if (existant == null) {
            controller.creer(saisie.nom(), saisie.prenom(), saisie.login(), saisie.telephone(),
                    saisie.email(), saisie.role(), saisie.motDePasse());
        } else {
            controller.modifier(existant.getIdUtilisateur(), saisie.nom(), saisie.prenom(),
                    saisie.login(), saisie.telephone(), saisie.email(), saisie.role(), saisie.motDePasse());
        }
    }

    private void basculerEtat() {
        Utilisateur cible = selectionner();
        if (cible == null) return;
        boolean nouvelEtat = !cible.isActif();
        int choix = JOptionPane.showConfirmDialog(this,
                "Confirmer la demande pour le compte " + cible.getLogin() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) {
            controller.changerEtat(cible.getIdUtilisateur(), nouvelEtat);
        }
    }

    private Utilisateur selectionner() {
        int vueLigne = tableau.getSelectedRow();
        if (vueLigne < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez d'abord un compte.",
                    "Gestion des utilisateurs", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int modeleLigne = tableau.convertRowIndexToModel(vueLigne);
        int id = (Integer) modele.getValueAt(modeleLigne, 0);
        return utilisateurs.stream().filter(utilisateur -> utilisateur.getIdUtilisateur() == id)
                .findFirst().orElse(null);
    }

    private void actualiser() {
        if (controller != null) controller.charger(recherche.getText());
    }

    public void afficherUtilisateurs(List<Utilisateur> nouvelleListe) {
        utilisateurs = List.copyOf(nouvelleListe);
        modele.setRowCount(0);
        for (Utilisateur utilisateur : utilisateurs) {
            modele.addRow(new Object[]{
                    utilisateur.getIdUtilisateur(), utilisateur.getNom(), utilisateur.getPrenom(),
                    utilisateur.getLogin(), valeurOuTiret(utilisateur.getTelephone()),
                    valeurOuTiret(utilisateur.getEmail()), utilisateur.getRole().getLibelle(),
                    utilisateur.isActif() ? "Actif" : "Desactive",
                    utilisateur.getDateCreation() == null ? "" : DATE.format(utilisateur.getDateCreation())});
        }
        statut.setText(utilisateurs.size() + " compte(s)");
        actualiserBoutons();
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Gestion des utilisateurs", JOptionPane.ERROR_MESSAGE);
    }

    public void afficherSucces(String message) {
        JOptionPane.showMessageDialog(this, message, "Gestion des utilisateurs", JOptionPane.INFORMATION_MESSAGE);
    }

    public void setChargement(boolean charge) {
        chargement = charge;
        boutonActualiser.setEnabled(!charge);
        boutonNouveau.setEnabled(!charge);
        recherche.setEnabled(!charge);
        if (charge) statut.setText("Chargement...");
        actualiserBoutons();
    }

    public Utilisateur getAdministrateur() { return administrateur; }
    public String getRecherche() { return recherche.getText(); }

    private void actualiserBoutons() {
        boolean selection = tableau.getSelectedRow() >= 0;
        boutonModifier.setEnabled(selection && !chargement);
        boutonEtat.setEnabled(selection && !chargement);
        if (selection) {
            Utilisateur utilisateur = selectionnerSansMessage();
            if (utilisateur != null) {
                boutonEtat.setText(utilisateur.isActif() ? "Desactiver" : "Reactiver");
                if (utilisateur.getIdUtilisateur() == administrateur.getIdUtilisateur()
                        && utilisateur.isActif()) {
                    boutonEtat.setEnabled(false);
                    boutonEtat.setToolTipText("Un administrateur ne peut pas desactiver son propre compte.");
                } else {
                    boutonEtat.setToolTipText(null);
                }
            }
        } else {
            boutonEtat.setText("Desactiver");
            boutonEtat.setToolTipText(null);
        }
    }

    private Utilisateur selectionnerSansMessage() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) return null;
        int modeleLigne = tableau.convertRowIndexToModel(ligne);
        int id = (Integer) modele.getValueAt(modeleLigne, 0);
        return utilisateurs.stream().filter(utilisateur -> utilisateur.getIdUtilisateur() == id)
                .findFirst().orElse(null);
    }

    private String valeurOuTiret(String valeur) { return valeur == null ? "-" : valeur; }
}
