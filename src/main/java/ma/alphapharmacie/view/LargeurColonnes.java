package ma.alphapharmacie.view;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.List;

/** Ajuste les colonnes au contenu disponible et réutilise l'espace lors du redimensionnement. */
public final class LargeurColonnes {
    private static final Object TIMER_KEY = new Object();
    private static final Font MESURE = Font.font("Outfit", 13);

    private LargeurColonnes() { }

    public static <T> void suivre(TableView<T> table) {
        if (table.getProperties().containsKey(TIMER_KEY)) return;
        PauseTransition timer = new PauseTransition(Duration.millis(100));
        timer.setOnFinished(event -> ajuster(table));
        table.getProperties().put(TIMER_KEY, timer);
        table.widthProperty().addListener((observable, oldWidth, newWidth) -> timer.playFromStart());
        table.getItems().addListener((ListChangeListener<T>) change -> timer.playFromStart());
        Platform.runLater(timer::playFromStart);
    }

    private static <T> void ajuster(TableView<T> table) {
        double disponible = table.getWidth() - table.getInsets().getLeft()
                - table.getInsets().getRight() - 26;
        List<TableColumn<T, ?>> columns = table.getColumns();
        if (columns.isEmpty() || disponible < 120) return;

        double[] minimums = new double[columns.size()];
        double[] souhaites = new double[columns.size()];
        double sommeMin = 0;
        double sommeSouhaitee = 0;
        for (int i = 0; i < columns.size(); i++) {
            TableColumn<T, ?> column = columns.get(i);
            String header = column.getGraphic() instanceof Labeled label
                    ? label.getText() : column.getText();
            double largeurTitre = largeur(header);
            double largeurContenu = largeurTitre;
            int compteur = 0;
            for (T item : table.getItems()) {
                if (compteur++ >= 200) break;
                try {
                    Object value = column.getCellData(item);
                    if (value != null) largeurContenu = Math.max(largeurContenu, largeur(String.valueOf(value)));
                } catch (RuntimeException ignored) {
                    // Une valeur momentanément indisponible ne doit pas bloquer le rendu du tableau.
                }
            }
            double minimum = Math.min(180, Math.max(78, largeurTitre + 30));
            double desire = Math.min(420, Math.max(minimum, largeurContenu + 30));
            minimums[i] = minimum;
            souhaites[i] = desire;
            sommeMin += minimum;
            sommeSouhaitee += desire;
        }

        double[] largeurs = new double[columns.size()];
        if (sommeMin >= disponible) {
            for (int i = 0; i < columns.size(); i++) {
                largeurs[i] = Math.max(48, disponible * (minimums[i] / sommeMin));
            }
        } else {
            double budget = disponible - sommeMin;
            double demandeFlexible = sommeSouhaitee - sommeMin;
            if (demandeFlexible > budget) {
                for (int i = 0; i < columns.size(); i++) {
                    double flex = souhaites[i] - minimums[i];
                    largeurs[i] = minimums[i] + budget * (flex / demandeFlexible);
                }
            } else {
                for (int i = 0; i < columns.size(); i++) largeurs[i] = souhaites[i];
                double restant = budget - demandeFlexible;
                for (int i = 0; i < columns.size(); i++) {
                    double poids = souhaites[i] / sommeSouhaitee;
                    largeurs[i] += restant * poids;
                }
            }
        }

        for (int i = 0; i < columns.size(); i++) {
            TableColumn<T, ?> column = columns.get(i);
            column.setMinWidth(sommeMin >= disponible ? largeurs[i] : minimums[i]);
            column.setPrefWidth(largeurs[i]);
        }
    }

    private static double largeur(String value) {
        if (value == null || value.isBlank()) return 0;
        Text text = new Text(value);
        text.setFont(MESURE);
        return text.getLayoutBounds().getWidth();
    }
}
