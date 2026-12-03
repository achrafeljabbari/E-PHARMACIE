package ma.alphapharmacie.view;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Icônes SVG de l’interface, dessinées en vectoriel et colorées par le thème CSS. */
public final class Icones {
    public static final String CLIENTS = "clients";
    public static final String DASHBOARD = "dashboard";
    public static final String CLIENTS_MENU = "clients-menu";
    public static final String MEDICAMENT = "medicament";
    public static final String CHIFFRE_AFFAIRES = "chiffre-affaires";
    public static final String STOCK_FAIBLE = "stock-faible";
    public static final String VENTES = "ventes";
    public static final String DECONNEXION = "deconnexion";
    public static final String DEMANDE = "demande";
    public static final String HISTORIQUE = "historique";
    public static final String CATALOGUE = "catalogue";
    public static final String NOUVELLE_VENTE = "nouvelle-vente";
    public static final String ACTUALISER = "actualiser";
    public static final String AJOUTER = "ajouter";
    public static final String FOURNISSEUR = "fournisseur";
    public static final String APPROVISIONNEMENT = "approvisionnement";
    public static final String UTILISATEUR = "utilisateur";
    public static final String TELECHARGER = "telecharger";
    public static final String IMPRIMER = "imprimer";
    public static final String SUPPRIMER = "supprimer";
    public static final String RECHERCHER = "rechercher";
    public static final String SAUVEGARDER = "sauvegarder";
    public static final String BEST_SELLER = "best-seller";
    public static final String CATEGORIE = "categorie";
    public static final String RETOUR = "retour";
    public static final String MENU_REPLIER = "menu-replier";
    public static final String CALENDRIER = "calendrier";
    public static final String HISTORIQUE_ACTIVITE = "historique-activite";

    private Icones() { }

    public static boolean estConnue(String nom) {
        return CLIENTS.equals(nom) || DASHBOARD.equals(nom) || CLIENTS_MENU.equals(nom) || MEDICAMENT.equals(nom)
                || CHIFFRE_AFFAIRES.equals(nom) || STOCK_FAIBLE.equals(nom) || VENTES.equals(nom)
                || DECONNEXION.equals(nom) || DEMANDE.equals(nom) || HISTORIQUE.equals(nom)
                || CATALOGUE.equals(nom) || NOUVELLE_VENTE.equals(nom) || ACTUALISER.equals(nom)
                || AJOUTER.equals(nom) || FOURNISSEUR.equals(nom)
                || APPROVISIONNEMENT.equals(nom) || UTILISATEUR.equals(nom) || TELECHARGER.equals(nom)
                || IMPRIMER.equals(nom) || SUPPRIMER.equals(nom) || RECHERCHER.equals(nom)
                || SAUVEGARDER.equals(nom) || BEST_SELLER.equals(nom) || CATEGORIE.equals(nom)
                || RETOUR.equals(nom) || MENU_REPLIER.equals(nom) || CALENDRIER.equals(nom)
                || HISTORIQUE_ACTIVITE.equals(nom);
    }

    public static Node creer(String nom, double taille, String classe) {
        SVGPath path = new SVGPath();
        path.setContent(switch (nom) {
            case CLIENTS -> "M1,20V17.2q0-.85.44-1.56.44-.71 1.16-1.09 1.55-.78 3.15-1.16T9,13t3.25,.39t3.15,1.16q.72,.38 1.16,1.09T17,17.2V20H1Zm18,0V17q0-1.1-.61-2.11-.61-1.01-1.74-1.74 1.27,.15 2.4,.51 1.13,.36 2.1,.89.9,.5 1.38,1.11T23,17v3H19ZM6.18,10.83Q5,9.65 5,8T6.18,5.18 9,4t2.83,1.18T13,8t-1.17,2.82T9,12 6.18,10.83Zm11.65,0Q16.65,12 15,12q-.27,0-.7-.06t-.7-.14q.67-.8 1.04-1.78T15,8t-.36-2.03T13.6,4.2q.35-.13.7-.16T15,4q1.65,0 2.82,1.18T19,8t-1.18,2.82ZM3,18H15V17.2q0-.27-.14-.5-.14-.22-.36-.35-1.35-.68-2.72-1.01T9,15t-2.77,.34-2.73,1.01q-.22,.13-.36,.35Q3,16.93 3,17.2V18Zm7.41-8.59Q11,8.82 11,8t-.59-1.41T9,6q-.82,0-1.41,.59T7,8t.59,1.41T9,10q.83,0 1.41-.59Z";
            case DASHBOARD -> "M6,19H9V13h6v6h3V10L12,5.5 6,10v9ZM4,21V9l8-6 8,6V21H13V15H11v6H4Zm8-8.75Z";
            case CLIENTS_MENU -> "M7.18,10.83Q6,9.65 6,8t1.18-2.82T10,4t2.83,1.18T14,8t-1.17,2.82T10,12 7.18,10.83ZM2,20v-2.8q0-.82.43-1.55t1.17-1.1q1.27-.65 2.88-1.1T10,13q.2,0 .35,0t.3,.05q-.2,.45-.34,.94T10.1,15H10q-1.78,0-3.19,.45T4.5,16.35q-.22,.13-.36,.35T4,17.2V18h6.3q.15,.52 .4,1.04T11.25,20H2Zm14,1-.3-1.5q-.3-.13-.56-.26T14.6,18.9l-1.45,.45-1-1.7 1.15-1q-.05-.35-.05-.65t.05-.65l-1.15-1 1-1.7 1.45,.5q.27-.2 .54-.34t.56-.26L16,11h2l.3,1.5q.3,.13 .56,.27t.54,.38l1.45-.5 1,1.75-1.15,1q.05,.3 .05,.62t-.05,.63l1.15,1-1,1.7-1.45-.45q-.28,.2-.54,.34t-.56,.26L18,21h-2Zm2.41-3.59Q19,16.83 19,16t-.59-1.41T17,14t-1.41,.59T15,16t.59,1.41T17,18t1.41-.59ZM10,10Zm.3,8Z";
            case MEDICAMENT -> "M8.63,21q-2.35,0-3.99-1.64T3,15.38q0-1.13.43-2.15T4.65,11.4L11.4,4.65q.8-.8 1.83-1.23T15.38,3q2.35,0 3.99,1.64T21,8.63q0,1.13-.42,2.15T19.35,12.6L12.6,19.35q-.8,.8-1.83,1.22T8.63,21Zm6.65-7.15 2.67-2.65q.5-.5.78-1.18T19,8.63q0-1.5-1.06-2.56T15.38,5q-.72,0-1.4,.27T12.8,6.05L10.15,8.73l5.13,5.13ZM8.63,19q.72,0 1.4-.27t1.18-.78l2.65-2.67-5.13-5.13-2.68,2.65q-.5,.5-.78,1.18T5,15.38q0,1.5 1.06,2.56T8.63,19Z";
            case CHIFFRE_AFFAIRES -> "M3,21V19l2-2v4H3Zm4,0V15l2-2v8H7Zm4,0V13l2,2.03V21H11Zm4,0V15.03l2-2V21H15Zm4,0V11l2-2V21H19ZM3,15.83V13l7-7 4,4 7-7V5.82l-7,7-4-4-7,7Z";
            case STOCK_FAIBLE -> "M1,21 12,2 23,21H1Zm3.45-2h15.1L12,6 4.45,19Zm8.26-1.29Q13,17.43 13,17t-.29-.71T12,16t-.71,.29T11,17t.29,.71T12,18t.71-.29ZM11,15h2V10H11v5Z";
            case VENTES -> "M4,22q-.82,0-1.41-.59T2,20V8q0-.82.59-1.41T4,6h4V4q0-.83.59-1.41T10,2h4q.83,0 1.41,.59T16,4v2h4q.83,0 1.41,.59T22,8v12q0,.82-.59,1.41T20,22H4Zm0-2H20V8H4v12ZM10,6h4V4H10v2ZM4,20V8v12Zm7-5v3h2v-3h3v-2h-3v-3h-2v3H8v2h3Z";
            case DECONNEXION -> "M5,21q-.83,0-1.41-.59T3,19V5Q3,4.17 3.59,3.59T5,3h7V5H5V19h7v2H5Zm11-4-1.38-1.45L17.18,13H9V11h8.18l-2.55-2.55L16,7l5,5-5,5Z";
            case DEMANDE -> "M4,22q-.82,0-1.41-.59T2,20V8Q2,7.18 2.59,6.59T4,6H8V4q0-.83.59-1.41T10,2h4q.83,0 1.41,.59T16,4V6h4q.83,0 1.41,.59T22,8V20q0,.82-.59,1.41T20,22H4Zm0-2H20V8H4v12ZM10,6h4V4H10v2ZM4,20V8v12Zm7-5v3h2V15h3V13h-3V10h-2v3H8v2h3Z";
            case HISTORIQUE -> "M12,21q-3.45,0-6.01-2.29T3.05,13H5.1q.35,2.6 2.31,4.3T12,19q2.93,0 4.96-2.04T19,12q0-2.93-2.04-4.96T12,5q-1.72,0-3.22,.8T6.25,8H9v2H3V4H5V6.35q1.28-1.6 3.11-2.47T12,3q1.88,0 3.51,.71t2.85,1.93 1.93,2.85T21,12t-.71,3.51-1.93,2.85-2.85,1.93T12,21Zm2.8-4.8L11,12.4V7h2v4.6l3.2,3.2-1.4,1.4Z";
            case CATALOGUE -> "M8,21V16H3V8H8V3h8V8h5v8H16v5H8Zm2-2h4V14h5V10H14V5H10v5H5v4h5v5Z";
            case NOUVELLE_VENTE -> "M11,13H5V11h6V5h2v6h6v2H13v6H11V13Z";
            case ACTUALISER -> "M12,20q-3.35,0-5.68-2.32T4,12 6.33,6.32 12,4q1.73,0 3.3,.71T18,6.75V4h2v7h-7V9h4.2q-.8-1.4-2.19-2.2T12,6Q9.5,6 7.75,7.75T6,12t1.75,4.25T12,18q1.93,0 3.48-1.1T17.65,14h2.1q-.7,2.65-2.85,4.32T12,20Z";
            case AJOUTER -> "M10,4h4v6h6v4h-6v6h-4v-6H4v-4h6V4Z";
            case FOURNISSEUR -> "M4.88,19.13Q4,18.25 4,17H1.5l.45-2h2.83q.42-.47 1-.74T7,14t1.22.26q.58.26 1,.74h4.18l2.1-9H4.55l.1-.43q.15-.69.69-1.13T6.6,4H18l-.92,4H20l3,4-1,5h-2q0,1.25-.88,2.13T17,20t-2.13-.88T14,17h-4q0,1.25-.88,2.13T7,20t-2.12-.87ZM15.93,13h4.82l.1-.53L19,10h-2.37l-.7,3ZM15.45,6.18 15.5,6l-2.1,9 .05-.18 .85-3.65 1.15-5ZM.5,13.33l.5-2H6.5l-.5,2H.5Zm2-3.66 .5-2H9.5l-.5,2H2.5ZM7,18q.43,0 .71-.29T8,17t-.29-.71T7,16t-.71.29T6,17t.29.71T7,18Zm10,0q.43,0 .71-.29T18,17t-.29-.71T17,16t-.71.29T16,17t.29.71T17,18Z";
            case APPROVISIONNEMENT -> "M5,22q-.83,0-1.41-.59T3,20V8.73Q2.55,8.45 2.28,8.01T2,7V4q0-.83.59-1.41T4,2H20q.83,0 1.41.59T22,4V7q0,.57-.27,1.01T21,8.73V20q0,.82-.59,1.41T19,22H5ZM5,9V20H19V9H5ZM4,7H20V4H4V7Zm5,7h6V12H9v2Zm3,0.5Z";
            case UTILISATEUR -> "M12.5,11.95q.73-.8 1.11-1.82T14,8t-.39-2.12T12.5,4.05Q14,4.25 15,5.38T16,8t-1,2.63t-2.5,1.32ZM18,20V17q0-.9-.4-1.71t-1.05-1.44q1.27,.45 2.36,1.16T20,17v3H18Zm2-7V11H18V9h2V7h2V9h2v2H22v2H20ZM5.18,10.83Q4,9.65 4,8t1.18-2.82T8,4t2.83,1.18T12,8t-1.17,2.83T8,12t-2.82-1.17ZM0,20v-2.8q0-.85.44-1.56t1.16-1.09q1.55-.78 3.15-1.16T8,13t3.25,.39 3.15,1.16q.72,.38 1.16,1.09T16,17.2V20H0ZM8,10q.83,0 1.41-.59T10,8t-.59-1.41T8,6q-.82,0-1.41,.59T6,8t.59,1.41T8,10ZM2,18H14v-.8q0-.27-.14-.5t-.36-.35q-1.35-.68-2.72-1.01T8,15t-2.77,.34-2.73,1.01q-.22,.13-.36,.35T2,17.2v.8Z";
            case TELECHARGER -> "M12,16L7,11L8.4,9.55l2.6,2.6V4h2v8.15l2.6-2.6L17,11l-5,5ZM6,20q-.82,0-1.41-.59T4,18V15H6v3H18V15h2v3q0,.82-.59,1.41T18,20H6Z";
            case IMPRIMER -> "M16,8V5H8V8H6V3H18V8H16ZM4,10q0,0 .29,0T5,10H19q.43,0 .71,0T20,10H18H6H4Zm14,2.5q.43,0 .71-.29T19,11.5t-.29-.71T18,10.5t-.71.29T17,11.5t.29.71ZM16,19V15H8v4h8Zm2,2H6V17H2V11Q2,9.73 2.88,8.86T5,8H19q1.28,0 2.14,.86T22,11v6H18v4Zm2-6V11q0-.43-.29-.71T19,10H5q-.42,0-.71.29T4,11v4H6V13H18v2h2Z";
            case SUPPRIMER -> "M7,21q-.82,0-1.41-.59T5,19V6H4V4H9V3h6V4h5V6H19V19q0,.82-.59,1.41T17,21H7ZM17,6H7V19H17V6ZM9,17h2V8H9v9Zm4,0h2V8H13v9Z";
            case RECHERCHER -> "M19.6,21l-6.3-6.3q-.75,.6-1.72,.95T9.5,16q-2.72,0-4.61-1.89Q3,12.23 3,9.5q0-2.73 1.89-4.61T9.5,3t4.61,1.89T16,9.5q0,1.1-.35,2.07T14.7,13.3L21,19.6 19.6,21ZM9.5,14q1.88,0 3.19-1.31T14,9.5t-1.31-3.19T9.5,5 6.31,6.31 5,9.5t1.31,3.19T9.5,14Z";
            case SAUVEGARDER -> "M21,7V19q0,.82-.59,1.41T19,21H5q-.83,0-1.41-.59T3,19V5Q3,4.17 3.59,3.59T5,3H17l4,4ZM19,7.85L16.15,5H5V19H19V7.85ZM14.12,17.13Q15,16.25 15,15t-.88-2.13T12,12t-2.12,.88T9,15t.88,2.13T12,18t2.12-.87ZM6,10h9V6H6v4Z";
            case BEST_SELLER -> "M5,20V18H19v2H5Zm0-3.5L3.73,8.48q-.05,0-.11,.01T3.5,8.5q-.63,0-1.06-.44T2,7t.44-1.06T3.5,5.5t1.06,.44T5,7q0,.18-.04,.32T4.88,7.6L8,9l3.13-4.28q-.27-.2-.45-.52T10.5,3.5q0-.63 .44-1.06T12,2t1.06,.44T13.5,3.5q0,.38-.17,.7T12.88,4.72L16,9l3.13-1.4q-.05-.13-.09-.27T19,7q0-.63 .44-1.06T20.5,5.5t1.06,.44T22,7t-.44,1.06T20.5,8.5q-.05,0-.11-.01t-.11-.01L19,16.5H5Zm1.7-2H17.3l.65-4.18-2.62,1.15L12,6.9 8.68,11.48 6.05,10.33 6.7,14.5Z";
            case CATEGORIE -> "M15.19,18.69q1.31-1.31 1.31-3.19t-1.31-3.19T12,11 8.81,12.31 7.5,15.5t1.31,3.19T12,20t3.19-1.31ZM9.08,9.7q.5-.28 1.06-.44t1.14-.21L8.75,4H6.25l2.83,5.7Zm5.85,0L17.78,4h-2.53L13.13,8.25l.47,.95q.35,.1 .67,.21t.66,.29ZM6.4,18.8q-.42-.73-.66-1.56T5.5,15.5t.24-1.74T6.4,12.2q-1.05,.35-1.73,1.24T4,15.5t.67,2.06T6.4,18.8Zm11.2,0q1.05-.35 1.73-1.24T20,15.5t-.67-2.06T17.6,12.2q.43,.72 .66,1.56T18.5,15.5t-.24,1.74-.66,1.56ZM12,22q-1.05,0-1.91-.29T8.4,20.93q-.22,.05-.45,.06T7.48,21Q5.2,21 3.6,19.4T2,15.53q0-2.18 1.45-3.73t3.58-1.72L3,2h7l2,4 2-4h7l-4,8.02q2.13,.2 3.56,1.75T22,15.5q0,2.3-1.6,3.9T16.5,21q-.22,0-.46-.01t-.46-.06q-.78,.5-1.68,.79T12,22Zm0-6.5Z";
            case RETOUR -> "M7.83,13l5.6,5.6L12,20L4,12l8-8l1.43,1.4L7.83,11H20v2H7.83Z";
            case MENU_REPLIER -> "M3,18V16H21v2H3Zm0-5V11H21v2H3ZM3,8V6H21v2H3Z";
            case CALENDRIER -> "M5,22q-.83,0-1.41-.59T3,20V6q0-.82.59-1.41T5,4H6V2H8V4h8V2h2V4h1q.83,0 1.41,.59T21,6V20q0,.82-.59,1.41T19,22H5Zm0-2H19V10H5V20ZM5,8H19V6H5V8Zm0,0V6v2Zm7,6q-.42,0-.71-.29T11,13t.29-.71T12,12t.71,.29T13,13t-.29,.71T12,14Zm-4,0q-.42,0-.71-.29T7,13t.29-.71T8,12t.71,.29T9,13t-.29,.71T8,14Zm8,0q-.42,0-.71-.29T15,13t.29-.71T16,12t.71,.29T17,13t-.29,.71T16,14Zm-4,4q-.42,0-.71-.29T11,17t.29-.71T12,16t.71,.29T13,17t-.29,.71T12,18Zm-4,0q-.42,0-.71-.29T7,17t.29-.71T8,16t.71,.29T9,17t-.29,.71T8,18Zm8,0q-.42,0-.71-.29T15,17t.29-.71T16,16t.71,.29T17,17t-.29,.71T16,18Z";
            case HISTORIQUE_ACTIVITE -> "M12,22q-3.88,0-6.73-2.57T2.05,13H4.08q.38,3.02 2.64,5.01T12,20q3.35,0 5.68-2.32T20,12 17.68,6.32 12,4Q9.85,4 8.01,5.06T5.1,8H8v2H2.2Q2.93,6.5 5.68,4.25T12,2q2.08,0 3.9,.79t3.17,2.14q1.35,1.35 2.14,3.17Q22,9.92 22,12t-.79,3.9-2.14,3.17q-1.35,1.35-3.17,2.14T12,22Zm2.8-5.8L11,12.4V7h2v4.6l3.2,3.2-1.4,1.4Z";
            default -> throw new IllegalArgumentException("Icône inconnue : " + nom);
        });
        double echelle = taille / 24.0;
        path.setScaleX(echelle);
        path.setScaleY(echelle);
        path.getStyleClass().addAll("app-svg-icon", classe);
        StackPane conteneur = new StackPane(path);
        conteneur.setMinSize(taille, taille);
        conteneur.setPrefSize(taille, taille);
        conteneur.setMaxSize(taille, taille);
        conteneur.setMouseTransparent(true);
        return conteneur;
    }
}
