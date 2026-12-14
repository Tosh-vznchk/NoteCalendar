module org.example.notecalendar {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.apache.logging.log4j;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;

    requires java.net.http;

    exports org.example;


    opens org.example to com.fasterxml.jackson.databind, javafx.fxml;

}