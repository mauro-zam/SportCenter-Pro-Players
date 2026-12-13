package cl.sportcenter.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Launcher extends Application {

    @Override
    public void start(Stage stage) {
        Label titulo = new Label("SportCenter Pro Players");
        Scene escena = new Scene(new StackPane(titulo), 900, 600);

        stage.setTitle("SportCenter Pro Players");
        stage.setScene(escena);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}