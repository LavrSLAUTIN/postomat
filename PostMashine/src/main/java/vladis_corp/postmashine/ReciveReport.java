package vladis_corp.postmashine;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class ReciveReport {

    private static final String LOG_URL =
            "https://curly-space-xylophone-q7q7w47j75wjhx66j-8000.app.github.dev/logs";

    private static final DateTimeFormatter OUTPUT_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Словарь кодов событий из эмулятора постамата
    private static final Map<String, String> EVENT_DESCRIPTIONS = Map.ofEntries(
            Map.entry("CODE_ACCEPTED", "Постамат принял код выдачи."),
            Map.entry("CODE_REJECTED", "Постамат отклонил код выдачи."),
            Map.entry("PICKUP_CANCELLED", "Клиент отменил выдачу до отправки команды открытия."),
            Map.entry("OPEN_COMMAND_SENT", "Постамат отправил команду открыть ячейку."),
            Map.entry("OPEN_COMMAND_FAILED", "Постамат не смог отправить команду открытия."),
            Map.entry("DOOR_OPEN_CONFIRMED", "Датчик подтвердил открытие дверцы."),
            Map.entry("DOOR_OPEN_FAILED", "Постамат зафиксировал, что после команды дверца осталась закрытой."),
            Map.entry("OPEN_CONFIRMATION_TIMEOUT", "Время ожидания истекало. Подтверждение открытия не пришло, положение дверцы неизвестно."),
            Map.entry("PARCEL_REMOVED", "Датчик зафиксировал извлечение посылки."),
            Map.entry("DOOR_LEFT_OPEN", "Дверца оставалась открытой дольше допустимого времени. Позже в той же попытке может появиться запись о закрытии."),
            Map.entry("DOOR_CLOSED_CONFIRMED", "Датчик подтвердил закрытие дверцы.")
    );

    private final HttpClient httpClient;

    public ReciveReport() {
        this.httpClient = HttpClient.newHttpClient();
    }

    /**
     * Загружает весь лог в переменную и формирует отчёт по заказу (и опционально по времени).
     *
     * @param orderNumber номер заказа (если пустой — вернёт пустую строку)
     * @param filterFrom  момент времени "от" (если null — берутся все записи заказа)
     */
    public String fetchReport(String orderNumber, LocalDateTime filterFrom) throws Exception {
        String cleanOrder = orderNumber == null ? "" : orderNumber.trim();
        if (cleanOrder.isEmpty()) {
            return "";
        }

        String rawLog = fetchRawLog();
        if (rawLog == null || rawLog.isBlank()) {
            return "Логи пусты.";
        }

        StringBuilder report = new StringBuilder();
        int matchedCount = 0;

        for (String line : rawLog.split("\\R")) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) {
                continue;
            }

            // Формат: timestamp|orderId|cellId|eventCode
            String[] parts = trimmedLine.split("\\|", -1);
            if (parts.length < 4) {
                continue;
            }

            String timestampStr = parts[0].trim();
            String rowOrderId = parts[1].trim();
            String cellId = parts[2].trim();
            String eventCode = parts[3].trim();

            if (!matchesOrder(rowOrderId, cleanOrder)) {
                continue;
            }

            LocalDateTime eventTime = LocalDateTime.parse(timestampStr);
            if (filterFrom != null && eventTime.isBefore(filterFrom)) {
                continue;
            }

            String description = EVENT_DESCRIPTIONS.getOrDefault(
                    eventCode,
                    "Неизвестный код события: " + eventCode
            );

            matchedCount++;
            report.append("• ")
                    .append(eventTime.format(OUTPUT_TIME_FORMAT))
                    .append(" | Заказ: ").append(rowOrderId)
                    .append(" | Ячейка: ").append(cellId)
                    .append("\n  ").append(description)
                    .append(" (").append(eventCode).append(")\n\n");
        }

        if (matchedCount == 0) {
            return "По заказу " + cleanOrder + " подходящих записей не найдено.";
        }

        return report.toString().trim();
    }

    public String fetchAllReports() throws Exception {
        String rawLog = fetchRawLog();
        if (rawLog == null || rawLog.isBlank()) {
            return "Логи пусты.";
        }

        StringBuilder report = new StringBuilder();
        for (String line : rawLog.split("\\R")) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) {
                continue;
            }

            String[] parts = trimmedLine.split("\\|", -1);
            if (parts.length < 4) {
                report.append(trimmedLine).append("\n\n");
                continue;
            }

            String timestampStr = parts[0].trim();
            String rowOrderId = parts[1].trim();
            String cellId = parts[2].trim();
            String eventCode = parts[3].trim();

            String formattedTime = timestampStr;
            try {
                formattedTime = LocalDateTime.parse(timestampStr).format(OUTPUT_TIME_FORMAT);
            } catch (Exception ignored) {
            }

            String description = EVENT_DESCRIPTIONS.getOrDefault(
                    eventCode,
                    "Неизвестный код события: " + eventCode
            );

            report.append("• ")
                    .append(formattedTime)
                    .append(" | Заказ: ").append(rowOrderId)
                    .append(" | Ячейка: ").append(cellId)
                    .append("\n  ").append(description)
                    .append(" (").append(eventCode).append(")\n\n");
        }

        return report.toString().trim();
    }

    private String fetchRawLog() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(LOG_URL))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

    private boolean matchesOrder(String rowOrderId, String targetOrder) {
        if (rowOrderId.equalsIgnoreCase(targetOrder)) {
            return true;
        }
        return rowOrderId.length() > 1 && rowOrderId.substring(1).equalsIgnoreCase(targetOrder);
    }
}
