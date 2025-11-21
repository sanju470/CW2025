package com.comp2042;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // ============================================================
            // ABSOLUTE RESOURCE PATHS (your exact given folder)
            // ============================================================

            String basePath = "C:/Users/sanjivan/Desktop/sanju/uni/game/CW2025/CW2025-master/target/CW2025/src/main/resources/";

            File fxmlFile = new File(basePath + "gameLayout.fxml");
            File cssFile  = new File(basePath + "window_style.css");

            if (!fxmlFile.exists()) {
                throw new RuntimeException("ERROR: gameLayout.fxml not found at: " + fxmlFile.getAbsolutePath());
            }
            if (!cssFile.exists()) {
                throw new RuntimeException("ERROR: window_style.css not found at: " + cssFile.getAbsolutePath());
            }

            // Convert to URL
            URL fxmlUrl = fxmlFile.toURI().toURL();
            URL cssUrl = cssFile.toURI().toURL();

            // ============================================================
            // Load FXML
            // ============================================================
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            GuiController guiController = loader.getController();

            // ============================================================
            // Create Scene
            // ============================================================
            Scene scene = new Scene(root);

            // ============================================================
            // Attach CSS through absolute URL
            // ============================================================
            scene.getStylesheets().add(cssUrl.toExternalForm());

            // ============================================================
            // Setup Stage
            // ============================================================
            primaryStage.setTitle("TetrisJFX");
            primaryStage.setResizable(false);
            primaryStage.setScene(scene);
            primaryStage.show();

            // ============================================================
            // Hook game controller
            // ============================================================
            new GameController(guiController);

        } catch (Exception e) {
            System.err.println("\n❌ Failed to launch TetrisJFX!");
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
