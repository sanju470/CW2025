package com.comp2042;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.File;
import java.net.URL;

/**
 * Main application class for Tetris game.
 * JavaFX Application entry point that sets up the primary stage and scene.
 * Loads the main FXML layout and initializes the game interface.
 *
 * @author Sanjivan
 * @version 1.0
 */
public class Main extends Application {

    /**
     * JavaFX application start method - initializes the game window and UI.
     *
     * @param primaryStage The primary stage (window) for the application
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            // Define the base path for resource files
            String basePath = "C:/Users/sanjivan/Desktop/sanju/uni/game/CW2025/CW2025-master/target/CW2025/src/main/resources/";

            // Create File objects for the FXML layout and CSS stylesheet
            File fxmlFile = new File(basePath + "gameLayout.fxml");
            File cssFile  = new File(basePath + "window_style.css");

            // Validate that required files exist before attempting to load
            if (!fxmlFile.exists()) {
                throw new RuntimeException("ERROR: gameLayout.fxml not found at: " + fxmlFile.getAbsolutePath());
            }
            if (!cssFile.exists()) {
                throw new RuntimeException("ERROR: window_style.css not found at: " + cssFile.getAbsolutePath());
            }

            // Convert File paths to URLs for JavaFX loading
            URL fxmlUrl = fxmlFile.toURI().toURL();
            URL cssUrl = cssFile.toURI().toURL();

            // Load FXML layout and get the controller
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();
            GuiController guiController = loader.getController();

            // Create scene and apply CSS styling
            Scene scene = new Scene(root);
            scene.getStylesheets().add(cssUrl.toExternalForm());

            // Configure primary stage (window) properties
            primaryStage.setTitle("TetrisJFX");
            primaryStage.setResizable(false); // Fixed window size for consistent gameplay
            primaryStage.setScene(scene);
            primaryStage.show();

            // Initialize game controller with the GUI controller
            // This links game logic with user interface
            new GameController(guiController);

        } catch (Exception e) {
            // Handle initialization errors with informative messages
            System.err.println("\n Failed to launch TetrisJFX!");
            e.printStackTrace();
        }
    }

    /**
     * Main method - launches the JavaFX application.
     *
     * @param args Command line arguments (not used)
     */
    public static void main(String[] args) {
        // Launch the JavaFX application
        launch(args);
    }
}