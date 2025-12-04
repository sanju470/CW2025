package com.comp2042;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;

/**
 * The main GUI controller for a Tetris-like game application.
 *
 * <p>This class manages the game's visual interface, handling rendering, animations,
 * user input, sound effects, and visual effects including particle systems and boss level effects.
 * It implements the JavaFX Initializable interface for FXML-based UI initialization.</p>
 *
 * <p><strong>Core Responsibilities:</strong></p>
 * <ul>
 *   <li>Visual rendering of game board, bricks, and UI elements</li>
 *   <li>Animation management for line clears, level transitions, and effects</li>
 *   <li>User input handling and keyboard shortcut processing</li>
 *   <li>Sound effect and music coordination via SoundManager</li>
 *   <li>Particle system management for visual effects</li>
 *   <li>Boss level visual effects and transitions</li>
 *   <li>Game state synchronization with GameController</li>
 *   <li>Menu and overlay management</li>
 * </ul>
 *
 * <p><strong>Enhanced Features:</strong></p>
 * <ul>
 *   <li>Particle system for visual effects (explosions, trails, celebrations)</li>
 *   <li>Boss level effects for level 3 (red flashing, special styling)</li>
 *   <li>Victory condition handling with celebration sequences</li>
 *   <li>Keyboard shortcuts (N/n for New Game, P/p for Pause/Resume)</li>
 *   <li>Fade transition for Level 2 progression</li>
 *   <li>Improved ghost piece rendering with transparency</li>
 *   <li>Sound and music management integration</li>
 * </ul>
 *
 * <p><strong>Keyboard Controls:</strong></p>
 * <ul>
 *   <li><strong>Arrow Keys:</strong> Move brick left/right/down</li>
 *   <li><strong>Z/X/UP:</strong> Rotate brick</li>
 *   <li><strong>SPACE:</strong> Hard drop</li>
 *   <li><strong>P:</strong> Pause/Resume game</li>
 *   <li><strong>N:</strong> Start new game</li>
 * </ul>
 *
 * <p><strong>Architecture Notes:</strong></p>
 * <ul>
 *   <li>Uses a layered approach: background grid, ghost piece, foreground brick</li>
 *   <li>Coordinates with GameController for game logic synchronization</li>
 *   <li>All visual updates must be performed on JavaFX Application Thread</li>
 *   <li>Uses CSS styling classes for boss level effects</li>
 *   <li>Implements property binding for real-time UI updates</li>
 * </ul>
 *
 * <p><strong>Thread Safety:</strong> This class must be accessed only from the
 * JavaFX Application Thread. All methods that update the UI use
 * {@link Platform#runLater(Runnable)} when called from other threads.</p>
 *
 * @see GameController
 * @see SoundManager
 * @see ParticleSystem
 * @see InputEventListener
 * @version 1.0
 * @since 2024
 */
public class GuiController implements Initializable {

    // ==================== FXML INJECTIONS ====================

    /** Main game panel containing the grid background */
    @FXML private Pane gamePanel;

    /** Panel for rendering the current falling brick */
    @FXML private Pane brickPanel;

    /** Panel for rendering the ghost piece (showing landing position) */
    @FXML private Pane ghostPanel;

    /** Panel for previewing the next brick */
    @FXML private Pane nextPiecePanel;

    /** Group for displaying notifications and effects */
    @FXML private Group groupNotification;

    /** Panel for displaying game over/victory messages */
    @FXML private GameOverPanel gameOverPanel;

    /** Root group containing all game board elements */
    @FXML private Group gameBoard;

    /** Container for game panels and overlays */
    @FXML private Pane gameContainer;

    /** Group containing menu elements (start, resume, quit buttons) */
    @FXML private Group menuGroup;

    /** Button to start a new game */
    @FXML private Button startButton;

    /** Button to resume a paused game */
    @FXML private Button resumeButton;

    /** Button to quit the game */
    @FXML private Button quitButton;

    /** Label displaying the current level */
    @FXML private Label levelLabelInternal;

    /** Label displaying the current score */
    @FXML private Label scoreLabelInternal;

    /** Label displaying the number of cleared lines */
    @FXML private Label linesLabel;

    /** VBox containing sound control toggle buttons */
    @FXML private VBox soundPanel;

    /** Toggle button for global sound on/off */
    @FXML private ToggleButton soundToggleButton;

    /** Toggle button for background music on/off */
    @FXML private ToggleButton musicToggleButton;

    /** Toggle button for sound effects on/off */
    @FXML private ToggleButton soundsToggleButton;

    /** Container for particle system visual effects */
    @FXML private Pane particleContainer;

    // ==================== RENDERING COMPONENTS ====================

    /** Matrix of Rectangle objects representing the background grid cells */
    private Rectangle[][] backgroundMatrix;

    /** Matrix of Rectangle objects representing the current brick cells */
    private Rectangle[][] foregroundMatrix;

    /** Matrix of Rectangle objects representing the ghost piece cells */
    private Rectangle[][] ghostMatrix;

    /** Matrix of Rectangle objects representing the next brick preview */
    private Rectangle[][] previewMatrix;

    // ==================== GAME STATE ====================

    /** Event listener for processing game input and logic events */
    private InputEventListener eventListener;

    /** Property tracking whether the game is paused */
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);

    /** Property tracking whether the game is over (defeat) */
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    /** Property tracking whether the game is in victory state */
    private final BooleanProperty isVictory = new SimpleBooleanProperty(false);

    // ==================== GRID DIMENSIONS ====================

    /** Fixed width of the game grid in pixels */
    private static final double GRID_WIDTH = 300.0;

    /** Fixed height of the game grid in pixels */
    private static final double GRID_HEIGHT = 600.0;

    /** Number of visible rows in the game grid */
    private static final int GRID_ROWS = 20;

    /** Number of columns in the game grid */
    private static final int GRID_COLS = 10;

    /** Calculated width of a single grid cell */
    private double cellWidth;

    /** Calculated height of a single grid cell */
    private double cellHeight;

    // ==================== UI COMPONENTS ====================

    /** Overlay group displayed when the game is paused */
    private Group pauseOverlay;

    /** State tracking for sliding movement (holding arrow keys) */
    private InputEventListener.SlidingState slidingState;

    /** Timeline for handling continuous sliding movement */
    private Timeline slideTimeline;

    // ==================== GAME DATA ====================

    /** Internal representation of the game board state (0 = empty, >0 = brick type) */
    private int[][] gameStateMatrix;

    /** Panel for displaying notifications and effects */
    private NotificationPanel effectsPanel;

    /** View data for the currently falling brick */
    private ViewData currentBrick;

    /** View data for the next brick to appear */
    private ViewData nextBrick;

    // ==================== ANIMATION STATE ====================

    /** Flag indicating if line clear animation is currently playing */
    private boolean isAnimatingLineClear = false;

    /** List of row indices pending animation after line clears */
    private List<Integer> pendingClearedRows = new ArrayList<>();

    // ==================== GAME PROGRESSION ====================

    /** Particle system for visual effects (explosions, trails, celebrations) */
    private ParticleSystem particleSystem;

    /** Flag indicating if boss level (level 3) is currently active */
    private boolean isBossLevel = false;

    /** Reference to the main game controller for logic coordination */
    private GameController gameController;

    // ==================== INITIALIZATION METHODS ====================

    /**
     * Initializes the controller after its root element has been completely processed.
     *
     * <p>This method sets up all visual components, input handlers, sound systems,
     * particle systems, and event listeners required for the game to function.
     * Called automatically by JavaFX when the FXML is loaded.</p>
     *
     * <p><strong>Initialization Sequence:</strong></p>
     * <ol>
     *   <li>Loads custom fonts for the UI</li>
     *   <li>Validates FXML element injections</li>
     *   <li>Sets up keyboard input handling</li>
     *   <li>Creates pause overlay</li>
     *   <li>Initializes slide timeline for continuous movement</li>
     *   <li>Configures menu button actions</li>
     *   <li>Sets up sound toggle buttons</li>
     *   <li>Initializes sound system via SoundManager</li>
     *   <li>Starts particle system</li>
     *   <li>Sets up level change listener for visual effects</li>
     * </ol>
     *
     * @param location The location used to resolve relative paths for the root object,
     *                 or null if not known
     * @param resources The resources used to localize the root object,
     *                  or null if not localized
     *
     * @throws NullPointerException if required FXML elements are not properly injected
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadCustomFonts();
        validateFxmlElements();
        effectsPanel = new NotificationPanel("");
        slidingState = InputEventListener.createDefaultSlidingState();
        setupInputHandling();
        pauseOverlay = createPauseOverlay();
        initializeSlideTimeline();
        setupMenuButtons();
        setupSoundToggleButtons();
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);

        // Hide game over panel on initialization
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        // Initialize sound system through SoundManager
        SoundManager.initializeSoundSystem();
        updateSoundDisplay();

        // Initialize particle system
        initParticleSystem();

        // Setup level change listener
        setupLevelChangeListener();

        System.out.println("=== GUI CONTROLLER INITIALIZED ===");
        System.out.println("Keyboard shortcuts added:");
        System.out.println("  - P/p: Pause/Resume game");
        System.out.println("  - N/n: Start new game");
        System.out.println("  - SPACE: Hard drop");
        System.out.println("  - Arrow keys: Movement");
        System.out.println("  - Z/X/UP: Rotation");
    }

    /**
     * Sets the game controller for this GUI controller.
     *
     * <p>Establishes bidirectional binding between GUI state properties and game controller
     * properties to maintain synchronization between visual state and game logic state.
     * This connection enables:</p>
     * <ul>
     *   <li>Automatic pause state synchronization</li>
     *   <li>Game over state coordination</li>
     *   <li>Victory state synchronization</li>
     *   <li>Access to game controller methods from GUI</li>
     * </ul>
     *
     * @param gameController The game controller instance to associate with this GUI.
     *                       Must not be null for proper game functionality.
     *
     * @see GameController#isPauseProperty()
     * @see GameController#isGameOverProperty()
     * @see GameController#isGameWonProperty()
     */
    public void setGameController(GameController gameController) {
        this.gameController = gameController;
        if (gameController != null) {
            // Bind game state properties
            isPause.bindBidirectional(gameController.isPauseProperty());
            isGameOver.bindBidirectional(gameController.isGameOverProperty());
            isVictory.bindBidirectional(gameController.isGameWonProperty());
        }
    }

    /**
     * Loads custom fonts for the game interface.
     *
     * <p>Attempts to load both the digital.ttf font for scores and Orbitron-Bold.ttf
     * for UI elements. Fonts are loaded from the classpath resources. If font loading
     * fails, the game will use system default fonts as fallback.</p>
     *
     * <p><strong>Font Resources:</strong></p>
     * <ul>
     *   <li>digital.ttf: Used for score and level displays (retro digital style)</li>
     *   <li>Orbitron-Bold.ttf: Used for UI buttons and labels (modern digital style)</li>
     * </ul>
     */
    private void loadCustomFonts() {
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
            URL orbitronUrl = getClass().getResource("/fonts/Orbitron-Bold.ttf");
            if (orbitronUrl != null) Font.loadFont(orbitronUrl.toExternalForm(), 26);
        } catch (Exception ignored) {}
    }

    /**
     * Validates that all required FXML elements were properly injected.
     *
     * <p>Throws NullPointerException if any required UI components are missing,
     * preventing runtime errors due to improper FXML configuration.</p>
     *
     * <p><strong>Required Elements:</strong></p>
     * <ul>
     *   <li>gamePanel: Main game grid container</li>
     *   <li>brickPanel: Current brick rendering panel</li>
     *   <li>ghostPanel: Ghost piece rendering panel</li>
     *   <li>nextPiecePanel: Next brick preview panel</li>
     *   <li>groupNotification: Effects and notifications container</li>
     *   <li>menuGroup: Main menu container</li>
     *   <li>gameContainer: Root game container</li>
     * </ul>
     *
     * @throws NullPointerException if any required FXML element is null
     */
    private void validateFxmlElements() {
        Objects.requireNonNull(gamePanel, "gamePanel not injected");
        Objects.requireNonNull(brickPanel, "brickPanel not injected");
        Objects.requireNonNull(ghostPanel, "ghostPanel not injected");
        Objects.requireNonNull(nextPiecePanel, "nextPiecePanel not injected");
        Objects.requireNonNull(groupNotification, "groupNotification not injected");
        Objects.requireNonNull(menuGroup, "menuGroup not injected");
        Objects.requireNonNull(gameContainer, "gameContainer not injected");

        if (gameOverPanel == null) {
            System.out.println("⚠ GameOverPanel not injected - game over/victory messages may not show");
        }
    }

    /**
     * Sets up keyboard input handling for the game panel.
     *
     * <p>Configures focus management and key event listeners to ensure proper
     * keyboard input processing during gameplay. The game panel is made focusable
     * and will automatically regain focus when appropriate conditions are met.</p>
     *
     * <p><strong>Key Event Handling:</strong></p>
     * <ul>
     *   <li>Key press events are routed to {@link #handleKeyPressed(KeyEvent)}</li>
     *   <li>Key release events are routed to {@link #handleKeyReleased(KeyEvent)}</li>
     *   <li>Focus listener ensures game panel has focus during active gameplay</li>
     * </ul>
     */
    private void setupInputHandling() {
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);

        gamePanel.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && gameBoard.isVisible() && !isPause.get() && !isGameOver.get()
                    && !isVictory.get() && !isAnimatingLineClear) {
                Platform.runLater(() -> gamePanel.requestFocus());
            }
        });
        gamePanel.requestFocus();
    }

    /**
     * Initializes the slide timeline for automatic piece movement.
     *
     * <p>Creates an indefinite timeline that periodically triggers sliding movement
     * based on the current sliding state and game conditions. The timeline runs
     * at a fixed interval defined by {@link InputEventListener#SLIDE_TIMELINE_INTERVAL}
     * to provide smooth continuous movement when arrow keys are held down.</p>
     */
    private void initializeSlideTimeline() {
        slideTimeline = new Timeline(new KeyFrame(
                Duration.millis(InputEventListener.SLIDE_TIMELINE_INTERVAL),
                _unused -> handleSliding()
        ));
        slideTimeline.setCycleCount(Timeline.INDEFINITE);
        slideTimeline.play();
    }

    /**
     * Sets up action handlers for menu buttons.
     *
     * <p>Configures the Start, Resume, and Quit buttons with appropriate event handlers
     * and disables focus traversal for better keyboard navigation. Each button is
     * set to not participate in focus traversal to prevent the game panel from
     * losing focus during gameplay.</p>
     *
     * <p><strong>Button Actions:</strong></p>
     * <ul>
     *   <li>Start: Calls {@link #startGame()} to begin a new game</li>
     *   <li>Resume: Calls {@link #resumeGame()} to continue from pause</li>
     *   <li>Quit: Calls {@link #quitGame()} to exit the application</li>
     * </ul>
     */
    private void setupMenuButtons() {
        startButton.setOnAction(_e -> startGame());
        resumeButton.setOnAction(_e -> resumeGame());
        quitButton.setOnAction(_e -> quitGame());

        startButton.setFocusTraversable(false);
        resumeButton.setFocusTraversable(false);
        quitButton.setFocusTraversable(false);
    }

    /**
     * Sets up sound toggle buttons with proper event handlers and initial states.
     *
     * <p>Configures the sound, music, and sound effects toggle buttons to interact
     * with the SoundManager singleton, ensuring consistent sound state management.
     * Button states are initialized from SoundManager's current settings, and
     * button styles are updated to reflect their current state (ON/OFF).</p>
     *
     * <p><strong>Toggle Button States:</strong></p>
     * <ul>
     *   <li>ON: Green background with "ON" text</li>
     *   <li>OFF: Red background with "OFF" text</li>
     * </ul>
     *
     * @see SoundManager
     */
    private void setupSoundToggleButtons() {
        // Set initial button states from SoundManager
        soundToggleButton.setSelected(SoundManager.isSoundsEnabled());
        musicToggleButton.setSelected(SoundManager.isMusicEnabled());
        soundsToggleButton.setSelected(SoundManager.isSoundEffectsEnabled());

        soundToggleButton.setFocusTraversable(false);
        musicToggleButton.setFocusTraversable(false);
        soundsToggleButton.setFocusTraversable(false);

        soundToggleButton.setOnAction(_e -> {
            SoundManager.toggleMute();
            updateToggleButtonText(soundToggleButton);
            updateToggleButtonText(musicToggleButton);
            updateToggleButtonText(soundsToggleButton);
            refocusGamePanel();
        });
        musicToggleButton.setOnAction(_e -> {
            SoundManager.toggleMusic();
            updateToggleButtonText(musicToggleButton);
            refocusGamePanel();
        });
        soundsToggleButton.setOnAction(_e -> {
            SoundManager.toggleSoundEffects();
            updateToggleButtonText(soundsToggleButton);
            refocusGamePanel();
        });

        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    /**
     * Refocuses the game panel if appropriate conditions are met.
     *
     * <p>Ensures the game panel maintains focus when the game is active and not in
     * a paused, game over, or victory state. Called after UI interactions that
     * might steal focus (like button clicks).</p>
     */
    private void refocusGamePanel() {
        if (gameBoard.isVisible() && !isPause.get() && !isGameOver.get()
                && !isVictory.get() && !isAnimatingLineClear) {
            Platform.runLater(() -> gamePanel.requestFocus());
        }
    }

    /**
     * Creates a pause overlay that displays when the game is paused.
     *
     * <p>Generates a semi-transparent overlay with "PAUSED" text and a keyboard
     * shortcut hint for resuming the game. The overlay is added to the game
     * container but initially hidden, only appearing when the game is paused.</p>
     *
     * @return A Group containing the pause overlay elements (black background,
     *         "PAUSED" text, and "Press P to resume" hint)
     */
    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle(300, 600);
        bg.setFill(Color.rgb(0,0,0,0.5));
        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana", 48));
        pauseText.setX(60);
        pauseText.setY(300);

        // Add keyboard shortcut hint
        Text hintText = new Text("Press P to resume");
        hintText.setFill(Color.LIGHTGRAY);
        hintText.setFont(Font.font("Verdana", 14));
        hintText.setX(70);
        hintText.setY(350);

        overlay.getChildren().addAll(bg, pauseText, hintText);
        overlay.setVisible(false);
        overlay.setMouseTransparent(true);
        gameContainer.getChildren().add(overlay);
        return overlay;
    }

    /**
     * Initializes the particle system for visual effects.
     *
     * <p>Creates and starts a ParticleSystem instance using the particle container
     * from FXML. This system handles various visual effects throughout the game
     * including explosions, trails, and celebration effects.</p>
     *
     * @see ParticleSystem
     */
    private void initParticleSystem() {
        if (particleContainer != null) {
            particleSystem = new ParticleSystem(particleContainer);
            particleSystem.start();
            System.out.println("✓ Particle system initialized");
        } else {
            System.err.println("⚠ Particle container not found in FXML");
        }
    }

    /**
     * Sets up a listener for level changes to trigger appropriate effects.
     *
     * <p>Monitors the level label text property and triggers visual and audio effects
     * when the level changes, including special handling for level 2 and boss level (level 3).</p>
     *
     * <p><strong>Level Change Effects:</strong></p>
     * <ul>
     *   <li><strong>Level 1 → Level 2:</strong> Fade transition and "LEVEL 2" text</li>
     *   <li><strong>Level 2 → Level 3:</strong> Boss mode activation with flash effects</li>
     *   <li><strong>Any other level change:</strong> Enhanced level up effect</li>
     * </ul>
     */
    private void setupLevelChangeListener() {
        if (levelLabelInternal != null) {
            levelLabelInternal.textProperty().addListener((obs, oldVal, newVal) -> {
                try {
                    int newLevel = Integer.parseInt(newVal);
                    int oldLevel = oldVal.isEmpty() ? 1 : Integer.parseInt(oldVal);

                    if (newLevel != oldLevel) {
                        // Level 2 fade transition
                        if (newLevel == 2 && oldLevel == 1) {
                            playLevelUpFadeTransition();
                            showLevelText("LEVEL 2");
                        }

                        // Only Level 3 is boss level
                        boolean shouldBeBossLevel = (newLevel == 3);

                        if (shouldBeBossLevel && !isBossLevel) {
                            activateBossMode();
                        } else if (!shouldBeBossLevel && isBossLevel) {
                            deactivateBossMode();
                        }

                        // Show level up effect for any level change (except initial)
                        if (!oldVal.isEmpty() && !oldVal.equals("1")) {
                            playEnhancedLevelUpEffect();
                        }
                    }
                } catch (NumberFormatException ignored) {}
            });
        }
    }

    // ==================== LEVEL TRANSITION EFFECTS ====================

    /**
     * Plays a fade transition when reaching level 2.
     *
     * <p>Creates a smooth fade effect on the game container to visually indicate
     * the transition to level 2, accompanied by a level up sound. The fade
     * animation lasts 1.2 seconds and transitions from slightly transparent
     * to fully opaque.</p>
     *
     * <p><strong>Visual Effect:</strong> Game container fades from 30% opacity to 100% opacity</p>
     * <p><strong>Audio Effect:</strong> Level up sound plays</p>
     */
    public void playLevelUpFadeTransition() {
        Platform.runLater(() -> {
            // Use gameContainer as the root pane for the fade transition
            Pane rootPane = gameContainer;

            // Create fade transition from transparent to opaque
            FadeTransition ft = new FadeTransition(Duration.millis(1200), rootPane);
            ft.setFromValue(0.3);  // Start slightly transparent
            ft.setToValue(1.0);    // End fully opaque
            ft.setCycleCount(1);

            // Optional: Add easing for smoother animation
            ft.setOnFinished(e -> {
                System.out.println("✓ Level 2 fade transition completed");
            });

            ft.play();

            // Also play level up sound
            SoundManager.playLevelUpSound();
        });
    }

    /**
     * Displays floating text for level transitions.
     *
     * <p>Creates an animated text label that fades in and out to indicate level changes.
     * The text appears with a yellow color and drop shadow effect, centered near
     * the top of the game container.</p>
     *
     * @param text The text to display (e.g., "LEVEL 2")
     */
    public void showLevelText(String text) {
        Platform.runLater(() -> {
            Label lbl = new Label(text);
            lbl.setStyle("-fx-font-size: 40px; -fx-text-fill: yellow; -fx-font-weight: bold; " +
                    "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 10, 0.5, 0, 2);");
            lbl.setOpacity(0);

            // Add to gameContainer instead of rootPane
            gameContainer.getChildren().add(lbl);

            // Center the label
            lbl.setLayoutX(gameContainer.getWidth() / 2 - 80);
            lbl.setLayoutY(100);

            // Fade in and out animation
            FadeTransition ft = new FadeTransition(Duration.millis(1500), lbl);
            ft.setFromValue(0);
            ft.setToValue(1);
            ft.setAutoReverse(true);
            ft.setCycleCount(2);
            ft.setOnFinished(e -> gameContainer.getChildren().remove(lbl));
            ft.play();
        });
    }

    // ==================== BOSS LEVEL EFFECTS ====================

    /**
     * Checks and activates boss mode based on game controller state.
     *
     * <p>Synchronizes the GUI's boss mode state with the game controller's state,
     * ensuring visual effects match the game logic. This method should be called
     * after significant game state changes to ensure the GUI reflects the correct
     * boss mode status.</p>
     */
    public void checkBossLevelFromGameController() {
        if (gameController != null && gameController.isBossMode() && !isBossLevel) {
            activateBossMode();
        } else if (gameController != null && !gameController.isBossMode() && isBossLevel) {
            deactivateBossMode();
        }
    }

    /**
     * Activates boss mode visual effects for level 3.
     *
     * <p>Applies special styling, activates particle system boss mode, and plays
     * transition effects to indicate the start of a challenging boss level.</p>
     *
     * <p><strong>Effects Applied:</strong></p>
     * <ul>
     *   <li>Adds "boss-level" CSS class to game board for special styling</li>
     *   <li>Adds "boss-mode" CSS class to game container</li>
     *   <li>Activates boss mode in particle system for enhanced effects</li>
     *   <li>Plays boss level transition flash effects</li>
     *   <li>Plays boss level sound effects</li>
     * </ul>
     *
     * @see #playBossLevelTransition()
     * @see #playBossLevelSound()
     * @see ParticleSystem#setBossMode(boolean)
     */
    private void activateBossMode() {
        System.out.println("🔥 BOSS LEVEL ACTIVATED! (Level 3)");
        isBossLevel = true;

        if (gameBoard != null) {
            gameBoard.getStyleClass().add("boss-level");
        }

        if (gameContainer != null) {
            gameContainer.getStyleClass().add("boss-mode");
        }

        // Activate boss mode in particle system
        if (particleSystem != null) {
            particleSystem.setBossMode(true);
        }

        playBossLevelTransition();
        playBossLevelSound();
    }

    /**
     * Deactivates boss mode visual effects.
     *
     * <p>Removes boss level styling and resets particle system to normal mode
     * when boss level is completed or exited.</p>
     *
     * <p><strong>Effects Removed:</strong></p>
     * <ul>
     *   <li>Removes "boss-level" CSS class from game board</li>
     *   <li>Removes "boss-mode" CSS class from game container</li>
     *   <li>Deactivates boss mode in particle system</li>
     * </ul>
     */
    private void deactivateBossMode() {
        System.out.println("✓ Boss level completed");
        isBossLevel = false;

        if (gameBoard != null) {
            gameBoard.getStyleClass().remove("boss-level");
        }

        if (gameContainer != null) {
            gameContainer.getStyleClass().remove("boss-mode");
        }

        // Deactivate boss mode in particle system
        if (particleSystem != null) {
            particleSystem.setBossMode(false);
        }
    }

    /**
     * Plays a flash transition effect for boss level activation.
     *
     * <p>Creates a dramatic flashing red overlay to visually indicate the start
     * of a boss level, followed by a boss level notification. The flash consists
     * of two quick red pulses with varying opacity.</p>
     *
     * <p><strong>Animation Sequence:</strong></p>
     * <ol>
     *   <li>First red flash: 0% → 70% → 0% opacity (100ms each)</li>
     *   <li>Second red flash: 0% → 50% → 0% opacity (100ms each)</li>
     *   <li>Shows "⚠ BOSS LEVEL ⚠" notification</li>
     * </ol>
     */
    private void playBossLevelTransition() {
        if (gameContainer == null) return;

        Rectangle flashOverlay = new Rectangle(300, 600);
        flashOverlay.setFill(Color.rgb(255, 0, 68, 0.0));
        flashOverlay.setMouseTransparent(true);

        gameContainer.getChildren().add(flashOverlay);

        Timeline flashTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(flashOverlay.fillProperty(), Color.rgb(255, 0, 68, 0.0))
                ),
                new KeyFrame(Duration.millis(100),
                        new KeyValue(flashOverlay.fillProperty(), Color.rgb(255, 0, 68, 0.7))
                ),
                new KeyFrame(Duration.millis(200),
                        new KeyValue(flashOverlay.fillProperty(), Color.rgb(255, 0, 68, 0.0))
                ),
                new KeyFrame(Duration.millis(300),
                        new KeyValue(flashOverlay.fillProperty(), Color.rgb(255, 0, 68, 0.5))
                ),
                new KeyFrame(Duration.millis(400),
                        new KeyValue(flashOverlay.fillProperty(), Color.rgb(255, 0, 68, 0.0))
                )
        );

        flashTimeline.setOnFinished(e -> {
            gameContainer.getChildren().remove(flashOverlay);
            showBossLevelNotification();
        });

        flashTimeline.play();
    }

    /**
     * Displays a boss level notification text with animation.
     *
     * <p>Shows "⚠ BOSS LEVEL ⚠" text with scaling and fading animations
     * to emphasize the boss level start. The text appears with red color
     * and scales up slightly before fading out over 2 seconds.</p>
     */
    private void showBossLevelNotification() {
        Text bossText = new Text("⚠ BOSS LEVEL ⚠");
        bossText.setFill(Color.web("#ff0044"));
        bossText.setFont(Font.font("Arial Black", 32));
        bossText.setX(30);
        bossText.setY(300);

        gameContainer.getChildren().add(bossText);

        Timeline notificationTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(bossText.opacityProperty(), 0.0),
                        new KeyValue(bossText.scaleXProperty(), 0.5),
                        new KeyValue(bossText.scaleYProperty(), 0.5)
                ),
                new KeyFrame(Duration.millis(200),
                        new KeyValue(bossText.opacityProperty(), 1.0),
                        new KeyValue(bossText.scaleXProperty(), 1.2),
                        new KeyValue(bossText.scaleYProperty(), 1.2)
                ),
                new KeyFrame(Duration.millis(1500),
                        new KeyValue(bossText.opacityProperty(), 1.0)
                ),
                new KeyFrame(Duration.millis(2000),
                        new KeyValue(bossText.opacityProperty(), 0.0)
                )
        );

        notificationTimeline.setOnFinished(e -> gameContainer.getChildren().remove(bossText));
        notificationTimeline.play();
    }

    // ==================== UI PROPERTY BINDING ====================

    /**
     * Binds the level label to a property for automatic updates.
     *
     * <p>Establishes a binding between the level label's text property and
     * the provided integer property. When the property value changes,
     * the label text updates automatically.</p>
     *
     * @param levelProperty The IntegerProperty containing the current game level.
     *                      Must not be null for binding to work.
     */
    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabelInternal != null && levelProperty != null)
            levelLabelInternal.textProperty().bind(levelProperty.asString());
    }

    /**
     * Binds the lines cleared label to a property for automatic updates.
     *
     * <p>Establishes a binding between the lines label's text property and
     * the provided integer property. When the property value changes,
     * the label text updates automatically.</p>
     *
     * @param linesProperty The IntegerProperty containing the number of cleared lines.
     *                      Must not be null for binding to work.
     */
    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null)
            linesLabel.textProperty().bind(linesProperty.asString());
    }

    /**
     * Binds the score label to a property for automatic updates.
     *
     * <p>Establishes a binding between the score label's text property and
     * the provided integer property. When the property value changes,
     * the label text updates automatically.</p>
     *
     * @param scoreProperty The IntegerProperty containing the current game score.
     *                      Must not be null for binding to work.
     */
    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabelInternal != null && scoreProperty != null)
            scoreLabelInternal.textProperty().bind(scoreProperty.asString());
    }

    // ==================== INPUT HANDLING ====================

    /**
     * Handles key press events for game control.
     *
     * <p>Processes keyboard input for game actions, including local handling of
     * P/p for pause/resume and N/n for new game for immediate feedback.
     * Other key events are delegated to the registered event listener.</p>
     *
     * <p><strong>Locally Handled Keys:</strong></p>
     * <ul>
     *   <li><strong>P:</strong> Immediately toggles pause state</li>
     *   <li><strong>N:</strong> Immediately starts new game if game board is visible</li>
     * </ul>
     *
     * @param e The KeyEvent containing information about the key press
     *
     * @see InputEventListener#handleKeyPressed(javafx.scene.input.KeyEvent, boolean, boolean, GuiController)
     */
    private void handleKeyPressed(KeyEvent e) {
        if (eventListener != null && !isAnimatingLineClear && !isVictory.get()) {
            eventListener.handleKeyPressed(e, isPause.get(), isGameOver.get(), this);
        }

        // NEW: Also handle some keys locally for immediate response
        switch (e.getCode()) {
            case P:
                // Direct pause toggle for immediate feedback
                // KeyCode.P handles both uppercase and lowercase 'p'
                if (!isGameOver.get() && !isVictory.get() && !isAnimatingLineClear) {
                    togglePause();
                }
                break;
            case N:
                // KeyCode.N handles both uppercase and lowercase 'n'
                // Start new game from any state
                if (gameBoard.isVisible()) {
                    startGame();
                }
                break;
        }
    }

    /**
     * Handles key release events for game control.
     *
     * <p>Passes key release events to the event listener for processing,
     * particularly for sliding state management. This is important for
     * tracking when movement keys are released to stop continuous sliding.</p>
     *
     * @param e The KeyEvent containing information about the key release
     *
     * @see InputEventListener#handleKeyReleased(javafx.scene.input.KeyEvent, InputEventListener.SlidingState)
     */
    private void handleKeyReleased(KeyEvent e) {
        if (eventListener != null && !isVictory.get()) {
            eventListener.handleKeyReleased(e, slidingState);
        }
    }

    /**
     * Handles automatic sliding movement based on current sliding state.
     *
     * <p>Called periodically by the slide timeline to process continuous
     * movement when arrow keys are held down. Delegates to the event listener's
     * sliding movement handler.</p>
     *
     * @see InputEventListener#handleSlidingMovement(InputEventListener.SlidingState, boolean, boolean, GuiController)
     */
    private void handleSliding() {
        if (eventListener != null && !isAnimatingLineClear && !isVictory.get()) {
            eventListener.handleSlidingMovement(slidingState, isPause.get(), isGameOver.get(), this);
        }
    }

    // ==================== GAME STATE CONTROL ====================

    /**
     * Toggles the pause state of the game.
     *
     * <p>Switches between paused and running states, updating visual elements,
     * animation timelines, sound playback, and focus management accordingly.</p>
     *
     * <p><strong>When Pausing:</strong></p>
     * <ul>
     *   <li>Stops slide timeline</li>
     *   <li>Pauses particle system</li>
     *   <li>Shows pause overlay</li>
     *   <li>Pauses background music</li>
     *   <li>Logs pause event</li>
     * </ul>
     *
     * <p><strong>When Resuming:</strong></p>
     * <ul>
     *   <li>Restarts slide timeline</li>
     *   <li>Resumes particle system</li>
     *   <li>Hides pause overlay</li>
     *   <li>Resumes background music</li>
     *   <li>Refocuses game panel</li>
     *   <li>Logs resume event</li>
     * </ul>
     *
     * <p><strong>Cannot pause when:</strong></p>
     * <ul>
     *   <li>Game is over</li>
     *   <li>Line clear animation is playing</li>
     *   <li>Game is in victory state</li>
     * </ul>
     */
    public void togglePause() {
        if (isGameOver.get() || isAnimatingLineClear || isVictory.get()) return;
        if (isPause.get()) {
            isPause.set(false);
            if (slideTimeline != null) slideTimeline.play();
            if (particleSystem != null) particleSystem.resume();
            pauseOverlay.setVisible(false);
            SoundManager.resumeBackgroundMusic();
            refocusGamePanel();
            System.out.println("Game resumed (Press P to resume)");
        } else {
            isPause.set(true);
            if (slideTimeline != null) slideTimeline.pause();
            if (particleSystem != null) particleSystem.pause();
            pauseOverlay.setVisible(true);
            SoundManager.pauseBackgroundMusic();
            System.out.println("Game paused (Press P to resume)");
        }
    }

    /**
     * Starts a new game from the menu or via keyboard shortcut.
     *
     * <p>Resets the game state, hides menus, initializes visual elements,
     * starts game music, and prepares the game for play.</p>
     *
     * <p><strong>Startup Sequence:</strong></p>
     * <ol>
     *   <li>Hides menu group</li>
     *   <li>Shows game board</li>
     *   <li>Resets animation state</li>
     *   <li>Hides game over panel</li>
     *   <li>Starts game music</li>
     *   <li>Calls event listener to create new game</li>
     *   <li>Refocuses game panel</li>
     *   <li>Resumes particle system</li>
     *   <li>Resets boss level state</li>
     *   <li>Shows new game notification</li>
     * </ol>
     */
    private void startGame() {
        System.out.println("=== GUI STARTING NEW GAME (N key pressed) ===");
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isAnimatingLineClear = false;
        pendingClearedRows.clear();

        // Hide game over panel
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        refocusGamePanel();

        // Ensure particle system is running
        if (particleSystem != null) {
            particleSystem.resume();
        }

        // Reset boss level state
        isBossLevel = false;
        deactivateBossMode();

        // Show quick notification
        showQuickNotification("NEW GAME STARTED!", Color.CYAN, 1500);
    }

    /**
     * Resumes the game from a paused state.
     *
     * <p>Simply calls {@link #togglePause()} if the game is not over or in victory state.
     * This method is primarily used by the resume button in the menu.</p>
     */
    private void resumeGame() {
        if (!isGameOver.get() && !isVictory.get()) togglePause();
    }

    /**
     * Quits the game application.
     *
     * <p>Performs cleanup operations and exits the JavaFX application.</p>
     *
     * <p><strong>Cleanup Sequence:</strong></p>
     * <ol>
     *   <li>Calls {@link #cleanup()} to release resources</li>
     *   <li>Stops background music</li>
     *   <li>Exits application with status code 0</li>
     * </ol>
     */
    private void quitGame() {
        cleanup();
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    /**
     * Initializes a new game programmatically.
     *
     * <p>Resets game state, shows the game board, starts music, and prepares
     * for gameplay. Used by the game controller to initiate new games.</p>
     *
     * <p><strong>Note:</strong> This is a compatibility method that can be called
     * externally, whereas {@link #startGame()} is for internal/UI use.</p>
     *
     * @see #startGame()
     */
    public void newGame() {
        if (slideTimeline != null) slideTimeline.stop();

        // Hide game over panel
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        isAnimatingLineClear = false;
        pendingClearedRows.clear();
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        refocusGamePanel();
        if (slideTimeline != null) slideTimeline.play();

        // Reset boss mode
        deactivateBossMode();
    }

    // ==================== VISUAL INITIALIZATION ====================

    /**
     * Initializes the game view with the current game state.
     *
     * <p>Sets up all visual components including background grid, foreground brick,
     * ghost piece, and next piece preview based on the provided game data.
     * This method should be called once at game start and when the view needs
     * complete reinitialization.</p>
     *
     * <p><strong>Initialization Steps:</strong></p>
     * <ol>
     *   <li>Calculates cell dimensions based on grid size</li>
     *   <li>Initializes background grid with empty cells</li>
     *   <li>Initializes foreground panel for current brick</li>
     *   <li>Initializes ghost panel for landing preview</li>
     *   <li>Enforces proper layer ordering (background → ghost → foreground)</li>
     *   <li>Initializes next piece preview</li>
     *   <li>Updates game state and refreshes all visual components</li>
     *   <li>Refocuses game panel for keyboard input</li>
     * </ol>
     *
     * @param boardMatrix The current game board state matrix (20×10).
     *                    Each element represents a cell (0 = empty, >0 = brick type).
     * @param brick The current falling brick's view data including position and shape.
     * @param nextBrick The next brick's view data for preview display.
     *
     * @throws NullPointerException if boardMatrix is null
     */
    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        System.out.println("=== INITIALIZING GAME VIEW ===");

        cellWidth = GRID_WIDTH / GRID_COLS;
        cellHeight = GRID_HEIGHT / GRID_ROWS;

        System.out.println("Grid: " + GRID_ROWS + "x" + GRID_COLS + ", Cell: " + cellWidth + "x" + cellHeight);
        System.out.println("Game Panel Size: " + GRID_WIDTH + "x" + GRID_HEIGHT);

        initializeBackgroundGrid();
        initializeForegroundPanel(brick);
        initializeGhostPanel(brick);
        enforceLayerOrder();

        initNextPieceView();

        this.currentBrick = brick;
        this.nextBrick = nextBrick;

        if (boardMatrix != null) {
            updateGameState(boardMatrix);
        }
        refreshBackground();
        refreshForeground(brick);
        refreshNextPiece(nextBrick);

        refocusGamePanel();
        System.out.println("=== GAME VIEW INITIALIZED ===");
    }

    /**
     * Initializes the background grid of empty cells.
     *
     * <p>Creates a matrix of Rectangle objects representing the game board's
     * background cells with appropriate styling and dimensions. Each cell is
     * positioned according to its grid coordinates and sized based on the
     * calculated cell dimensions.</p>
     *
     * <p><strong>Visual Properties:</strong></p>
     * <ul>
     *   <li>Fill: Dark blue-gray (RGB 25, 25, 35)</li>
     *   <li>Stroke: Slightly lighter gray (RGB 40, 40, 50)</li>
     *   <li>Stroke Width: 0.5 pixels</li>
     *   <li>Background: Same as fill color</li>
     * </ul>
     */
    private void initializeBackgroundGrid() {
        backgroundMatrix = new Rectangle[GRID_ROWS][GRID_COLS];
        gamePanel.getChildren().clear();

        gamePanel.setPrefSize(GRID_WIDTH, GRID_HEIGHT);
        gamePanel.setStyle("-fx-background-color: rgb(25, 25, 35);");

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                Rectangle rect = new Rectangle(cellWidth, cellHeight);
                rect.setFill(Color.rgb(25, 25, 35));
                rect.setStroke(Color.rgb(40, 40, 50));
                rect.setStrokeWidth(0.5);

                rect.setLayoutX(col * cellWidth);
                rect.setLayoutY(row * cellHeight);

                backgroundMatrix[row][col] = rect;
                gamePanel.getChildren().add(rect);
            }
        }

        System.out.println("✓ Background grid initialized: " + GRID_ROWS + "x" + GRID_COLS);
    }

    /**
     * Initializes the foreground panel for the current falling brick.
     *
     * <p>Creates a matrix of transparent rectangles sized to match the brick's
     * shape dimensions. The panel is positioned and sized to accommodate the
     * largest possible brick shape (4×4).</p>
     *
     * @param brick The current brick's view data for determining panel dimensions.
     *              If null, uses default 4×4 dimensions.
     */
    private void initializeForegroundPanel(ViewData brick) {
        brickPanel.getChildren().clear();

        int brickRows = 4;
        int brickCols = 4;

        if (brick != null && brick.getShape() != null) {
            brickRows = brick.getShape().length;
            brickCols = brick.getShape()[0].length;
        }

        foregroundMatrix = new Rectangle[brickRows][brickCols];

        brickPanel.setPrefSize(brickCols * cellWidth, brickRows * cellHeight);
        brickPanel.setStyle("-fx-background-color: transparent;");

        for (int r = 0; r < brickRows; r++) {
            for (int c = 0; c < brickCols; c++) {
                Rectangle rect = createTransparentRectangle();
                rect.setLayoutX(c * cellWidth);
                rect.setLayoutY(r * cellHeight);
                foregroundMatrix[r][c] = rect;
                brickPanel.getChildren().add(rect);
            }
        }

        System.out.println("✓ Foreground panel initialized: " + brickRows + "x" + brickCols);
    }

    /**
     * Initializes the ghost panel for showing where the brick will land.
     *
     * <p>Creates a matrix of transparent rectangles sized to match the brick's
     * shape dimensions. The ghost panel renders a semi-transparent version of
     * the current brick at its projected landing position.</p>
     *
     * @param brick The current brick's view data for determining panel dimensions.
     *              If null, uses default 4×4 dimensions.
     */
    private void initializeGhostPanel(ViewData brick) {
        ghostPanel.getChildren().clear();

        int brickRows = 4;
        int brickCols = 4;

        if (brick != null && brick.getShape() != null) {
            brickRows = brick.getShape().length;
            brickCols = brick.getShape()[0].length;
        }

        ghostMatrix = new Rectangle[brickRows][brickCols];

        ghostPanel.setPrefSize(brickCols * cellWidth, brickRows * cellHeight);
        ghostPanel.setStyle("-fx-background-color: transparent;");

        for (int r = 0; r < brickRows; r++) {
            for (int c = 0; c < brickCols; c++) {
                Rectangle rect = createTransparentRectangle();
                rect.setLayoutX(c * cellWidth);
                rect.setLayoutY(r * cellHeight);
                ghostMatrix[r][c] = rect;
                ghostPanel.getChildren().add(rect);
            }
        }

        System.out.println("✓ Ghost panel initialized: " + brickRows + "x" + brickCols);
    }

    /**
     * Creates a transparent rectangle for use in brick and ghost panels.
     *
     * <p>Creates a rectangle with the current cell dimensions, fully transparent
     * fill and stroke, and initially hidden. These rectangles serve as placeholders
     * that will be made visible and colored when they need to display brick cells.</p>
     *
     * @return A transparent Rectangle with appropriate dimensions (cellWidth × cellHeight),
     *         invisible and with transparent fill/stroke.
     */
    private Rectangle createTransparentRectangle() {
        Rectangle rect = new Rectangle(cellWidth, cellHeight);
        rect.setFill(Color.TRANSPARENT);
        rect.setStroke(Color.TRANSPARENT);
        rect.setVisible(false);
        return rect;
    }

    /**
     * Enforces proper Z-order layering of game panels.
     *
     * <p>Sets the view order of panels to ensure that background, ghost, and
     * foreground panels are rendered in the correct order for proper visual appearance.
     * Lower view order numbers render on top of higher numbers.</p>
     *
     * <p><strong>Layer Order (top to bottom):</strong></p>
     * <ol>
     *   <li>Foreground brick (viewOrder: 0)</li>
     *   <li>Ghost piece (viewOrder: 500)</li>
     *   <li>Background grid (viewOrder: 1000)</li>
     * </ol>
     */
    private void enforceLayerOrder() {
        gamePanel.setViewOrder(1000);
        ghostPanel.setViewOrder(500);
        brickPanel.setViewOrder(0);
    }

    /**
     * Updates the internal game state matrix with new board data.
     *
     * <p>Copies the provided board matrix into the internal state matrix,
     * handling dimension mismatches by truncating or padding as needed.
     * This method ensures the internal state always matches the visible
     * grid dimensions (GRID_ROWS × GRID_COLS).</p>
     *
     * @param boardMatrix The new game board state matrix. Must not be null.
     *                    If dimensions exceed GRID_ROWS × GRID_COLS, extra
     *                    rows/columns are truncated. If smaller, missing
     *                    cells are filled with 0 (empty).
     *
     * @throws NullPointerException if boardMatrix is null
     */
    public void updateGameState(int[][] boardMatrix) {
        if (boardMatrix == null) {
            System.err.println("❌ Cannot update game state: boardMatrix is null");
            return;
        }

        // Ensure boardMatrix matches our grid dimensions
        int rowsToCopy = Math.min(boardMatrix.length, GRID_ROWS);
        int colsToCopy = Math.min(boardMatrix[0].length, GRID_COLS);

        if (gameStateMatrix == null) {
            gameStateMatrix = new int[GRID_ROWS][GRID_COLS];
        }

        for (int r = 0; r < GRID_ROWS; r++) {
            for (int c = 0; c < GRID_COLS; c++) {
                if (r < rowsToCopy && c < colsToCopy) {
                    gameStateMatrix[r][c] = boardMatrix[r][c];
                } else {
                    gameStateMatrix[r][c] = 0;
                }
            }
        }
    }

    // ==================== CORE RENDERING METHODS ====================

    /**
     * Handles the result of a brick movement or placement.
     *
     * <p>Processes DownData to update the visual state based on whether
     * a brick was locked in place or is still moving. All updates are
     * performed on the JavaFX Application Thread to ensure thread safety.</p>
     *
     * <p><strong>Processing Logic:</strong></p>
     * <ul>
     *   <li>If brick is locked: Calls {@link #handleLockedBrick(DownData)}</li>
     *   <li>If brick is still moving: Calls {@link #handleMovingBrick(DownData)}</li>
     *   <li>Checks boss level status after processing</li>
     * </ul>
     *
     * @param data The DownData containing information about the brick's state.
     *             Must not be null.
     *
     * @throws NullPointerException if data is null
     */
    public void handleDownResult(DownData data) {
        if (data == null) {
            System.err.println("❌ handleDownResult: data is null");
            return;
        }

        Platform.runLater(() -> {
            try {
                if (data.isLocked()) {
                    handleLockedBrick(data);
                } else {
                    handleMovingBrick(data);
                }

                // Check boss level status after brick placement
                checkBossLevelFromGameController();
            } catch (Exception e) {
                System.err.println("❌ Error in handleDownResult: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Handles visual updates when a brick is locked in place.
     *
     * <p>Processes the locked brick sequence including:</p>
     * <ol>
     *   <li>Immediately updates board with locked state</li>
     *   <li>Refreshes background to show locked brick</li>
     *   <li>Clears foreground and ghost displays</li>
     *   <li>Plays landing sound effect</li>
     *   <li>Processes row clearing if applicable</li>
     * </ol>
     *
     * @param data The DownData containing locked brick information
     */
    private void handleLockedBrick(DownData data) {
        Platform.runLater(() -> {
            try {
                // Immediately update the board with the locked state
                if (data.getBoardMatrix() != null) {
                    updateGameState(data.getBoardMatrix());
                    refreshBackground();
                }

                clearForeground();
                clearGhost();
                SoundManager.playLandingSound();

                // Check for line clearing
                handleRowClearing(data);
            } catch (Exception e) {
                System.err.println("❌ Error in handleLockedBrick: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Handles visual updates for a moving brick.
     *
     * <p>Processes the moving brick sequence including:</p>
     * <ol>
     *   <li>Updates background with current board state</li>
     *   <li>Refreshes foreground brick display at new position</li>
     *   <li>Updates ghost piece at projected landing position</li>
     * </ol>
     *
     * @param data The DownData containing moving brick information
     */
    private void handleMovingBrick(DownData data) {
        Platform.runLater(() -> {
            try {
                // Update background with current board state
                if (data.getBoardMatrix() != null) {
                    updateGameState(data.getBoardMatrix());
                    refreshBackground();
                }

                if (data.getViewData() != null) {
                    refreshForeground(data.getViewData());
                    refreshGhost(data.getViewData());
                }
            } catch (Exception e) {
                System.err.println("❌ Error in handleMovingBrick: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Refreshes the background grid based on the current game state.
     *
     * <p>Updates each cell's appearance in the background matrix according to
     * the current game state matrix values. Empty cells (value = 0) are shown
     * as dark grid cells, while occupied cells show the appropriate brick color.</p>
     *
     * <p><strong>Performance Note:</strong> This method iterates through all
     * 200 cells (20×10 grid) and should be optimized if performance issues arise.</p>
     *
     * @throws IllegalStateException if backgroundMatrix or gameStateMatrix are not initialized
     */
    public void refreshBackground() {
        if (backgroundMatrix == null || gameStateMatrix == null) {
            System.err.println("❌ Cannot refresh background: matrices not initialized");
            return;
        }

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                Rectangle rect = backgroundMatrix[row][col];
                if (rect != null) {
                    int cellValue = gameStateMatrix[row][col];
                    updateCellAppearance(rect, cellValue);
                }
            }
        }
    }

    /**
     * Updates the visual appearance of a single grid cell.
     *
     * <p>Sets the fill color, stroke, and visibility of a rectangle based on
     * the cell value. This method is used for both background grid cells and
     * brick/ghost panel cells.</p>
     *
     * <p><strong>Cell Value Mapping:</strong></p>
     * <ul>
     *   <li>0 (empty): Dark blue-gray fill with grid lines</li>
     *   <li>1-8 (brick types): Appropriate brick color with black border</li>
     * </ul>
     *
     * @param rect The Rectangle representing the cell to update
     * @param cellValue The value indicating cell state (0 = empty, 1-8 = brick type)
     *
     * @see #getBrickColor(int) For brick type to color mapping
     */
    private void updateCellAppearance(Rectangle rect, int cellValue) {
        if (cellValue == 0) {
            rect.setFill(Color.rgb(25, 25, 35));
            rect.setStroke(Color.rgb(40, 40, 50));
            rect.setStrokeWidth(0.5);
        } else {
            Color brickColor = getBrickColor(cellValue);
            rect.setFill(brickColor);
            rect.setStroke(Color.BLACK);
            rect.setStrokeWidth(1.0);
        }
        rect.setVisible(true);
    }

    /**
     * Refreshes the foreground brick display.
     *
     * <p>Updates the position and appearance of the current falling brick
     * based on the provided ViewData. The brick panel is repositioned to
     * match the brick's grid coordinates, and individual brick cells are
     * colored according to the brick's shape data.</p>
     *
     * @param brick The ViewData containing the current brick's state and appearance.
     *              If null, paused, or matrices not initialized, the method returns early.
     */
    private void refreshForeground(ViewData brick) {
        if (brick == null || isPause.get() || foregroundMatrix == null) {
            return;
        }

        int[][] shape = brick.getShape();
        if (shape == null) return;

        double pixelX = brick.getX() * cellWidth;
        double pixelY = brick.getY() * cellHeight;

        brickPanel.setLayoutX(pixelX);
        brickPanel.setLayoutY(pixelY);

        if (foregroundMatrix.length != shape.length ||
                (shape.length > 0 && foregroundMatrix[0].length != shape[0].length)) {
            initializeForegroundPanel(brick);
        }

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (r < foregroundMatrix.length && c < foregroundMatrix[r].length) {
                    Rectangle rect = foregroundMatrix[r][c];
                    if (rect != null) {
                        if (shape[r][c] != 0) {
                            Color brickColor = getBrickColor(shape[r][c]);
                            rect.setFill(brickColor);
                            rect.setStroke(Color.BLACK);
                            rect.setStrokeWidth(0.5);
                            rect.setVisible(true);
                        } else {
                            rect.setFill(Color.TRANSPARENT);
                            rect.setStroke(Color.TRANSPARENT);
                            rect.setVisible(false);
                        }
                    }
                }
            }
        }
    }

    /**
     * Refreshes the ghost piece display showing where the brick will land.
     *
     * <p>Updates the position and appearance of the ghost piece based on the
     * provided ViewData. The ghost piece is a semi-transparent version of the
     * current brick shown at its projected landing position (ghostY).</p>
     *
     * <p><strong>Ghost Appearance:</strong> 20% opacity fill with 50% opacity stroke</p>
     *
     * @param brick The ViewData containing the current brick's state.
     *              The ghostY property determines the vertical landing position.
     */
    private void refreshGhost(ViewData brick) {
        if (brick == null || ghostMatrix == null) {
            return;
        }

        int[][] shape = brick.getShape();
        if (shape == null) return;

        // Get ghost position from the brick
        double pixelX = brick.getX() * cellWidth;
        double pixelY = brick.getGhostY() * cellHeight;

        ghostPanel.setLayoutX(pixelX);
        ghostPanel.setLayoutY(pixelY);

        if (ghostMatrix.length != shape.length ||
                (shape.length > 0 && ghostMatrix[0].length != shape[0].length)) {
            initializeGhostPanel(brick);
        }

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (r < ghostMatrix.length && c < ghostMatrix[r].length) {
                    Rectangle ghostRect = ghostMatrix[r][c];
                    if (ghostRect != null) {
                        if (shape[r][c] != 0) {
                            Color baseColor = getBrickColor(shape[r][c]);
                            // FIXED: Set proper ghost appearance
                            ghostRect.setFill(baseColor.deriveColor(0, 1, 1, 0.2));  // More transparent
                            ghostRect.setStroke(baseColor.deriveColor(0, 1, 0.8, 0.5));  // Slightly visible stroke
                            ghostRect.setStrokeWidth(1.5);
                            ghostRect.setVisible(true);
                        } else {
                            ghostRect.setVisible(false);
                        }
                    }
                }
            }
        }

        // FIXED: Ensure ghost panel is at correct Z-order and visible
        ghostPanel.toFront();
        ghostPanel.setVisible(true);
    }

    /**
     * Clears the foreground brick display.
     *
     * <p>Sets all rectangles in the foreground matrix to transparent and invisible.
     * This is called when a brick locks in place and needs to be removed from
     * the foreground display (as it becomes part of the background).</p>
     */
    private void clearForeground() {
        if (foregroundMatrix != null) {
            for (Rectangle[] row : foregroundMatrix) {
                for (Rectangle rect : row) {
                    if (rect != null) {
                        rect.setFill(Color.TRANSPARENT);
                        rect.setStroke(Color.TRANSPARENT);
                        rect.setVisible(false);
                    }
                }
            }
        }
    }

    /**
     * Clears the ghost piece display.
     *
     * <p>Sets all rectangles in the ghost matrix to transparent and invisible,
     * and hides the ghost panel. This is called when a brick locks in place
     * or when the ghost display is no longer needed.</p>
     */
    private void clearGhost() {
        if (ghostMatrix != null) {
            for (Rectangle[] row : ghostMatrix) {
                for (Rectangle rect : row) {
                    if (rect != null) {
                        rect.setFill(Color.TRANSPARENT);
                        rect.setStroke(Color.TRANSPARENT);
                        rect.setVisible(false);
                    }
                }
            }
        }
        if (ghostPanel != null) {
            ghostPanel.setVisible(false);
        }
    }

    // ==================== LINE CLEARING ANIMATIONS ====================

    /**
     * Handles row clearing animation and effects.
     *
     * <p>Processes line clearing after a brick locks in place. If lines were cleared,
     * plays visual and audio effects, updates the board state, and spawns the next brick.
     * If no lines were cleared, spawns the next brick immediately.</p>
     *
     * @param data The DownData containing row clearing information.
     *             The ClearRow object within indicates which rows were cleared.
     */
    private void handleRowClearing(DownData data) {
        ClearRow clearRow = data.getClearRow();
        if (clearRow != null && clearRow.getLinesRemoved() > 0) {
            SoundManager.playLineClearSound();

            // Store cleared rows for animation
            pendingClearedRows = new ArrayList<>(clearRow.getClearedRows());

            // CRITICAL FIX: Immediately update the board with cleared state
            if (clearRow.getNewMatrix() != null) {
                updateGameState(clearRow.getNewMatrix());
                refreshBackground();
            }

            // Play animation over the already cleared board
            playSimpleLineClearAnimation(clearRow, () -> {
                // Clear pending state
                pendingClearedRows.clear();

                // Spawn next brick
                spawnNextBrick();
            });
        } else {
            spawnNextBrick();
        }
    }

    /**
     * Plays a simple line clear animation with flash effect.
     *
     * <p>Creates a quick visual effect for cleared lines including:</p>
     * <ol>
     *   <li>Flash effect on cleared rows (white flash then cleared)</li>
     *   <li>Notification text (SINGLE, DOUBLE, TRIPLE, TETRIS!)</li>
     *   <li>Short delay before continuing</li>
     * </ol>
     *
     * <p>The animation sets {@link #isAnimatingLineClear} to true during playback
     * to prevent other game actions from interfering.</p>
     *
     * @param clearRow The ClearRow data containing line clearing information
     * @param onComplete Callback to execute after animation completes.
     *                   Typically spawns the next brick.
     */
    private void playSimpleLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            if (onComplete != null) onComplete.run();
            return;
        }

        isAnimatingLineClear = true;
        List<Integer> clearedRows = clearRow.getClearedRows();

        // Step 1: Flash the cleared rows (they should already be cleared)
        playQuickFlashEffect(clearedRows);

        // Step 2: Show notification
        showLineClearNotification(clearRow.getLinesRemoved());

        // Step 3: Short delay then complete
        PauseTransition delay = new PauseTransition(Duration.millis(400));
        delay.setOnFinished(e -> {
            isAnimatingLineClear = false;
            if (onComplete != null) onComplete.run();
        });
        delay.play();
    }

    /**
     * Plays a quick flash effect on cleared rows.
     *
     * <p>Temporarily sets cleared rows to white, then restores them to their
     * cleared (empty) state after a short delay. Creates a visual "flash"
     * effect that helps players see which rows were cleared.</p>
     *
     * @param clearedRows List of row indices that were cleared (0-based,
     *                    visual coordinates)
     */
    private void playQuickFlashEffect(List<Integer> clearedRows) {
        if (clearedRows.isEmpty() || backgroundMatrix == null) return;

        // First, temporarily clear the rows to white for flash effect
        for (int row : clearedRows) {
            if (row >= 0 && row < GRID_ROWS) {
                for (int col = 0; col < GRID_COLS; col++) {
                    if (backgroundMatrix[row][col] != null) {
                        backgroundMatrix[row][col].setFill(Color.WHITE);
                    }
                }
            }
        }

        // Restore to cleared state (empty) after short delay
        PauseTransition restoreDelay = new PauseTransition(Duration.millis(200));
        restoreDelay.setOnFinished(e -> {
            for (int row : clearedRows) {
                if (row >= 0 && row < GRID_ROWS) {
                    for (int col = 0; col < GRID_COLS; col++) {
                        if (backgroundMatrix[row][col] != null) {
                            // These rows should now be empty (cleared)
                            backgroundMatrix[row][col].setFill(Color.rgb(25, 25, 35));
                            backgroundMatrix[row][col].setStroke(Color.rgb(40, 40, 50));
                        }
                    }
                }
            }
        });
        restoreDelay.play();
    }

    /**
     * Shows a line clear notification with appropriate text and animation.
     *
     * <p>Displays a text notification indicating how many lines were cleared,
     * with different colors and text for different line counts:</p>
     * <ul>
     *   <li>1 line: "SINGLE" (white)</li>
     *   <li>2 lines: "DOUBLE" (cyan)</li>
     *   <li>3 lines: "TRIPLE" (yellow)</li>
     *   <li>4 lines: "TETRIS!" (magenta)</li>
     *   <li>Other: "[n] LINES" (white)</li>
     * </ul>
     *
     * <p>The notification appears centered on the game board with a scale
     * and fade animation over 600ms.</p>
     *
     * @param linesCleared Number of lines cleared (1-4 typically, but supports more)
     */
    private void showLineClearNotification(int linesCleared) {
        String message;
        Color textColor;

        switch (linesCleared) {
            case 1:
                message = "SINGLE";
                textColor = Color.WHITE;
                break;
            case 2:
                message = "DOUBLE";
                textColor = Color.CYAN;
                break;
            case 3:
                message = "TRIPLE";
                textColor = Color.YELLOW;
                break;
            case 4:
                message = "TETRIS!";
                textColor = Color.MAGENTA;
                break;
            default:
                message = linesCleared + " LINES";
                textColor = Color.WHITE;
        }

        Text notification = new Text(message);
        notification.setFill(textColor);
        notification.setFont(Font.font("Arial Bold", 28));

        // Center the notification
        notification.setX(GRID_WIDTH / 2 - (message.length() * 7));
        notification.setY(GRID_HEIGHT / 2 + 30);

        gameContainer.getChildren().add(notification);

        // Animate notification
        Timeline notificationAnimation = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(notification.opacityProperty(), 1.0),
                        new KeyValue(notification.scaleXProperty(), 0.8),
                        new KeyValue(notification.scaleYProperty(), 0.8)
                ),
                new KeyFrame(Duration.millis(300),
                        new KeyValue(notification.opacityProperty(), 1.0),
                        new KeyValue(notification.scaleXProperty(), 1.1),
                        new KeyValue(notification.scaleYProperty(), 1.1)
                ),
                new KeyFrame(Duration.millis(600),
                        new KeyValue(notification.opacityProperty(), 0.0),
                        new KeyValue(notification.scaleXProperty(), 1.3),
                        new KeyValue(notification.scaleYProperty(), 1.3)
                )
        );

        notificationAnimation.setOnFinished(e -> gameContainer.getChildren().remove(notification));
        notificationAnimation.play();
    }

    /**
     * Spawns the next brick after the current one is locked.
     *
     * <p>Calls the event listener to spawn the next piece, then updates all
     * visual components to reflect the new brick. If spawning fails (game over),
     * triggers the game over sequence.</p>
     */
    private void spawnNextBrick() {
        if (eventListener != null && !isVictory.get()) {
            ViewData nextBrick = eventListener.spawnNextPiece();
            if (nextBrick != null) {
                this.currentBrick = nextBrick;
                refreshForeground(nextBrick);
                refreshGhost(nextBrick);
                refreshNextPiece(nextBrick);
            } else {
                gameOver();
            }
        }
    }

    // ==================== COMPATIBILITY METHODS ====================

    /**
     * Compatibility method to refresh brick display.
     *
     * <p>This method provides backward compatibility with code that expects
     * a simpler refresh method. Delegates to {@link #refreshForeground(ViewData)}.</p>
     *
     * @param brick The ViewData containing brick information
     *
     * @see #refreshForeground(ViewData)
     */
    public void refreshBrick(ViewData brick) {
        refreshForeground(brick);
    }

    /**
     * Main method to refresh game background from board matrix.
     *
     * <p>This is the primary method for updating the background display
     * with a new board state. It combines state update and visual refresh
     * in one call for convenience.</p>
     *
     * @param boardMatrix The game board state matrix to display.
     *                    If null, no action is taken.
     *
     * @see #updateGameState(int[][])
     * @see #refreshBackground()
     */
    public void refreshGameBackground(int[][] boardMatrix) {
        if (boardMatrix != null) {
            updateGameState(boardMatrix);
            refreshBackground();
        }
    }

    /**
     * Updates the board matrix and refreshes the background.
     *
     * <p>Alias for {@link #refreshGameBackground(int[][])} for compatibility
     * with different naming conventions.</p>
     *
     * @param boardMatrix The new game board state matrix
     *
     * @see #refreshGameBackground(int[][])
     */
    public void updateBoardMatrix(int[][] boardMatrix) {
        updateGameState(boardMatrix);
        refreshBackground();
    }

    // ==================== BRICK COLORS ====================

    /**
     * Gets the color associated with a brick type.
     *
     * <p>Maps brick type identifiers to specific colors for consistent visual
     * representation. The color mapping follows standard Tetris conventions
     * where possible.</p>
     *
     * <p><strong>Color Mapping:</strong></p>
     * <ul>
     *   <li>1 (I-piece): Cyan</li>
     *   <li>2 (J-piece): Blue</li>
     *   <li>3 (L-piece): Orange</li>
     *   <li>4 (O-piece): Yellow</li>
     *   <li>5 (S-piece): Green</li>
     *   <li>6 (T-piece): Purple</li>
     *   <li>7 (Z-piece): Red</li>
     *   <li>8 (Garbage): Gray</li>
     *   <li>0/Other: Dark background color</li>
     * </ul>
     *
     * @param brickType The brick type identifier (0-8)
     * @return Color associated with the brick type.
     *         Returns dark background color for unknown/invalid types.
     */
    private Color getBrickColor(int brickType) {
        switch (brickType) {
            case 1:  return Color.CYAN;
            case 2:  return Color.BLUE;
            case 3:  return Color.ORANGE;
            case 4:  return Color.YELLOW;
            case 5:  return Color.GREEN;
            case 6:  return Color.PURPLE;
            case 7:  return Color.RED;
            case 8:  return Color.GRAY; // Garbage block
            case 0:
            default: return Color.rgb(25, 25, 35);
        }
    }

    // ==================== NEXT PIECE PREVIEW ====================

    /**
     * Initializes the next piece preview panel.
     *
     * <p>Creates a 4×4 grid of rectangles for displaying the next brick preview.
     * Each rectangle is 20×20 pixels and initially transparent. The preview
     * shows a centered version of the next brick's shape.</p>
     */
    public void initNextPieceView() {
        if (nextPiecePanel == null) return;
        nextPiecePanel.getChildren().clear();

        previewMatrix = new Rectangle[4][4];

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                Rectangle rect = new Rectangle(20, 20);
                rect.setFill(Color.TRANSPARENT);
                rect.setLayoutX(c * 20);
                rect.setLayoutY(r * 20);
                previewMatrix[r][c] = rect;
                nextPiecePanel.getChildren().add(rect);
            }
        }
    }

    /**
     * Refreshes the next piece preview display.
     *
     * <p>Updates the preview matrix to show the shape of the next brick.
     * Uses {@link NextShapeInfo#fromViewData(ViewData)} to get a centered
     * preview shape that fits nicely in the 4×4 preview area.</p>
     *
     * @param nextBrick The ViewData for the next brick to preview.
     *                  If null or previewMatrix not initialized, returns early.
     */
    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;

        for (Rectangle[] row : previewMatrix) {
            for (Rectangle rect : row) {
                rect.setFill(Color.TRANSPARENT);
            }
        }

        int[][] data = NextShapeInfo.fromViewData(nextBrick).getCenteredPreviewShape();
        for (int r = 0; r < data.length && r < previewMatrix.length; r++) {
            for (int c = 0; c < data[r].length && c < previewMatrix[r].length; c++) {
                if (data[r][c] != 0) {
                    previewMatrix[r][c].setFill(getBrickColor(data[r][c]));
                }
            }
        }
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Sets the input event listener for game control.
     *
     * <p>Registers an InputEventListener to handle game logic events triggered
     * by user input. If the listener is a GameController, also stores it in
     * the gameController field for bidirectional communication.</p>
     *
     * @param listener The InputEventListener to handle game events.
     *                 Typically a GameController instance.
     */
    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
        if (listener instanceof GameController) {
            this.gameController = (GameController) listener;
        }
    }

    /**
     * Handles game over state.
     *
     * <p>Performs the game over sequence including:</p>
     * <ol>
     *   <li>Stops slide timeline</li>
     *   <li>Shows menu and hides game board</li>
     *   <li>Plays game over sound effect</li>
     *   <li>Stops background music</li>
     *   <li>Shows game over panel with "GAME OVER" message</li>
     *   <li>Hides pause overlay</li>
     *   <li>Deactivates boss mode if active</li>
     * </ol>
     */
    public void gameOver() {
        if (slideTimeline != null) slideTimeline.stop();
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        SoundManager.playGameOverSound();
        SoundManager.stopBackgroundMusic();

        // Show game over panel
        if (gameOverPanel != null) {
            gameOverPanel.setMessage("GAME OVER");
            gameOverPanel.setVisible(true);
            gameOverPanel.setManaged(true);
        }

        if (pauseOverlay != null) pauseOverlay.setVisible(false);

        // Clean up boss mode
        deactivateBossMode();
    }

    /**
     * Displays the victory panel.
     *
     * <p>Performs the victory celebration sequence including:</p>
     * <ol>
     *   <li>Stops slide timeline</li>
     *   <li>Starts particle system victory celebration</li>
     *   <li>Plays victory sound sequence</li>
     *   <li>Deactivates boss mode</li>
     *   <li>Shows victory message with final score</li>
     *   <li>Returns to menu after 5-second delay</li>
     *   <li>Stops victory celebration when returning to menu</li>
     * </ol>
     */
    public void showVictoryPanel() {
        if (slideTimeline != null) slideTimeline.stop();

        // Stop particle system and start victory celebration
        if (particleSystem != null) {
            particleSystem.startVictoryCelebration();
        }

        // Play victory sound sequence
        SoundManager.playVictorySequence();

        // Deactivate boss mode if active
        deactivateBossMode();

        // Show victory message using game over panel
        if (gameOverPanel != null) {
            gameOverPanel.setVictoryMode(getCurrentScore());
            gameOverPanel.setVisible(true);
            gameOverPanel.setManaged(true);
        }

        // Show menu after delay
        PauseTransition delay = new PauseTransition(Duration.seconds(5));
        delay.setOnFinished(e -> {
            menuGroup.setVisible(true);
            gameBoard.setVisible(false);

            // Stop victory celebration when returning to menu
            if (particleSystem != null) {
                particleSystem.setBossMode(false);
            }
        });
        delay.play();
    }

    /**
     * Gets the current score from the score label.
     *
     * <p>Parses the text of the score label to retrieve the current game score.
     * Returns 0 if the label is null, has no text, or contains non-numeric text.</p>
     *
     * @return The current game score as an integer, or 0 if unable to parse.
     */
    private int getCurrentScore() {
        try {
            if (scoreLabelInternal != null && scoreLabelInternal.getText() != null) {
                return Integer.parseInt(scoreLabelInternal.getText());
            }
        } catch (NumberFormatException e) {
            System.err.println("Error parsing score: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Updates the text and style of a toggle button based on its selected state.
     *
     * <p>Sets the button text to "ON" or "OFF" and applies appropriate styling:
     * green for ON state, red for OFF state. The styling includes background color,
     * text color, font weight, and border styling.</p>
     *
     * @param button The ToggleButton to update. Must not be null.
     */
    private void updateToggleButtonText(ToggleButton button) {
        if (button.isSelected()) {
            button.setText("ON");
            button.setStyle("-fx-background-color: #00cc00; -fx-text-fill: white; -fx-font-weight: bold; " +
                    "-fx-border-color: #00ff00; -fx-border-width: 1; -fx-border-radius: 3; " +
                    "-fx-background-radius: 3;");
        } else {
            button.setText("OFF");
            button.setStyle("-fx-background-color: #cc0000; -fx-text-fill: white; -fx-font-weight: bold; " +
                    "-fx-border-color: #ff0000; -fx-border-width: 1; -fx-border-radius: 3; " +
                    "-fx-background-radius: 3;");
        }
    }

    /**
     * Updates the sound display to reflect current SoundManager state.
     *
     * <p>Synchronizes all sound toggle button states with the SoundManager's
     * current settings and updates their text and styling accordingly.</p>
     *
     * @see SoundManager
     */
    public void updateSoundDisplay() {
        boolean soundsEnabled = SoundManager.isSoundsEnabled();
        soundToggleButton.setSelected(soundsEnabled);
        musicToggleButton.setSelected(SoundManager.isMusicEnabled());
        soundsToggleButton.setSelected(SoundManager.isSoundEffectsEnabled());

        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    /**
     * Shows a power-up activated notification.
     *
     * <p>Creates a visual notification and plays a sound effect when a power-up
     * is activated. Adds a NotificationPanel to the groupNotification container
     * and plays the level up sound.</p>
     */
    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
        effectsPanel.createPowerUpAnimation(gamePanel, "POWER-UP");
        SoundManager.playSound(SoundManager.SOUND_LEVEL_UP);
    }

    /**
     * Plays the rotation sound effect.
     *
     * <p>Convenience method that delegates to SoundManager.playRotationSound().</p>
     */
    public void playRotationSound() { SoundManager.playRotationSound(); }

    /**
     * Plays the move sound effect.
     *
     * <p>Convenience method that delegates to SoundManager.playMoveSound().</p>
     */
    public void playMoveSound() { SoundManager.playMoveSound(); }

    /**
     * Plays an enhanced level up effect with visual and audio feedback.
     *
     * <p>Creates a more elaborate level up effect than the basic version,
     * including:</p>
     * <ul>
     *   <li>Enhanced level up sound effect</li>
     *   <li>Green flash overlay on game container</li>
     *   <li>"LEVEL UP!" text notification with animation</li>
     * </ul>
     *
     * <p>Used for level changes beyond the initial level 1→2 transition.</p>
     */
    public void playEnhancedLevelUpEffect() {
        SoundManager.playEnhancedLevelUpSound();

        // Add visual flash effect
        if (gameContainer != null) {
            Rectangle levelUpFlash = new Rectangle(300, 600);
            levelUpFlash.setFill(Color.rgb(0, 255, 204, 0.0));
            levelUpFlash.setMouseTransparent(true);

            gameContainer.getChildren().add(levelUpFlash);

            Timeline flashTimeline = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(levelUpFlash.fillProperty(), Color.rgb(0, 255, 204, 0.0))
                    ),
                    new KeyFrame(Duration.millis(100),
                            new KeyValue(levelUpFlash.fillProperty(), Color.rgb(0, 255, 204, 0.5))
                    ),
                    new KeyFrame(Duration.millis(300),
                            new KeyValue(levelUpFlash.fillProperty(), Color.rgb(0, 255, 204, 0.0))
                    )
            );

            flashTimeline.setOnFinished(e -> gameContainer.getChildren().remove(levelUpFlash));
            flashTimeline.play();
        }

        // Show "LEVEL UP" notification
        showLevelUpNotification();
    }

    /**
     * Shows a level up notification with animation.
     *
     * <p>Displays "LEVEL UP!" text with cyan color, scale animation, and fade out.
     * The notification appears near the center of the game container and
     * animates over 800ms.</p>
     */
    private void showLevelUpNotification() {
        Text levelUpText = new Text("LEVEL UP!");
        levelUpText.setFill(Color.web("#00ffcc"));
        levelUpText.setFont(Font.font("Arial Bold", 28));
        levelUpText.setX(80);
        levelUpText.setY(300);

        gameContainer.getChildren().add(levelUpText);

        Timeline notificationTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(levelUpText.opacityProperty(), 0.0),
                        new KeyValue(levelUpText.scaleXProperty(), 0.7),
                        new KeyValue(levelUpText.scaleYProperty(), 0.7)
                ),
                new KeyFrame(Duration.millis(200),
                        new KeyValue(levelUpText.opacityProperty(), 1.0),
                        new KeyValue(levelUpText.scaleXProperty(), 1.1),
                        new KeyValue(levelUpText.scaleYProperty(), 1.1)
                ),
                new KeyFrame(Duration.millis(800),
                        new KeyValue(levelUpText.opacityProperty(), 0.0)
                )
        );

        notificationTimeline.setOnFinished(e -> gameContainer.getChildren().remove(levelUpText));
        notificationTimeline.play();
    }

    /**
     * Shows a quick notification for keyboard shortcuts or game events.
     *
     * <p>Displays temporary text at the bottom of the game container with
     * fade-in and fade-out animation. Useful for showing hints, confirmations,
     * or other brief messages.</p>
     *
     * @param message The message to display
     * @param color The text color for the notification
     * @param durationMs The duration in milliseconds to show the notification
     *                   (includes fade out time)
     */
    private void showQuickNotification(String message, Color color, int durationMs) {
        if (gameContainer == null) return;

        Text notification = new Text(message);
        notification.setFill(color);
        notification.setFont(Font.font("Arial Bold", 18));
        notification.setX(GRID_WIDTH / 2 - (message.length() * 5));
        notification.setY(GRID_HEIGHT - 50);

        gameContainer.getChildren().add(notification);

        Timeline notificationTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(notification.opacityProperty(), 1.0)
                ),
                new KeyFrame(Duration.millis(durationMs),
                        new KeyValue(notification.opacityProperty(), 0.0)
                )
        );

        notificationTimeline.setOnFinished(e -> gameContainer.getChildren().remove(notification));
        notificationTimeline.play();
    }

    /**
     * Plays the level up sound effect.
     *
     * <p>Convenience method that delegates to SoundManager.playLevelUpSound().</p>
     */
    public void playLevelUpSound() { SoundManager.playLevelUpSound(); }

    /**
     * Plays the boss level sound effect.
     *
     * <p>Convenience method that delegates to SoundManager.playBossLevelSound().</p>
     */
    public void playBossLevelSound() {
        SoundManager.playBossLevelSound();
    }

    /**
     * Called when sound settings are changed to update the display.
     *
     * <p>This method should be called externally when sound settings change
     * to ensure the GUI reflects the current state. Delegates to
     * {@link #updateSoundDisplay()}.</p>
     */
    public void onSoundSettingsChanged() {
        updateSoundDisplay();
    }

    /**
     * Cleans up resources when the game ends or application exits.
     *
     * <p>Performs cleanup of visual effects and sound resources:</p>
     * <ol>
     *   <li>Stops particle system if active</li>
     *   <li>Deactivates boss mode visual effects</li>
     *   <li>Cleans up sound resources via SoundManager</li>
     * </ol>
     *
     * <p>Should be called before application exit to ensure proper resource release.</p>
     */
    public void cleanup() {
        if (particleSystem != null) {
            particleSystem.stop();
        }
        deactivateBossMode();
        SoundManager.cleanup();
    }

    /**
     * Public method for GameController to trigger boss level.
     *
     * <p>Provides a public interface for the GameController to activate or
     * deactivate boss mode visual effects. Executes on JavaFX Application Thread.</p>
     *
     * @param level The level number. Level 3 activates boss mode,
     *              any other level deactivates it if active.
     */
    public void setBossLevel(int level) {
        Platform.runLater(() -> {
            if (level == 3 && !isBossLevel) {
                activateBossMode();
            } else if (level != 3 && isBossLevel) {
                deactivateBossMode();
            }
        });
    }

    // ==================== GETTER METHODS ====================

    /**
     * Checks if the game is currently paused.
     *
     * @return {@code true} if the game is paused, {@code false} otherwise
     */
    public boolean isPaused() { return isPause.get(); }

    /**
     * Checks if the game is over (defeat state).
     *
     * @return {@code true} if the game is over, {@code false} otherwise
     */
    public boolean isGameOver() { return isGameOver.get(); }

    /**
     * Checks if the game is in victory state.
     *
     * @return {@code true} if the game is won, {@code false} otherwise
     */
    public boolean isVictory() { return isVictory.get(); }

    /**
     * Gets the current sliding state for movement tracking.
     *
     * @return The current SlidingState object tracking left/right key states
     */
    public InputEventListener.SlidingState getSlidingState() { return slidingState; }

    /**
     * Gets the width of a single grid cell in pixels.
     *
     * @return The calculated cell width based on grid dimensions
     */
    public double getCellWidth() { return cellWidth; }

    /**
     * Gets the height of a single grid cell in pixels.
     *
     * @return The calculated cell height based on grid dimensions
     */
    public double getCellHeight() { return cellHeight; }

    /**
     * Gets the current visible board matrix.
     *
     * <p>Returns a reference to the internal game state matrix.
     * Note: This returns the actual internal array, not a copy.
     * Callers should not modify the returned array.</p>
     *
     * @return The current 20×10 game state matrix (0 = empty, >0 = brick type)
     */
    public int[][] getCurrentVisibleBoardMatrix() { return gameStateMatrix; }

    /**
     * Gets the current brick's view data.
     *
     * @return ViewData for the currently falling brick, or null if no brick is active
     */
    public ViewData getCurrentBrick() { return currentBrick; }

    /**
     * Gets the next brick's view data.
     *
     * @return ViewData for the next brick to appear, or null if not available
     */
    public ViewData getNextBrick() { return nextBrick; }

    /**
     * Gets the number of grid rows.
     *
     * @return The fixed number of visible rows in the game grid (20)
     */
    public int getGridRows() { return GRID_ROWS; }

    /**
     * Gets the number of grid columns.
     *
     * @return The fixed number of columns in the game grid (10)
     */
    public int getGridCols() { return GRID_COLS; }

    /**
     * Checks if line clear animation is currently playing.
     *
     * @return {@code true} if line clear animation is active, {@code false} otherwise
     */
    public boolean isAnimatingLineClear() { return isAnimatingLineClear; }

    /**
     * Checks if boss level is currently active.
     *
     * @return {@code true} if boss level (level 3) visual effects are active,
     *         {@code false} otherwise
     */
    public boolean isBossLevel() { return isBossLevel; }

    /**
     * Play line clear animation - compatibility method for GameController.
     *
     * <p>Provides a public interface for the GameController to trigger line clear
     * animations. Delegates to {@link #playSimpleLineClearAnimation(ClearRow, Runnable)}.</p>
     *
     * @param clearRow The ClearRow data containing line clearing information
     * @param onComplete Callback to execute after animation completes
     */
    public void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        playSimpleLineClearAnimation(clearRow, onComplete);
    }
}