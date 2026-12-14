package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;


public class Main extends Application {

    private static final Logger log = LogManager.getLogger(Main.class);

    @Override
    public void start(Stage stage) throws IOException {
        // Перехватчик ошибок на всякий случай
        Thread.currentThread().setUncaughtExceptionHandler((t, e) -> {
            log.error("Необработанное исключение", e);
            Platform.runLater(() -> {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Критическая ошибка");
                alert.setHeaderText("Непредвиденная ошибка");
                alert.setContentText("Подробности в логе. Приложение будет закрыто.");
                alert.showAndWait();
                Platform.exit();
            });
        });

        //Создание окна
        FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("/org/example/main.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 650, 500);

        stage.setTitle("Календарь заметок");
        stage.setScene(scene);
        log.info("Приложение запущено");
        stage.show();
    }

    @Override
    public void stop() {
        log.info("Приложение завершает работу");
    }

    public static void main(String[] args) {
        launch();
    }
}