package com.comp2042;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;

/**
 * Main entry point for the TetrisJFX game application.
 *
 * <p>This class extends {@link Application} and serves as the JavaFX application
 * launcher. It initializes the game's graphical user interface by loading FXML
 * resources and CSS styling from absolute file paths, then sets up the
 * {@link GameController} and {@link GuiController} to manage game logic and
 * visual presentation.</p>
 *
 * <p><strong>Application Structure:</strong></p>
 * <ul>
 *   <li>Loads FXML layout from: {@code C:/Users/sanjivan/Desktop/sanju/uni/game/CW2025/CW2025-master/target/CW2025/src/main/resources/gameLayout.fxml}</li>
 *   <li>Loads CSS styling from: {@code C:/Users/sanjivan/Desktop/sanju/uni/game/CW2025/CW2025-master/target/CW2025/src/main/resources/window_style.css}</li>
 *   <li>Creates primary stage with title "TetrisJFX"</li>
 *   <li>Initializes controller communication between GUI and game logic</li>
 * </ul>
 *
 * <p><strong>Resource Loading Strategy:</strong> Uses absolute file paths to
 * ensure reliable resource location during development. This approach bypasses
 * classpath issues but requires the files to exist at the specified locations.</p>
 *
 * <p><strong>Error Handling:</strong> The application performs existence checks
 * on required resource files before attempting to load them, throwing descriptive
 * runtime exceptions with absolute paths if files are missing.</p>
 *
 * <p><strong>Note:</strong> The absolute path structure is specific to the
 * development environment. For deployment, consider switching to classpath-relative
 * loading using {@link Class#getResource(String)}.</p>
 *
 * @see Application
 * @see GameController
 * @see GuiController
 * @version 1.0
 * @since 2024
 */
public class Main extends Application {

    /**
     * The main entry point for the JavaFX application.
     *
     * <p>This method is called after the JavaFX runtime has been initialized.
     * It performs the following setup sequence:</p>
     *
     * <ol>
     *   <li><strong>Resource Verification:</strong> Checks existence of required
     *       FXML and CSS files at absolute paths</li>
     *   <li><strong>FXML Loading:</strong> Loads the GUI layout from gameLayout.fxml
     *       using {@link FXMLLoader}</li>
     *   <li><strong>Controller Initialization:</strong> Retrieves the
     *       {@link GuiController} instance from the FXML loader</li>
     *   <li><strong>Scene Creation:</strong> Creates a new {@link Scene} with
     *       the loaded FXML content</li>
     *   <li><strong>CSS Application:</strong> Attaches window_style.css to the scene</li>
     *   <li><strong>Stage Configuration:</strong> Sets up the primary window with
     *       title, size, and display properties</li>
     *   <li><strong>Game Controller Setup:</strong> Instantiates {@link GameController}
     *       with the GUI controller for bidirectional communication</li>
     * </ol>
     *
     * <p><strong>Exception Handling:</strong> Catches and logs any exceptions
     * during the startup process with detailed stack traces for debugging.</p>
     *
     * @param primaryStage The primary stage (window) for this application,
     *                     onto which the application scene can be set.
     *                     Provided by the JavaFX runtime.
     *
     * @throws RuntimeException if required resource files (gameLayout.fxml or
     *                          window_style.css) are not found at the expected
     *                          absolute paths
     *
     * @see #main(String[]) For command-line application launch
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            // ============================================================
            // ABSOLUTE RESOURCE PATHS (your exact given folder)
            // ============================================================

            // Base path for resource files - specific to development environment
            String basePath = "C:/Users/sanjivan/Desktop/sanju/uni/game/CW2025/CW2025-master/target/CW2025/src/main/resources/";

            // Create File objects for resource verification
            File fxmlFile = new File(basePath + "gameLayout.fxml");
            File cssFile  = new File(basePath + "window_style.css");

            // Validate that required files exist before attempting to load
            if (!fxmlFile.exists()) {
                throw new RuntimeException("ERROR: gameLayout.fxml not found at: " + fxmlFile.getAbsolutePath());
            }
            if (!cssFile.exists()) {
                throw new RuntimeException("ERROR: window_style.css not found at: " + cssFile.getAbsolutePath());
            }

            // Convert File objects to URL for FXMLLoader and Scene stylesheets
            URL fxmlUrl = fxmlFile.toURI().toURL();
            URL cssUrl = cssFile.toURI().toURL();

            // ============================================================
            // Load FXML
            // ============================================================

            // Create FXMLLoader with absolute URL to FXML file
            FXMLLoader loader = new FXMLLoader(fxmlUrl);

            // Load the FXML file and create the scene graph
            Parent root = loader.load();

            // Retrieve the controller instance created by FXMLLoader
            GuiController guiController = loader.getController();

            // ============================================================
            // Create Scene
            // ============================================================

            // Create a Scene containing the loaded FXML content
            Scene scene = new Scene(root);

            // ============================================================
            // Attach CSS through absolute URL
            // ============================================================

            // Apply CSS styling to the scene
            scene.getStylesheets().add(cssUrl.toExternalForm());

            // ============================================================
            // Setup Stage
            // ============================================================

            // Configure the primary application window
            primaryStage.setTitle("TetrisJFX");
            primaryStage.setResizable(false);  // Fixed window size for game
            primaryStage.setScene(scene);      // Set the scene on the stage

            // Display the window
            primaryStage.show();

            // ============================================================
            // Hook game controller
            // ============================================================

            // Create GameController which will establish bidirectional
            // communication with the GUI controller
            new GameController(guiController);

        } catch (Exception e) {
            // Comprehensive error handling for startup failures
            System.err.println("\n Failed to launch TetrisJFX!");
            e.printStackTrace();
        }
    }

    /**
     * The main entry point for the Java application.
     *
     * <p>This method serves as the conventional Java entry point and delegates
     * to the JavaFX application lifecycle by calling {@link Application#launch(String...)}.
     * It's responsible for:</p>
     *
     * <ul>
     *   <li>Initializing the JavaFX runtime</li>
     *   <li>Creating the primary stage</li>
     *   <li>Invoking the {@link #start(Stage)} method</li>
     *   <li>Managing the application lifecycle</li>
     * </ul>
     *
     * <p><strong>Command Line Arguments:</strong> Any command line arguments
     * passed to the application are forwarded to the JavaFX launch method,
     * though this application doesn't currently use them.</p>
     *
     * <p><strong>Note:</strong> In JavaFX applications, the {@code main} method
     * is typically minimal as most setup occurs in the {@code start} method.</p>
     *
     * @param args Command line arguments passed to the application.
     *             Currently unused but preserved for future extensions.
     *
     * @see Application#launch(String...)
     * @see #start(Stage)
     */
    public static void main(String[] args) {
        // Launch the JavaFX application
        launch(args);
    }
}