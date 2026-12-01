package ma.alphapharmacie.view;

import ma.alphapharmacie.controller.GestionMedicamentsController;
import ma.alphapharmacie.dao.MedicamentDAO;
import ma.alphapharmacie.model.Medicament;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.service.GestionMedicamentsService;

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
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Catalogue consultable par tout compte actif; edition reservee aux roles metier autorises. */
public final class GestionMedicamentsView extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final Utilisateur utilisateur;
    private final boolean peutModifier;
    private final JTextField recherche = new JTextField(24);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton nouveau = new JButton("Nouveau medicament");
    private final JButton modifier = new JButton("Modifier la fiche");
    private final JButton etat = new JButton("Archiver");
    private final JLabel statut = new JLabel(" ", SwingConstants.LEFT);
    private final DefaultTableModel modele = new DefaultTableModel(new Object[]{
            "ID", "Medicament", "Type", "Prix de vente", "Disponible", "Seuil", "Stock", "Expiration", "Categories", "Etat"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 || columnIndex == 4 || columnIndex == 5 ? Integer.class : String.class;
        }
    };
    private final JTable tableau = new JTable(modele);
    private List<Medicament> medicaments = List.of();
    private GestionMedicamentsController controller;
    private Timer temporisateurRecherche;
    private boolean chargement;

    public GestionMedicamentsView(Utilisateur utilisateur) {
        super("Medicaments et stocks - ALPHA PHARMACIE");
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour consulter le catalogue.");
        }
        this.utilisateur = utilisateur;
        this.peutModifier = utilisateur.getRole() == Role.ADMIN
                || utilisateur.getRole() == Role.ASSISTANT_PHARMACIEN;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1180, 590);
        setMinimumSize(new java.awt.Dimension(980, 470));
        setLocationRelativeTo(null);
        controller = new GestionMedicamentsController(
                new GestionMedicamentsService(new MedicamentDAO()), this, utilisateur);

        JLabel titre = new JLabel("Catalogue des medicaments et consultation du stock");
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 21f));
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        recherchePanel.add(new JLabel("Recherche (nom, ID, type ou categorie)"));
        recherchePanel.add(recherche);
        recherchePanel.add(actualiser);
        JPanel entete = new JPanel(new BorderLayout(6, 6));
        entete.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        entete.add(titre, BorderLayout.NORTH);
        entete.add(recherchePanel, BorderLayout.SOUTH);

        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setRowHeight(25);
        tableau.setAutoCreateRowSorter(true);
        int[] largeurs = {45, 180, 115, 100, 75, 55, 95, 90, 145, 90};
        for (int i = 0; i < largeurs.length; i++) {
            tableau.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        JScrollPane liste = new JScrollPane(tableau);
        liste.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        actions.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        if (peutModifier) {
            actions.add(nouveau);
            actions.add(modifier);
            actions.add(etat);
        }
        actions.add(statut);
        JLabel noteStock = new JLabel("La quantite est geree par les receptions et les ventes.");
        noteStock.setBorder(BorderFactory.createEmptyBorder(0, 20, 12, 20));
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(actions, BorderLayout.NORTH);
        bas.add(noteStock, BorderLayout.SOUTH);

        add(entete, BorderLayout.NORTH);
        add(liste, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        actualiser.addActionListener(event -> charger());
        nouveau.addActionListener(event -> ouvrirFormulaire(null));
        modifier.addActionListener(event -> {
            Medicament selection = selectionner();
            if (selection != null) ouvrirFormulaire(selection);
        });
        etat.addActionListener(event -> basculerEtat());
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserBoutons());
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { planifierRecherche(); }
        });
        temporisateurRecherche = new Timer(300, event -> charger());
        temporisateurRecherche.setRepeats(false);
        actualiserBoutons();
        charger();
    }

    private void ouvrirFormulaire(Medicament existant) {
        MedicamentFormDialog.SaisieMedicament saisie = new MedicamentFormDialog(this, existant).afficher();
        if (saisie == null) return;
        if (existant == null) {
            controller.creer(saisie.nom(), saisie.description(), saisie.prix(), saisie.seuil(),
                    saisie.expiration(), saisie.type());
        } else {
            controller.modifier(existant.id(), saisie.nom(), saisie.description(), saisie.prix(),
                    saisie.seuil(), saisie.expiration(), saisie.type());
        }
    }

    private void basculerEtat() {
        Medicament selection = selectionner();
        if (selection == null) return;
        boolean nouvelEtat = !selection.actif();
        String action = nouvelEtat ? "reactiver" : "archiver";
        int choix = JOptionPane.showConfirmDialog(this,
                "Voulez-vous " + action + " le medicament « " + selection.nom() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) controller.changerEtat(selection.id(), nouvelEtat);
    }

    private Medicament selectionner() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez d'abord un medicament.",
                    "Catalogue", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int index = tableau.convertRowIndexToModel(ligne);
        int id = (Integer) modele.getValueAt(index, 0);
        return medicaments.stream().filter(medicament -> medicament.id() == id).findFirst().orElse(null);
    }

    private void charger() {
        if (controller != null) controller.charger(recherche.getText());
    }

    private void planifierRecherche() {
        if (temporisateurRecherche != null) temporisateurRecherche.restart();
    }

    public void afficherMedicaments(List<Medicament> resultat) {
        medicaments = List.copyOf(resultat);
        modele.setRowCount(0);
        NumberFormat monnaie = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("fr-MA"));
        int faibles = 0;
        for (Medicament medicament : medicaments) {
            boolean faible = medicament.isStockFaible();
            if (faible) faibles++;
            modele.addRow(new Object[]{medicament.id(), medicament.nom(), medicament.typeProduit().getLibelle(),
                    monnaie.format(medicament.prixVente()), medicament.quantiteDisponible(),
                    medicament.seuilMinimum(), faible ? "Stock faible" : "Suffisant",
                    medicament.dateExpiration() == null ? "-" : DATE.format(medicament.dateExpiration()),
                    medicament.categories().isEmpty() ? "-" : String.join(", ", medicament.categories()),
                    medicament.actif() ? "Actif" : "Archive"});
        }
        statut.setText(medicaments.size() + " produit(s) — " + faibles + " sous le seuil");
        actualiserBoutons();
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Catalogue", JOptionPane.ERROR_MESSAGE);
    }

    public void afficherSucces(String message) {
        JOptionPane.showMessageDialog(this, message, "Catalogue", JOptionPane.INFORMATION_MESSAGE);
    }

    public void setChargement(boolean charge) {
        chargement = charge;
        recherche.setEnabled(!charge);
        actualiser.setEnabled(!charge);
        nouveau.setEnabled(!charge && peutModifier);
        if (charge) statut.setText("Chargement...");
        actualiserBoutons();
    }

    public String getRecherche() { return recherche.getText(); }

    private void actualiserBoutons() {
        boolean selection = tableau.getSelectedRow() >= 0;
        modifier.setEnabled(peutModifier && selection && !chargement);
        etat.setEnabled(peutModifier && selection && !chargement);
        if (selection) {
            Medicament medicament = selectionnerSansMessage();
            if (medicament != null) etat.setText(medicament.actif() ? "Archiver" : "Reactiver");
        } else {
            etat.setText("Archiver");
        }
    }

    private Medicament selectionnerSansMessage() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) return null;
        int index = tableau.convertRowIndexToModel(ligne);
        int id = (Integer) modele.getValueAt(index, 0);
        return medicaments.stream().filter(medicament -> medicament.id() == id).findFirst().orElse(null);
    }
}
