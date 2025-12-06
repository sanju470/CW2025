package com.comp2042;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main application class that launches the Tetris game.
 * Extends JavaFX Application to provide the entry point for the game.
 */
public class Main extends Application {

    /**
     * Constructs a new Main application instance.
     * This constructor is called by the JavaFX framework during application launch.
     */
    public Main() {
        // Default constructor
    }

    /**
     * JavaFX application start method - initializes the game window and UI.
     *
     * @param primaryStage The primary stage (window) for the application
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            // Load FXML from classpath resources
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/gameLayout.fxml"));

            // Validate that the resource exists
            if (loader.getLocation() == null) {
                throw new RuntimeException("ERROR: gameLayout.fxml not found in resources folder");
            }

            // Load FXML layout and get the controller
            Parent root = loader.load();
            GuiController guiController = loader.getController();

            // Create scene and apply CSS styling from classpath
            Scene scene = new Scene(root);
            String css = getClass().getResource("/window_style.css").toExternalForm();
            scene.getStylesheets().add(css);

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