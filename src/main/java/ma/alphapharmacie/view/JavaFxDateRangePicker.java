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
import java.util.function.Consumer;

/** Sélecteur de période compact, avec un calendrier unique pour les deux bornes. */
public final class JavaFxDateRangePicker extends HBox {
    public record Period(LocalDate start, LocalDate end) { }

    private static final Locale LOCALE = Locale.forLanguageTag("fr-FR");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE);
    private LocalDate start = LocalDate.now();
    private LocalDate end = LocalDate.now();
    private LocalDate previewEnd;
    private LocalDate previousStart;
    private LocalDate previousEnd;
    private YearMonth displayedMonth = YearMonth.now();
    private Consumer<Period> onChange = ignored -> { };
    private final Label startValue = new Label();
    private final Label endValue = new Label();
    private final Popup popup = new Popup();
    private final VBox calendar = new VBox(10);
    private final List<Button> dayButtons = new ArrayList<>();
    private boolean choosingEnd;

    public JavaFxDateRangePicker() {
        getStyleClass().add("date-range-picker");
        setSpacing(16);
        setAlignment(Pos.BOTTOM_LEFT);
        setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(dateField("Du", startValue), dateField("Au", endValue));
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.getContent().add(calendar);
        popup.setOnHidden(event -> {
            if (end == null) {
                start = previousStart;
                end = previousEnd;
                previewEnd = null;
                actualiserValeurs();
            }
        });
        String css = JavaFxDateRangePicker.class.getResource("/ma/alphapharmacie/view/luxe.css").toExternalForm();
        if (!popup.getScene().getStylesheets().contains(css)) popup.getScene().getStylesheets().add(css);
        actualiserValeurs();
    }

    public LocalDate getStart() { return start; }
    public LocalDate getEnd() { return end; }

    public void setRange(LocalDate newStart, LocalDate newEnd) {
        if (newStart == null || newEnd == null) return;
        if (newStart.isAfter(newEnd)) {
            LocalDate temp = newStart; newStart = newEnd; newEnd = temp;
        }
        start = newStart; end = newEnd;
        displayedMonth = YearMonth.from(start);
        actualiserValeurs();
        onChange.accept(new Period(start, end));
    }

    public void setOnRangeChanged(Consumer<Period> listener) {
        onChange = listener == null ? ignored -> { } : listener;
    }

    private VBox dateField(String title, Label value) {
        Label label = new Label(title);
        label.getStyleClass().add("form-label");
        value.getStyleClass().add("range-date-value");
        value.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(value, Priority.ALWAYS);
        Button calendarButton = new Button();
        calendarButton.setGraphic(Icones.creer(Icones.CALENDRIER, 18, "range-calendar-icon"));
        calendarButton.getStyleClass().add("range-calendar-button");
        calendarButton.setAccessibleText("Choisir une date pour « " + title + " »");
        HBox field = new HBox(8, value, calendarButton);
        field.setAlignment(Pos.CENTER_LEFT);
        field.getStyleClass().add("range-date-field");
        calendarButton.setOnAction(event -> ouvrirCalendrier(title.equals("Au"), field));
        field.setOnMouseClicked(event -> ouvrirCalendrier(title.equals("Au"), field));
        VBox wrapper = new VBox(5, label, field);
        wrapper.setPrefWidth(265);
        wrapper.setMinWidth(140);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    private void ouvrirCalendrier(boolean endField, javafx.scene.Node anchor) {
        previousStart = start;
        previousEnd = end;
        choosingEnd = endField;
        displayedMonth = YearMonth.from(endField && end != null ? end : start);
        construireCalendrier();
        if (popup.isShowing()) popup.hide();
        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        if (bounds != null) popup.show(this, bounds.getMinX(), bounds.getMaxY() + 6);
    }

    private void construireCalendrier() {
        calendar.getStyleClass().setAll("range-calendar-popup");
        calendar.setPadding(new Insets(14));
        calendar.setPrefWidth(326);
        calendar.getChildren().clear();
        dayButtons.clear();

        Button previous = new Button("‹");
        Button next = new Button("›");
        previous.getStyleClass().add("range-calendar-nav");
        next.getStyleClass().add("range-calendar-nav");
        previous.setOnAction(event -> { displayedMonth = displayedMonth.minusMonths(1); construireCalendrier(); });
        next.setOnAction(event -> { displayedMonth = displayedMonth.plusMonths(1); construireCalendrier(); });
        String monthName = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, LOCALE);
        monthName = monthName.substring(0, 1).toUpperCase(LOCALE) + monthName.substring(1);
        Label month = new Label(monthName);
        month.getStyleClass().add("range-calendar-month");
        Label year = new Label(Integer.toString(displayedMonth.getYear()));
        year.getStyleClass().add("range-calendar-year");
        HBox title = new HBox(5, previous, month, year, next);
        title.setAlignment(Pos.CENTER);
        title.getStyleClass().add("range-calendar-header");
        HBox.setHgrow(month, Priority.ALWAYS);
        calendar.getChildren().add(title);

        GridPane grid = new GridPane();
        grid.getStyleClass().add("range-calendar-grid");
        grid.setHgap(2); grid.setVgap(3);
        for (int col = 0; col < 7; col++) {
            DayOfWeek day = DayOfWeek.of(col + 1);
            Label weekday = new Label(day.getDisplayName(TextStyle.SHORT, LOCALE).replace(".", ""));
            weekday.getStyleClass().add("range-calendar-weekday");
            weekday.setMaxWidth(Double.MAX_VALUE); weekday.setAlignment(Pos.CENTER);
            grid.add(weekday, col, 0);
            GridPane.setHgrow(weekday, Priority.ALWAYS);
        }

        LocalDate first = displayedMonth.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1;
        LocalDate gridStart = first.minusDays(offset);
        LocalDate activeEnd = end != null ? end : previewEnd;
        for (int index = 0; index < 42; index++) {
            LocalDate date = gridStart.plusDays(index);
            Button day = new Button(Integer.toString(date.getDayOfMonth()));
            day.setUserData(date);
            day.getStyleClass().add("range-calendar-day");
            if (!YearMonth.from(date).equals(displayedMonth)) day.getStyleClass().add("outside-month");
            if (date.equals(LocalDate.now())) day.getStyleClass().add("today");
            if (start != null && activeEnd != null && !date.isBefore(start) && !date.isAfter(activeEnd))
                day.getStyleClass().add("in-range");
            if (date.equals(start) || date.equals(activeEnd)) day.getStyleClass().add("range-edge");
            day.setMaxWidth(Double.MAX_VALUE); day.setPrefHeight(37);
            day.setOnMouseEntered(event -> {
                if (choosingEnd && start != null && end == null) {
                    previewEnd = date;
                    actualiserApercu();
                }
            });
            day.setOnAction(event -> choisir(date));
            dayButtons.add(day);
            grid.add(day, index % 7, index / 7 + 1);
            GridPane.setHgrow(day, Priority.ALWAYS);
        }
        calendar.getChildren().add(grid);
        Label hint = new Label(choosingEnd ? "Choisis la date de fin" : "Choisis la date de début");
        hint.getStyleClass().add("range-calendar-hint");
        calendar.getChildren().add(hint);
    }

    private void choisir(LocalDate date) {
        if (!choosingEnd || start == null) {
            start = date;
            end = null;
            previewEnd = null;
            choosingEnd = true;
            displayedMonth = YearMonth.from(date);
            actualiserValeurs();
            construireCalendrier();
            return;
        }
        if (date.isBefore(start)) {
            end = start;
            start = date;
        } else end = date;
        previewEnd = null;
        popup.hide();
        actualiserValeurs();
        onChange.accept(new Period(start, end));
    }

    private void actualiserApercu() {
        LocalDate activeEnd = previewEnd;
        for (Button button : dayButtons) {
            LocalDate date = (LocalDate) button.getUserData();
            button.getStyleClass().removeAll("in-range", "range-edge");
            if (activeEnd != null && !date.isBefore(start) && !date.isAfter(activeEnd))
                button.getStyleClass().add("in-range");
            if (date.equals(start) || date.equals(activeEnd)) button.getStyleClass().add("range-edge");
        }
    }

    private void actualiserValeurs() {
        startValue.setText(start == null ? "Sélectionner" : DATE.format(start));
        endValue.setText(end == null ? "Sélectionner" : DATE.format(end));
    }
}
