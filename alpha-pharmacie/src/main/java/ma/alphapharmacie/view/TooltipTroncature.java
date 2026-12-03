package ma.alphapharmacie.view;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.text.Text;

/** Affiche le contenu complet au survol uniquement lorsque le texte est tronqué. */
public final class TooltipTroncature {
    private static final Object SUIVI_ACTIVE = new Object();

    private TooltipTroncature() { }

    public static void suivre(Labeled cible) {
        if (Boolean.TRUE.equals(cible.getProperties().get(SUIVI_ACTIVE))) return;
        cible.getProperties().put(SUIVI_ACTIVE, Boolean.TRUE);
        Tooltip info = new Tooltip();
        Runnable actualiser = () -> actualiser(cible, info);
        cible.textProperty().addListener((observable, oldValue, newValue) -> planifier(actualiser));
        cible.fontProperty().addListener((observable, oldValue, newValue) -> planifier(actualiser));
        cible.widthProperty().addListener((observable, oldValue, newValue) -> planifier(actualiser));
        cible.heightProperty().addListener((observable, oldValue, newValue) -> planifier(actualiser));
        cible.insetsProperty().addListener((observable, oldValue, newValue) -> planifier(actualiser));
        planifier(actualiser);
    }

    private static void planifier(Runnable action) {
        Platform.runLater(action);
    }

    private static void actualiser(Labeled cible, Tooltip info) {
        String texte = cible.getText();
        if (texte == null || texte.isBlank() || cible.getWidth() <= 0) {
            Tooltip.uninstall(cible, info);
            return;
        }
        Insets insets = cible.getInsets();
        double largeurUtile = Math.max(0, cible.getWidth() - insets.getLeft() - insets.getRight() - 8);
        double hauteurUtile = Math.max(0, cible.getHeight() - insets.getTop() - insets.getBottom() - 4);
        Text mesure = new Text(texte);
        mesure.setFont(cible.getFont());
        boolean tronque;
        if (cible.isWrapText() && largeurUtile > 0) {
            mesure.setWrappingWidth(largeurUtile);
            tronque = mesure.getLayoutBounds().getHeight() > hauteurUtile + 1;
        } else {
            tronque = mesure.getLayoutBounds().getWidth() > largeurUtile + 1;
        }
        Tooltip.uninstall(cible, info);
        if (tronque) {
            info.setText(texte);
            Tooltip.install(cible, info);
        }
    }
}
