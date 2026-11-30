package vladis_corp.postmashine;

import javafx.fxml.FXML;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import javafx.application.Platform;
import javafx.scene.control.TextArea;

public class HelloController {
    private static final String LOG_URL = "https://curly-space-xylophone-q7q7w47j75wjhx66j-8000.app.github.dev/logs";

    @FXML
    private TextArea ReportArea;

    @FXML
    private void onButtonClick(){
        LoadLogs(ReportArea);
    }

    private void LoadLogs(TextArea area) {
        new Thread(() -> {
            try {
                String text = HttpClient.newHttpClient()
                        .send(HttpRequest.newBuilder(URI.create(LOG_URL)).GET().build(),
                                HttpResponse.BodyHandlers.ofString())
                        .body();
                Platform.runLater(() -> area.setText(text));
            } catch (Exception e) {
                Platform.runLater(() -> area.setText("Ошибка: " + e.getMessage()));
            }
        }).start();
    }

}
