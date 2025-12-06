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
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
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
 * Controller class for managing the game's GUI components and user interactions.
 * Implements JavaFX Initializable to handle scene initialization.
 */
public class GuiController implements Initializable {

    /**
     * Constructs a new GuiController instance.
     * This constructor is called by the JavaFX framework when loading the FXML file.
     */
    public GuiController() {
        // Default constructor
    }

    // FXML injected elements
    @FXML private Pane gamePanel;
    @FXML private Pane brickPanel;
    @FXML private Pane ghostPanel;
    @FXML private Pane nextPiecePanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private Group gameBoard;
    @FXML private Pane gameContainer;
    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;
    @FXML private Label levelLabelInternal;
    @FXML private Label scoreLabelInternal;
    @FXML private Label linesLabel;
    @FXML private VBox soundPanel;
    @FXML private ToggleButton soundToggleButton;
    @FXML private ToggleButton musicToggleButton;
    @FXML private ToggleButton soundsToggleButton;
    @FXML private Pane particleContainer;

    // Display matrices for different layers
    private Rectangle[][] backgroundMatrix;
    private Rectangle[][] foregroundMatrix;
    private Rectangle[][] ghostMatrix;
    private Rectangle[][] previewMatrix;

    // Game state and controllers
    private InputEventListener eventListener;
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);
    private final BooleanProperty isVictory = new SimpleBooleanProperty(false);

    // Grid constants
    private static final double GRID_WIDTH = 300.0;
    private static final double GRID_HEIGHT = 600.0;
    private static final int GRID_ROWS = 20;
    private static final int GRID_COLS = 10;
    private double cellWidth;
    private double cellHeight;

    // UI elements
    private Group pauseOverlay;
    private InputEventListener.SlidingState slidingState;
    private Timeline slideTimeline;
    private Timeline bossPulseTimeline;  // Added for boss mode animation

    // Game state
    private int[][] gameStateMatrix;
    private NotificationPanel effectsPanel;
    private ViewData currentBrick;
    private ViewData nextBrick;

    // Animation state
    private boolean isAnimatingLineClear = false;
    private List<Integer> pendingClearedRows = new ArrayList<>();

    // Special effects
    private ParticleSystem particleSystem;
    private boolean isBossLevel = false;
    private GameController gameController;

    /**
     * Initializes the GUI controller after FXML loading.
     * Sets up all UI components, input handling, animations, and sound systems.
     *
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadCustomFonts();
        validateFxmlElements();
        effectsPanel = new NotificationPanel("");
        slidingState = InputEventListener.createDefaultSlidingState();
        setupInputHandling();
        pauseOverlay = createPauseOverlay();  // Enhanced pause overlay (Version 2)
        initializeSlideTimeline();
        setupMenuButtons();
        setupSoundToggleButtons();
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);

        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        SoundManager.initializeSoundSystem();
        updateSoundDisplay();

        initParticleSystem();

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
     * Sets the game controller reference for bidirectional property binding.
     *
     * @param gameController The GameController instance managing game logic
     */
    public void setGameController(GameController gameController) {
        this.gameController = gameController;
        if (gameController != null) {
            isPause.bindBidirectional(gameController.isPauseProperty());
            isGameOver.bindBidirectional(gameController.isGameOverProperty());
            isVictory.bindBidirectional(gameController.isGameWonProperty());
        }
    }

    /**
     * Loads custom fonts for the game interface.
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
     * Initializes the slide timeline for continuous movement when keys are held.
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
     * Sets up menu button actions and styling.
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
     * Sets up sound toggle buttons with current sound settings.
     */
    private void setupSoundToggleButtons() {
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
     * Refocuses the game panel to ensure keyboard input works properly.
     */
    private void refocusGamePanel() {
        if (gameBoard.isVisible() && !isPause.get() && !isGameOver.get()
                && !isVictory.get() && !isAnimatingLineClear) {
            Platform.runLater(() -> gamePanel.requestFocus());
        }
    }

    /**
     * Creates a dramatic semi-transparent pause overlay with red theme.
     *
     * @return Group containing the pause overlay elements
     */
    private Group createPauseOverlay() {
        Group overlay = new Group();

        // Very dark background with red tint
        Rectangle bg = new Rectangle(300, 600);
        bg.setFill(Color.rgb(10, 0, 5, 0.9)); // Dark with red tint

        // Red accent line at top
        Rectangle topLine = new Rectangle(300, 4);
        topLine.setFill(Color.web("#ff0044"));
        topLine.setY(0);

        // Red accent line at bottom
        Rectangle bottomLine = new Rectangle(300, 4);
        bottomLine.setFill(Color.web("#ff0044"));
        bottomLine.setY(596);

        // Main PAUSED text - RED with gradient effect
        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.web("#ff0044")); // Bright red
        pauseText.setFont(Font.font("Arial Black", 60));
        pauseText.setX(20);
        pauseText.setY(270);

        // Red glow effect (subtle)
        javafx.scene.effect.DropShadow redGlow = new javafx.scene.effect.DropShadow();
        redGlow.setColor(Color.web("#ff0044"));
        redGlow.setRadius(10);
        redGlow.setSpread(0.1);
        pauseText.setEffect(redGlow);

        // Divider line
        Rectangle divider = new Rectangle(200, 2);
        divider.setFill(Color.rgb(255, 0, 68, 0.5));
        divider.setX(50);
        divider.setY(290);

        // Resume instruction - White with red underline effect
        Text hintText = new Text("Press  P  to Resume");
        hintText.setFill(Color.WHITE);
        hintText.setFont(Font.font("Arial Bold", 22));
        hintText.setX(45);
        hintText.setY(335);

        // Additional controls
        Text controlsText = new Text("N - New Game  |  ESC - Quit");
        controlsText.setFill(Color.rgb(200, 200, 200));
        controlsText.setFont(Font.font("Arial", 16));
        controlsText.setX(38);
        controlsText.setY(370);

        overlay.getChildren().addAll(bg, topLine, bottomLine, pauseText, divider, hintText, controlsText);
        overlay.setVisible(false);
        overlay.setMouseTransparent(true);

        gameContainer.getChildren().add(overlay);
        return overlay;
    }

    /**
     * Initializes the particle system for visual effects.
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
     * Sets up a listener for level changes to trigger visual effects.
     */
    private void setupLevelChangeListener() {
        if (levelLabelInternal != null) {
            levelLabelInternal.textProperty().addListener((obs, oldVal, newVal) -> {
                try {
                    int newLevel = Integer.parseInt(newVal);
                    int oldLevel = oldVal.isEmpty() ? 1 : Integer.parseInt(oldVal);

                    if (newLevel != oldLevel) {
                        if (newLevel == 2 && oldLevel == 1) {
                            playLevelUpFadeTransition();
                            showLevelText("LEVEL 2");
                        }

                        boolean shouldBeBossLevel = (newLevel == 3);

                        if (shouldBeBossLevel && !isBossLevel) {
                            activateBossMode();
                        } else if (!shouldBeBossLevel && isBossLevel) {
                            deactivateBossMode();
                        }

                        if (!oldVal.isEmpty() && !oldVal.equals("1")) {
                            playEnhancedLevelUpEffect();
                        }
                    }
                } catch (NumberFormatException ignored) {}
            });
        }
    }

    /**
     * Plays a fade transition effect when reaching level 2.
     */
    public void playLevelUpFadeTransition() {
        Platform.runLater(() -> {
            Pane rootPane = gameContainer;

            FadeTransition ft = new FadeTransition(Duration.millis(1200), rootPane);
            ft.setFromValue(0.3);
            ft.setToValue(1.0);
            ft.setCycleCount(1);

            ft.setOnFinished(e -> {
                System.out.println("✓ Level 2 fade transition completed");
            });

            ft.play();

            SoundManager.playLevelUpSound();
        });
    }

    /**
     * Displays level text with animation.
     *
     * @param text The level text to display (e.g., "LEVEL 2")
     */
    public void showLevelText(String text) {
        Platform.runLater(() -> {
            Label lbl = new Label(text);
            lbl.setStyle("-fx-font-size: 40px; -fx-text-fill: yellow; -fx-font-weight: bold; " +
                    "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 10, 0.5, 0, 2);");
            lbl.setOpacity(0);

            gameContainer.getChildren().add(lbl);

            lbl.setLayoutX(gameContainer.getWidth() / 2 - 80);
            lbl.setLayoutY(100);

            FadeTransition ft = new FadeTransition(Duration.millis(1500), lbl);
            ft.setFromValue(0);
            ft.setToValue(1);
            ft.setAutoReverse(true);
            ft.setCycleCount(2);
            ft.setOnFinished(e -> gameContainer.getChildren().remove(lbl));
            ft.play();
        });
    }

    /**
     * Checks boss level status from game controller and updates visual state.
     */
    public void checkBossLevelFromGameController() {
        if (gameController != null && gameController.isBossMode() && !isBossLevel) {
            activateBossMode();
        } else if (gameController != null && !gameController.isBossMode() && isBossLevel) {
            deactivateBossMode();
        }
    }

    /**
     * Activates boss mode visual effects and styling.
     */
    private void activateBossMode() {
        System.out.println("🔥 BOSS LEVEL ACTIVATED! (Level 3)");
        isBossLevel = true;

        if (gameBoard != null) {
            gameBoard.getStyleClass().add("boss-level");

            // Create pulsing glow animation
            bossPulseTimeline = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(gameBoard.opacityProperty(), 1.0)
                    ),
                    new KeyFrame(Duration.millis(500),
                            new KeyValue(gameBoard.opacityProperty(), 0.85)
                    ),
                    new KeyFrame(Duration.millis(1000),
                            new KeyValue(gameBoard.opacityProperty(), 1.0)
                    )
            );
            bossPulseTimeline.setCycleCount(Timeline.INDEFINITE);
            bossPulseTimeline.play();

            System.out.println("✓ Boss mode border pulse animation started");
        }

        if (gameContainer != null) {
            gameContainer.getStyleClass().add("boss-mode");
        }

        if (particleSystem != null) {
            particleSystem.setBossMode(true);
        }

        playBossLevelTransition();
        playBossLevelSound();
    }

    /**
     * Deactivates boss mode visual effects and styling.
     */
    private void deactivateBossMode() {
        System.out.println("✓ Boss level completed");
        isBossLevel = false;

        if (gameBoard != null) {
            gameBoard.getStyleClass().remove("boss-level");
            gameBoard.setOpacity(1.0); // Reset opacity
        }

        if (gameContainer != null) {
            gameContainer.getStyleClass().remove("boss-mode");
        }

        if (particleSystem != null) {
            particleSystem.setBossMode(false);
        }

        // Stop pulse animation
        if (bossPulseTimeline != null) {
            bossPulseTimeline.stop();
            bossPulseTimeline = null;
        }
    }

    /**
     * Plays a red flash transition when entering boss level.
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
     * Shows a "BOSS LEVEL" notification with animation.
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

    /**
     * Binds the level label to a property for automatic updates.
     *
     * @param levelProperty The IntegerProperty containing current level
     */
    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabelInternal != null && levelProperty != null)
            levelLabelInternal.textProperty().bind(levelProperty.asString());
    }

    /**
     * Binds the lines label to a property for automatic updates.
     *
     * @param linesProperty The IntegerProperty containing lines cleared
     */
    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null)
            linesLabel.textProperty().bind(linesProperty.asString());
    }

    /**
     * Binds the score label to a property for automatic updates.
     *
     * @param scoreProperty The IntegerProperty containing current score
     */
    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabelInternal != null && scoreProperty != null)
            scoreLabelInternal.textProperty().bind(scoreProperty.asString());
    }

    /**
     * Handles key pressed events from JavaFX input system.
     *
     * @param e The JavaFX key event
     */
    private void handleKeyPressed(KeyEvent e) {
        // P key ALWAYS works (highest priority)
        if (e.getCode() == KeyCode.P) {
            if (!isGameOver.get() && !isVictory.get() && !isAnimatingLineClear) {
                togglePause();
                e.consume();
                return; // Exit early
            }
        }

        // Other keys only work when not paused
        if (eventListener != null && !isAnimatingLineClear && !isVictory.get()) {
            eventListener.handleKeyPressed(e, isPause.get(), isGameOver.get(), this);
        }

        switch (e.getCode()) {
            case KeyCode.N:
                if (gameBoard.isVisible()) {
                    startGame();
                    e.consume();
                }
                break;
            case KeyCode.ESCAPE:
                quitGame();
                e.consume();
                break;
        }
    }

    /**
     * Handles key released events from JavaFX input system.
     *
     * @param e The JavaFX key event
     */
    private void handleKeyReleased(KeyEvent e) {
        if (eventListener != null && !isVictory.get()) {
            eventListener.handleKeyReleased(e, slidingState);
        }
    }

    /**
     * Handles continuous sliding movement based on current sliding state.
     */
    private void handleSliding() {
        if (eventListener != null && !isAnimatingLineClear && !isVictory.get()) {
            eventListener.handleSlidingMovement(slidingState, isPause.get(), isGameOver.get(), this);
        }
    }

    /**
     * Toggles pause state and updates UI elements accordingly.
     */
    public void togglePause() {
        if (isGameOver.get() || isAnimatingLineClear || isVictory.get()) return;

        if (isPause.get()) {
            // RESUME GAME
            isPause.set(false);
            if (slideTimeline != null) slideTimeline.play();
            if (particleSystem != null) particleSystem.resume();
            pauseOverlay.setVisible(false);
            SoundManager.resumeBackgroundMusic();
            refocusGamePanel();
            System.out.println("✓ Game RESUMED");
        } else {
            // PAUSE GAME
            isPause.set(true);
            if (slideTimeline != null) slideTimeline.pause();
            if (particleSystem != null) particleSystem.pause();
            pauseOverlay.setVisible(true);
            pauseOverlay.toFront(); // Ensure overlay is on top
            SoundManager.pauseBackgroundMusic();
            System.out.println("⏸ Game PAUSED (Press P to resume)");
        }
    }

    /**
     * Starts a new game from the GUI perspective.
     */
    private void startGame() {
        System.out.println("=== GUI STARTING NEW GAME (N key pressed) ===");
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isAnimatingLineClear = false;
        pendingClearedRows.clear();

        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        refocusGamePanel();

        if (particleSystem != null) {
            particleSystem.resume();
        }

        isBossLevel = false;
        deactivateBossMode();

        showQuickNotification("NEW GAME STARTED!", Color.CYAN, 1500);
    }

    /**
     * Resumes a paused game.
     */
    private void resumeGame() {
        if (isGameOver.get() || isVictory.get()) return;

        // Hide menu and show game board
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        // Unpause if game was paused
        if (isPause.get()) {
            togglePause();
        }

        // Ensure game panel has focus
        refocusGamePanel();

        System.out.println("✓ Game RESUMED from menu");
    }

    /**
     * Quits the game application.
     */
    private void quitGame() {
        cleanup();
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    /**
     * Starts a new game (public interface method).
     */
    public void newGame() {
        if (slideTimeline != null) slideTimeline.stop();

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

        deactivateBossMode();
    }

    /**
     * Initializes the game view with board matrix and brick data.
     *
     * @param boardMatrix The initial board state matrix
     * @param brick The current brick view data
     * @param nextBrick The next brick preview data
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
     * Initializes the background grid with empty cells.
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
     * Initializes the foreground panel for the current brick.
     *
     * @param brick The current brick view data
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
     * @param brick The current brick view data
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
     * Creates a transparent rectangle for use in brick layers.
     *
     * @return A transparent Rectangle instance
     */
    private Rectangle createTransparentRectangle() {
        Rectangle rect = new Rectangle(cellWidth, cellHeight);
        rect.setFill(Color.TRANSPARENT);
        rect.setStroke(Color.TRANSPARENT);
        rect.setVisible(false);
        return rect;
    }

    /**
     * Enforces proper z-ordering of game layers (background, ghost, brick).
     */
    private void enforceLayerOrder() {
        gamePanel.setViewOrder(1000);
        ghostPanel.setViewOrder(500);
        brickPanel.setViewOrder(0);
    }

    /**
     * Updates the internal game state matrix.
     *
     * @param boardMatrix The new board state matrix
     */
    public void updateGameState(int[][] boardMatrix) {
        if (boardMatrix == null) {
            System.err.println("❌ Cannot update game state: boardMatrix is null");
            return;
        }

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

    /**
     * Handles the result of a down movement from the game controller.
     *
     * @param data DownData containing updated game state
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

                checkBossLevelFromGameController();
            } catch (Exception e) {
                System.err.println("❌ Error in handleDownResult: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Handles a locked brick (when it can't move down further).
     *
     * @param data DownData containing the locked brick state
     */
    private void handleLockedBrick(DownData data) {
        Platform.runLater(() -> {
            try {
                if (data.getBoardMatrix() != null) {
                    updateGameState(data.getBoardMatrix());
                    refreshBackground();
                }

                clearForeground();
                clearGhost();
                SoundManager.playLandingSound();

                handleRowClearing(data);
            } catch (Exception e) {
                System.err.println("❌ Error in handleLockedBrick: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Handles a moving brick (still in motion).
     *
     * @param data DownData containing the moving brick state
     */
    private void handleMovingBrick(DownData data) {
        Platform.runLater(() -> {
            try {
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
     * Refreshes the background grid based on current game state.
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
     * Updates the appearance of a single cell based on its value.
     *
     * @param rect The Rectangle to update
     * @param cellValue The cell value (0=empty, 1-7=brick types)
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
     * @param brick The ViewData containing brick information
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
     * Refreshes the ghost brick display showing where the brick will land.
     *
     * @param brick The ViewData containing brick information
     */
    private void refreshGhost(ViewData brick) {
        if (brick == null || ghostMatrix == null) {
            return;
        }

        int[][] shape = brick.getShape();
        if (shape == null) return;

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
                            ghostRect.setFill(baseColor.deriveColor(0, 1, 1, 0.2));
                            ghostRect.setStroke(baseColor.deriveColor(0, 1, 0.8, 0.5));
                            ghostRect.setStrokeWidth(1.5);
                            ghostRect.setVisible(true);
                        } else {
                            ghostRect.setVisible(false);
                        }
                    }
                }
            }
        }

        ghostPanel.toFront();
        ghostPanel.setVisible(true);
    }

    /**
     * Clears the foreground brick display.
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
     * Clears the ghost brick display.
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

    /**
     * Handles row clearing animation and updates.
     *
     * @param data DownData containing clearing information
     */
    private void handleRowClearing(DownData data) {
        ClearRow clearRow = data.getClearRow();
        if (clearRow != null && clearRow.getLinesRemoved() > 0) {
            SoundManager.playLineClearSound();

            pendingClearedRows = new ArrayList<>(clearRow.getClearedRows());

            if (clearRow.getNewMatrix() != null) {
                updateGameState(clearRow.getNewMatrix());
                refreshBackground();
            }

            playSimpleLineClearAnimation(clearRow, () -> {
                pendingClearedRows.clear();
                spawnNextBrick();
            });
        } else {
            spawnNextBrick();
        }
    }

    /**
     * Plays a simple line clear animation.
     *
     * @param clearRow ClearRow object containing animation data
     * @param onComplete Callback executed after animation completes
     */
    private void playSimpleLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            if (onComplete != null) onComplete.run();
            return;
        }

        isAnimatingLineClear = true;
        List<Integer> clearedRows = clearRow.getClearedRows();

        playQuickFlashEffect(clearedRows);
        showLineClearNotification(clearRow.getLinesRemoved());

        PauseTransition delay = new PauseTransition(Duration.millis(400));
        delay.setOnFinished(e -> {
            isAnimatingLineClear = false;
            if (onComplete != null) onComplete.run();
        });
        delay.play();
    }

    /**
     * Plays a quick white flash effect on cleared rows.
     *
     * @param clearedRows List of row indices to flash
     */
    private void playQuickFlashEffect(List<Integer> clearedRows) {
        if (clearedRows.isEmpty() || backgroundMatrix == null) return;

        for (int row : clearedRows) {
            if (row >= 0 && row < GRID_ROWS) {
                for (int col = 0; col < GRID_COLS; col++) {
                    if (backgroundMatrix[row][col] != null) {
                        backgroundMatrix[row][col].setFill(Color.WHITE);
                    }
                }
            }
        }

        PauseTransition restoreDelay = new PauseTransition(Duration.millis(200));
        restoreDelay.setOnFinished(e -> {
            for (int row : clearedRows) {
                if (row >= 0 && row < GRID_ROWS) {
                    for (int col = 0; col < GRID_COLS; col++) {
                        if (backgroundMatrix[row][col] != null) {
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
     * Shows a line clear notification with appropriate text and color.
     *
     * @param linesCleared Number of lines cleared (1-4)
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

        notification.setX(GRID_WIDTH / 2 - (message.length() * 7));
        notification.setY(GRID_HEIGHT / 2 + 30);

        gameContainer.getChildren().add(notification);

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
     * Spawns the next brick by requesting it from the event listener.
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

    /**
     * Refreshes the brick display (alias for refreshForeground).
     *
     * @param brick The ViewData containing brick information
     */
    public void refreshBrick(ViewData brick) {
        refreshForeground(brick);
    }

    /**
     * Refreshes the game background from a board matrix.
     *
     * @param boardMatrix The new board state matrix
     */
    public void refreshGameBackground(int[][] boardMatrix) {
        if (boardMatrix != null) {
            updateGameState(boardMatrix);
            refreshBackground();
        }
    }

    /**
     * Updates the board matrix and refreshes the display.
     *
     * @param boardMatrix The new board state matrix
     */
    public void updateBoardMatrix(int[][] boardMatrix) {
        updateGameState(boardMatrix);
        refreshBackground();
    }

    /**
     * Gets the color associated with a brick type.
     *
     * @param brickType The brick type identifier (1-7)
     * @return Color for the specified brick type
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
            case 8:  return Color.GRAY;
            case 0:
            default: return Color.rgb(25, 25, 35);
        }
    }

    /**
     * Initializes the next piece preview panel.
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
     * @param nextBrick The ViewData for the next brick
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

    /**
     * Sets the event listener for input handling.
     *
     * @param listener The InputEventListener to receive input events
     */
    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
        if (listener instanceof GameController) {
            this.gameController = (GameController) listener;
        }
    }

    /**
     * Displays game over screen and transitions to menu.
     */
    public void gameOver() {
        if (slideTimeline != null) slideTimeline.stop();
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        SoundManager.playGameOverSound();
        SoundManager.stopBackgroundMusic();

        if (gameOverPanel != null) {
            gameOverPanel.setMessage("GAME OVER");
            gameOverPanel.setVisible(true);
            gameOverPanel.setManaged(true);
        }

        if (pauseOverlay != null) pauseOverlay.setVisible(false);

        deactivateBossMode();
    }

    /**
     * Displays victory panel with celebration effects.
     */
    public void showVictoryPanel() {
        if (slideTimeline != null) slideTimeline.stop();

        if (particleSystem != null) {
            particleSystem.startVictoryCelebration();
        }

        SoundManager.playVictorySequence();

        deactivateBossMode();

        if (gameOverPanel != null) {
            gameOverPanel.setVictoryMode(getCurrentScore());
            gameOverPanel.setVisible(true);
            gameOverPanel.setManaged(true);
        }

        PauseTransition delay = new PauseTransition(Duration.seconds(5));
        delay.setOnFinished(e -> {
            menuGroup.setVisible(true);
            gameBoard.setVisible(false);

            if (particleSystem != null) {
                particleSystem.setBossMode(false);
            }
        });
        delay.play();
    }

    /**
     * Gets the current score from the score label.
     *
     * @return Current score as integer, or 0 if error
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
     * Updates toggle button text and styling based on selection state.
     *
     * @param button The ToggleButton to update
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
     * Updates the sound display to reflect current sound settings.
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
     * Shows a power-up activated notification with animation.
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
     */
    public void playRotationSound() { SoundManager.playRotationSound(); }

    /**
     * Plays the move sound effect.
     */
    public void playMoveSound() { SoundManager.playMoveSound(); }

    /**
     * Plays an enhanced level-up effect with visual and audio feedback.
     */
    public void playEnhancedLevelUpEffect() {
        SoundManager.playEnhancedLevelUpSound();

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

        showLevelUpNotification();
    }

    /**
     * Shows a level-up notification with animation.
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
     * Shows a quick notification message with specified color and duration.
     *
     * @param message The message to display
     * @param color The text color
     * @param durationMs Duration in milliseconds to display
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
     * Plays the level-up sound effect.
     */
    public void playLevelUpSound() { SoundManager.playLevelUpSound(); }

    /**
     * Plays the boss level sound effect.
     */
    public void playBossLevelSound() {
        SoundManager.playBossLevelSound();
    }

    /**
     * Called when sound settings change to update the display.
     */
    public void onSoundSettingsChanged() {
        updateSoundDisplay();
    }

    /**
     * Cleans up resources (particle system, sound system, etc.).
     */
    public void cleanup() {
        if (particleSystem != null) {
            particleSystem.stop();
        }
        deactivateBossMode();
        SoundManager.cleanup();
    }

    /**
     * Sets boss level mode based on level number.
     *
     * @param level The level number (3 activates boss mode)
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

    // Getters for game state properties

    /**
     * Checks if the game is currently paused.
     *
     * @return True if game is paused, false otherwise
     */
    public boolean isPaused() { return isPause.get(); }

    /**
     * Checks if the game is over.
     *
     * @return True if game is over, false otherwise
     */
    public boolean isGameOver() { return isGameOver.get(); }

    /**
     * Checks if the game is in victory state.
     *
     * @return True if game is won/victory state, false otherwise
     */
    public boolean isVictory() { return isVictory.get(); }

    /**
     * Gets the current sliding state for movement.
     *
     * @return Current sliding state for movement
     */
    public InputEventListener.SlidingState getSlidingState() { return slidingState; }

    /**
     * Gets the width of each cell in pixels.
     *
     * @return Width of each cell in pixels
     */
    public double getCellWidth() { return cellWidth; }

    /**
     * Gets the height of each cell in pixels.
     *
     * @return Height of each cell in pixels
     */
    public double getCellHeight() { return cellHeight; }

    /**
     * Gets the current visible board matrix.
     *
     * @return Current visible board matrix
     */
    public int[][] getCurrentVisibleBoardMatrix() { return gameStateMatrix; }

    /**
     * Gets the current brick view data.
     *
     * @return Current brick view data
     */
    public ViewData getCurrentBrick() { return currentBrick; }

    /**
     * Gets the next brick preview data.
     *
     * @return Next brick preview data
     */
    public ViewData getNextBrick() { return nextBrick; }

    /**
     * Gets the number of grid rows.
     *
     * @return Number of grid rows
     */
    public int getGridRows() { return GRID_ROWS; }

    /**
     * Gets the number of grid columns.
     *
     * @return Number of grid columns
     */
    public int getGridCols() { return GRID_COLS; }

    /**
     * Checks if line clear animation is playing.
     *
     * @return True if line clear animation is playing
     */
    public boolean isAnimatingLineClear() { return isAnimatingLineClear; }

    /**
     * Checks if boss level mode is active.
     *
     * @return True if boss level mode is active
     */
    public boolean isBossLevel() { return isBossLevel; }

    /**
     * Plays line clear animation (public interface for GameController).
     *
     * @param clearRow ClearRow object containing animation data
     * @param onComplete Callback executed after animation completes
     */
    public void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        playSimpleLineClearAnimation(clearRow, onComplete);
    }
}