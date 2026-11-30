module vladis_corp.postmashine {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.net.http;


    opens vladis_corp.postmashine to javafx.fxml;
    exports vladis_corp.postmashine;
}