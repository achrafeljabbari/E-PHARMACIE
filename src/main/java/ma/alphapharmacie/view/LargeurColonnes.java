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
        table.getColumns().addListener((ListChangeListener<TableColumn<T, ?>>) change -> timer.playFromStart());
        Platform.runLater(timer::playFromStart);
    }

    private static <T> void ajuster(TableView<T> table) {
        double disponible = table.getWidth() - table.getInsets().getLeft()
                - table.getInsets().getRight() - 26;
        List<TableColumn<T, ?>> columns = table.getColumns();
        if (columns.isEmpty() || disponible < 120) return;

        double[] minimums = new double[columns.size()];
        double[] souhaites = new double[columns.size()];
        double sommeSouhaitee = 0;
        for (int i = 0; i < columns.size(); i++) {
            TableColumn<T, ?> column = columns.get(i);
            String header = column.getGraphic() instanceof Labeled label
                    ? label.getText() : column.getText();
            double largeurTitre = largeur(header);
            double largeurContenu = largeurTitre;
            for (T item : table.getItems()) {
                try {
                    Object value = column.getCellData(item);
                    if (value != null) largeurContenu = Math.max(largeurContenu, largeur(String.valueOf(value)));
                } catch (RuntimeException ignored) {
                    // Une valeur momentanément indisponible ne doit pas bloquer le rendu du tableau.
                }
            }
            // Keep the complete longest visible value readable. If all columns
            // cannot fit, TableView provides horizontal scrolling instead of
            // compressing text into JavaFX's ellipsis.
            double minimum = Math.max(Math.max(78, largeurTitre + 30), column.getMinWidth());
            double desire = Math.max(minimum, largeurContenu + 34);
            minimums[i] = minimum;
            souhaites[i] = desire;
            sommeSouhaitee += desire;
        }

        double[] largeurs = new double[columns.size()];
        if (sommeSouhaitee >= disponible) {
            System.arraycopy(souhaites, 0, largeurs, 0, columns.size());
        } else {
            System.arraycopy(souhaites, 0, largeurs, 0, columns.size());
            double restant = disponible - sommeSouhaitee;
            double poidsTotal = sommeSouhaitee;
            for (int i = 0; i < columns.size(); i++) {
                largeurs[i] += restant * (souhaites[i] / poidsTotal);
            }
        }

        for (int i = 0; i < columns.size(); i++) {
            TableColumn<T, ?> column = columns.get(i);
            column.setMinWidth(minimums[i]);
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
