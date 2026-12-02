package ma.alphapharmacie.view;

import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Champ de date simple, utilisant le même calendrier visuel que le filtre d'activité. */
public final class JavaFxSingleDatePicker extends HBox {
    private static final Locale LOCALE = Locale.forLanguageTag("fr-FR");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE);
    private LocalDate value;
    private YearMonth month;
    private final Label display = new Label();
    private final Button open = new Button();
    private final Popup popup = new Popup();
    private final VBox calendar = new VBox(10);
    private final List<Button> days = new ArrayList<>();

    public JavaFxSingleDatePicker(LocalDate initialValue) {
        value = initialValue;
        month = YearMonth.from(initialValue == null ? LocalDate.now() : initialValue);
        getStyleClass().add("range-date-field");
        setAlignment(Pos.CENTER_LEFT);
        display.getStyleClass().add("range-date-value");
        display.setText(value == null ? "Choisir une date" : FORMAT.format(value));
        display.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(display, Priority.ALWAYS);
        open.setGraphic(Icones.creer(Icones.CALENDRIER, 19, "range-calendar-icon"));
        open.getStyleClass().add("range-calendar-button");
        open.setAccessibleText("Choisir la date d’expiration");
        getChildren().addAll(display, open);
        open.setOnAction(event -> showCalendar());
        display.setOnMouseClicked(event -> showCalendar());
        setOnMouseClicked(event -> { if (event.getTarget() == this) showCalendar(); });
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.getContent().add(calendar);
        String css = JavaFxSingleDatePicker.class.getResource("/ma/alphapharmacie/view/luxe.css").toExternalForm();
        popup.getScene().getStylesheets().add(css);
    }

    public LocalDate getValue() { return value; }

    private void showCalendar() {
        if (popup.isShowing()) { popup.hide(); return; }
        month = YearMonth.from(value == null ? LocalDate.now() : value);
        buildCalendar();
        Bounds bounds = localToScreen(getBoundsInLocal());
        if (bounds != null) popup.show(this, bounds.getMinX(), bounds.getMaxY() + 6);
    }

    private void buildCalendar() {
        calendar.getStyleClass().setAll("range-calendar-popup");
        calendar.setPadding(new Insets(14));
        calendar.setPrefWidth(326);
        calendar.getChildren().clear();
        days.clear();
        Button previous = new Button("‹"), next = new Button("›");
        previous.getStyleClass().add("range-calendar-nav"); next.getStyleClass().add("range-calendar-nav");
        previous.setOnAction(event -> { month = month.minusMonths(1); buildCalendar(); });
        next.setOnAction(event -> { month = month.plusMonths(1); buildCalendar(); });
        String monthName = month.getMonth().getDisplayName(TextStyle.FULL, LOCALE);
        Label monthLabel = new Label(monthName.substring(0, 1).toUpperCase(LOCALE) + monthName.substring(1));
        monthLabel.getStyleClass().add("range-calendar-month");
        Label year = new Label(Integer.toString(month.getYear())); year.getStyleClass().add("range-calendar-year");
        HBox header = new HBox(5, previous, monthLabel, year, next);
        header.setAlignment(Pos.CENTER); header.getStyleClass().add("range-calendar-header");
        HBox.setHgrow(monthLabel, Priority.ALWAYS);
        calendar.getChildren().add(header);

        GridPane grid = new GridPane(); grid.getStyleClass().add("range-calendar-grid");
        grid.setHgap(2); grid.setVgap(3);
        for (int col = 0; col < 7; col++) {
            Label weekday = new Label(DayOfWeek.of(col + 1).getDisplayName(TextStyle.SHORT, LOCALE).replace(".", ""));
            weekday.getStyleClass().add("range-calendar-weekday");
            weekday.setMaxWidth(Double.MAX_VALUE); weekday.setAlignment(Pos.CENTER);
            grid.add(weekday, col, 0); GridPane.setHgrow(weekday, Priority.ALWAYS);
        }
        LocalDate first = month.atDay(1);
        LocalDate start = first.minusDays(first.getDayOfWeek().getValue() - 1L);
        for (int index = 0; index < 42; index++) {
            LocalDate date = start.plusDays(index);
            Button day = new Button(Integer.toString(date.getDayOfMonth()));
            day.getStyleClass().add("range-calendar-day");
            if (!YearMonth.from(date).equals(month)) day.getStyleClass().add("outside-month");
            if (date.equals(LocalDate.now())) day.getStyleClass().add("today");
            if (date.equals(value)) day.getStyleClass().add("range-edge");
            day.setMaxWidth(Double.MAX_VALUE); day.setPrefHeight(37);
            day.setOnAction(event -> { value = date; display.setText(FORMAT.format(date)); popup.hide(); });
            days.add(day); grid.add(day, index % 7, index / 7 + 1); GridPane.setHgrow(day, Priority.ALWAYS);
        }
        calendar.getChildren().add(grid);
        Label hint = new Label("Choisis une date d’expiration"); hint.getStyleClass().add("range-calendar-hint");
        calendar.getChildren().add(hint);
    }
}
