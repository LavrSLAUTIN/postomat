package vladis_corp.postmashine;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class MainController {

    @FXML
    private TextField NomberField;

    @FXML
    private DatePicker DatePicker;

    @FXML
    private Spinner<Integer> Hours;

    @FXML
    private Spinner<Integer> Mins;

    @FXML
    private TextArea ReportArea;

    private final ReciveReport reciveReport = new ReciveReport();

    @FXML
    public void initialize() {
        Hours.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 23, 0));
        Mins.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
    }

    @FXML
    private void onButtonClick() {
        String orderNumber = NomberField.getText();
        if (orderNumber == null || orderNumber.trim().isEmpty()) {
            // По условию: если поле номера заказа пустое — ничего не происходит
            return;
        }

        LocalDateTime filterFrom = buildFilterDateTime();

        new Thread(() -> {
            try {
                String report = reciveReport.fetchReport(orderNumber, filterFrom);
                Platform.runLater(() -> ReportArea.setText(report));
            } catch (Exception e) {
                Platform.runLater(() -> ReportArea.setText("Ошибка: " + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void onButtonAllClick() {
        new Thread(() -> {
            try {
                String report = reciveReport.fetchAllReports();
                Platform.runLater(() -> ReportArea.setText(report));
            } catch (Exception e) {
                Platform.runLater(() -> ReportArea.setText("Ошибка: " + e.getMessage()));
            }
        }).start();
    }

    private LocalDateTime buildFilterDateTime() {
        LocalDate selectedDate = (DatePicker != null) ? DatePicker.getValue() : null;
        if (selectedDate == null) {
            // Дата не выбрана — берём все записи по заказу
            return null;
        }

        int hour = (Hours != null && Hours.getValue() != null) ? Hours.getValue() : 0;
        int minute = (Mins != null && Mins.getValue() != null) ? Mins.getValue() : 0;

        return LocalDateTime.of(selectedDate, LocalTime.of(hour, minute, 0));
    }
}
