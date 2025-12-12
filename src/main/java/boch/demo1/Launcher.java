package boch.demo1;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Launcher extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Загружаем из той же папки (без слэша в начале)
        Parent root = FXMLLoader.load(getClass().getResource("MainView.fxml"));

        primaryStage.setTitle("Учёт личных трат");
        primaryStage.setScene(new Scene(root, 700, 550));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}