module org.inisigni.client {
    requires javafx.controls;
    requires javafx.fxml;


    opens org.inisigni.client to javafx.fxml;
    exports org.inisigni.client;
}