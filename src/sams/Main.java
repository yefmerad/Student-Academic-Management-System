package sams;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import sams.ui.LoginView;
import sams.ui.ThemeManager;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        LoginView loginView = new LoginView();

        Scene scene = new Scene(loginView, 1120, 720);

        ThemeManager.apply(scene);

        stage.setTitle("SAMS - Student Academic Management System");
        stage.setMinWidth(920);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
