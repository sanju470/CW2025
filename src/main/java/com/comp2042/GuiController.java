package com.comp2042;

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
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

/**
 * GuiController - Enhanced with particle system and boss level effects
 */
public class GuiController implements Initializable {

    // FXML injections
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
    @FXML private Pane particleContainer; // NEW: Particle system container

    // Rendering components
    private Rectangle[][] backgroundMatrix;
    private Rectangle[][] foregroundMatrix;
    private Rectangle[][] ghostMatrix;
    private Rectangle[][] previewMatrix;

    private InputEventListener eventListener;
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    // Grid dimensions
    private static final double GRID_WIDTH = 300.0;
    private static final double GRID_HEIGHT = 600.0;
    private static final int GRID_ROWS = 20;
    private static final int GRID_COLS = 10;

    private double cellWidth;
    private double cellHeight;

    private Group pauseOverlay;
    private InputEventListener.SlidingState slidingState;
    private Timeline slideTimeline;

    private int[][] gameStateMatrix;
    private NotificationPanel effectsPanel;

    private ViewData currentBrick;
    private ViewData nextBrick;

    // Animation control
    private boolean isAnimatingLineClear = false;
    private List<Integer> pendingClearedRows = new ArrayList<>();

    // NEW: Particle system and boss level fields
    private ParticleSystem particleSystem;
    private int currentLevel = 1;
    private boolean isBossLevel = false;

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

        // FIX: Hide game over panel on initialization
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        SoundManager.setSoundsEnabled(true);
        SoundManager.setMusicVolume(0.5);
        SoundManager.setSoundVolume(0.7);
        updateSoundDisplay();

        // NEW: Initialize particle system
        initParticleSystem();

        // NEW: Setup level change listener
        setupLevelChangeListener();

        System.out.println("=== GUI CONTROLLER INITIALIZED WITH ENHANCEMENTS ===");
    }

    private void loadCustomFonts() {
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
            URL orbitronUrl = getClass().getResource("/fonts/Orbitron-Bold.ttf");
            if (orbitronUrl != null) Font.loadFont(orbitronUrl.toExternalForm(), 26);
        } catch (Exception ignored) {}
    }

    private void validateFxmlElements() {
        Objects.requireNonNull(gamePanel, "gamePanel not injected");
        Objects.requireNonNull(brickPanel, "brickPanel not injected");
        Objects.requireNonNull(ghostPanel, "ghostPanel not injected");
        Objects.requireNonNull(nextPiecePanel, "nextPiecePanel not injected");
        Objects.requireNonNull(groupNotification, "groupNotification not injected");
        Objects.requireNonNull(menuGroup, "menuGroup not injected");
        Objects.requireNonNull(gameContainer, "gameContainer not injected");

        // FIX: Check gameOverPanel but don't require it to avoid crash
        if (gameOverPanel == null) {
            System.out.println("⚠ GameOverPanel not injected - game over messages may not show");
        }
    }

    private void setupInputHandling() {
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);

        gamePanel.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && gameBoard.isVisible() && !isPause.get() && !isGameOver.get() && !isAnimatingLineClear) {
                Platform.runLater(() -> gamePanel.requestFocus());
            }
        });
        gamePanel.requestFocus();
    }

    private void initializeSlideTimeline() {
        slideTimeline = new Timeline(new KeyFrame(
                Duration.millis(InputEventListener.SLIDE_TIMELINE_INTERVAL),
                _unused -> handleSliding()
        ));
        slideTimeline.setCycleCount(Timeline.INDEFINITE);
        slideTimeline.play();
    }

    private void setupMenuButtons() {
        startButton.setOnAction(_e -> startGame());
        resumeButton.setOnAction(_e -> resumeGame());
        quitButton.setOnAction(_e -> quitGame());

        startButton.setFocusTraversable(false);
        resumeButton.setFocusTraversable(false);
        quitButton.setFocusTraversable(false);
    }

    private void setupSoundToggleButtons() {
        soundToggleButton.setSelected(SoundManager.isSoundsEnabled());
        musicToggleButton.setSelected(SoundManager.getCurrentMusicVolume() > 0);
        soundsToggleButton.setSelected(SoundManager.getCurrentSoundVolume() > 0);

        soundToggleButton.setFocusTraversable(false);
        musicToggleButton.setFocusTraversable(false);
        soundsToggleButton.setFocusTraversable(false);

        soundToggleButton.setOnAction(_e -> {
            toggleMasterSound();
            refocusGamePanel();
        });
        musicToggleButton.setOnAction(_e -> {
            toggleMusic();
            refocusGamePanel();
        });
        soundsToggleButton.setOnAction(_e -> {
            toggleSoundEffects();
            refocusGamePanel();
        });

        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    private void refocusGamePanel() {
        if (gameBoard.isVisible() && !isPause.get() && !isGameOver.get() && !isAnimatingLineClear) {
            Platform.runLater(() -> gamePanel.requestFocus());
        }
    }

    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle(300, 600);
        bg.setFill(Color.rgb(0,0,0,0.5));
        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana", 48));
        pauseText.setX(60);
        pauseText.setY(300);
        overlay.getChildren().addAll(bg, pauseText);
        overlay.setVisible(false);
        overlay.setMouseTransparent(true);
        gameContainer.getChildren().add(overlay);
        return overlay;
    }

    /**
     * NEW: Initialize the particle system for floating stars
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
     * NEW: Setup listener for level changes to trigger boss mode
     */
    private void setupLevelChangeListener() {
        if (levelLabelInternal != null) {
            levelLabelInternal.textProperty().addListener((obs, oldVal, newVal) -> {
                try {
                    int newLevel = Integer.parseInt(newVal);
                    if (newLevel != currentLevel) {
                        currentLevel = newLevel;
                        checkBossLevel(newLevel);
                    }
                } catch (NumberFormatException ignored) {}
            });
        }
    }

    /**
     * NEW: Check if current level is a boss level (every 3rd level)
     * and update UI accordingly
     */
    private void checkBossLevel(int level) {
        boolean shouldBeBossLevel = (level > 0 && level % 3 == 0);

        if (shouldBeBossLevel && !isBossLevel) {
            // Entering boss level
            activateBossMode();
        } else if (!shouldBeBossLevel && isBossLevel) {
            // Exiting boss level
            deactivateBossMode();
        }
    }

    /**
     * NEW: Activate boss level visual effects
     */
    private void activateBossMode() {
        System.out.println("🔥 BOSS LEVEL ACTIVATED!");
        isBossLevel = true;

        // Add boss level style class
        if (gameBoard != null) {
            gameBoard.getStyleClass().add("boss-level");
        }

        // Add boss mode to game container
        if (gameContainer != null) {
            gameContainer.getStyleClass().add("boss-mode");
        }

        // Play boss level transition animation
        playBossLevelTransition();

        // Play boss level sound
        SoundManager.playBossLevelSound();
    }

    /**
     * NEW: Deactivate boss level visual effects
     */
    private void deactivateBossMode() {
        System.out.println("✓ Boss level completed");
        isBossLevel = false;

        // Remove boss level style class
        if (gameBoard != null) {
            gameBoard.getStyleClass().remove("boss-level");
        }

        // Remove boss mode from game container
        if (gameContainer != null) {
            gameContainer.getStyleClass().remove("boss-mode");
        }
    }

    /**
     * NEW: Play boss level transition animation (screen flash)
     */
    private void playBossLevelTransition() {
        if (gameContainer == null) return;

        // Create flash effect
        Rectangle flashOverlay = new Rectangle(300, 600);
        flashOverlay.setFill(Color.rgb(255, 0, 68, 0.0));
        flashOverlay.setMouseTransparent(true);

        gameContainer.getChildren().add(flashOverlay);

        // Animate flash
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
     * NEW: Show "BOSS LEVEL" notification
     */
    private void showBossLevelNotification() {
        Text bossText = new Text("⚠ BOSS LEVEL ⚠");
        bossText.setFill(Color.web("#ff0044"));
        bossText.setFont(Font.font("Arial Black", 32));
        bossText.setX(30);
        bossText.setY(300);

        gameContainer.getChildren().add(bossText);

        // Animate notification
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

    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabelInternal != null && levelProperty != null)
            levelLabelInternal.textProperty().bind(levelProperty.asString());
    }

    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null)
            linesLabel.textProperty().bind(linesProperty.asString());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabelInternal != null && scoreProperty != null)
            scoreLabelInternal.textProperty().bind(scoreProperty.asString());
    }

    private void handleKeyPressed(KeyEvent e) {
        if (eventListener != null && !isAnimatingLineClear) {
            eventListener.handleKeyPressed(e, isPause.get(), isGameOver.get(), this);
        }
    }

    private void handleKeyReleased(KeyEvent e) {
        if (eventListener != null) {
            eventListener.handleKeyReleased(e, slidingState);
        }
    }

    private void handleSliding() {
        if (eventListener != null && !isAnimatingLineClear) {
            eventListener.handleSlidingMovement(slidingState, isPause.get(), isGameOver.get(), this);
        }
    }

    public void togglePause() {
        if (isGameOver.get() || isAnimatingLineClear) return;
        if (isPause.get()) {
            isPause.set(false);
            if (slideTimeline != null) slideTimeline.play();
            if (particleSystem != null) particleSystem.resume(); // NEW: Resume particles
            pauseOverlay.setVisible(false);
            SoundManager.resumeBackgroundMusic();
            refocusGamePanel();
        } else {
            isPause.set(true);
            if (slideTimeline != null) slideTimeline.pause();
            if (particleSystem != null) particleSystem.pause(); // NEW: Pause particles
            pauseOverlay.setVisible(true);
            SoundManager.pauseBackgroundMusic();
        }
    }

    private void startGame() {
        System.out.println("=== GUI STARTING GAME ===");
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isPause.set(false);
        isGameOver.set(false);
        isAnimatingLineClear = false;
        pendingClearedRows.clear();

        // FIX: Hide game over panel when starting a new game
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        refocusGamePanel();

        // NEW: Ensure particle system is running
        if (particleSystem != null) {
            particleSystem.resume();
        }
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        cleanup(); // NEW: Clean up resources
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    public void newGame() {
        if (slideTimeline != null) slideTimeline.stop();

        // FIX: Hide game over panel when starting a new game
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(false);
            gameOverPanel.setManaged(false);
        }

        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        isAnimatingLineClear = false;
        pendingClearedRows.clear();
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        refocusGamePanel();
        if (slideTimeline != null) slideTimeline.play();

        // NEW: Reset boss mode
        deactivateBossMode();
        currentLevel = 1;
    }

    // ============================
    // CORE GRID AND VISUAL BOARD ALIGNMENT
    // ============================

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

    private Rectangle createTransparentRectangle() {
        Rectangle rect = new Rectangle(cellWidth, cellHeight);
        rect.setFill(Color.TRANSPARENT);
        rect.setStroke(Color.TRANSPARENT);
        rect.setVisible(false);
        return rect;
    }

    private void enforceLayerOrder() {
        gamePanel.setViewOrder(1000);
        ghostPanel.setViewOrder(500);
        brickPanel.setViewOrder(0);
    }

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

        System.out.println("Board updated. Rows with content:");
        for (int r = 0; r < GRID_ROWS; r++) {
            boolean hasContent = false;
            for (int c = 0; c < GRID_COLS; c++) {
                if (gameStateMatrix[r][c] != 0) {
                    hasContent = true;
                    break;
                }
            }
            if (hasContent) {
                System.out.println("Row " + r + ": " + Arrays.toString(gameStateMatrix[r]));
            }
        }
    }

    // ============================
    // CORE RENDERING METHODS
    // ============================

    public void handleDownResult(DownData data) {
        if (data == null) {
            System.err.println("❌ handleDownResult: data is null");
            return;
        }

        Platform.runLater(() -> {
            try {
                System.out.println("=== HANDLE DOWN RESULT ===");
                System.out.println("Data locked: " + data.isLocked());
                System.out.println("Has board matrix: " + (data.getBoardMatrix() != null));

                if (data.isLocked()) {
                    handleLockedBrick(data);
                } else {
                    handleMovingBrick(data);
                }
            } catch (Exception e) {
                System.err.println("❌ Error in handleDownResult: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    private void handleLockedBrick(DownData data) {
        Platform.runLater(() -> {
            try {
                System.out.println("=== HANDLE LOCKED BRICK ===");
                System.out.println("Has ClearRow: " + (data.getClearRow() != null));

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

    public void refreshBackground() {
        if (backgroundMatrix == null || gameStateMatrix == null) {
            System.err.println("❌ Cannot refresh background: matrices not initialized");
            return;
        }

        System.out.println("Refreshing background...");
        int filledCells = 0;

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                Rectangle rect = backgroundMatrix[row][col];
                if (rect != null) {
                    int cellValue = gameStateMatrix[row][col];
                    if (cellValue != 0) filledCells++;
                    updateCellAppearance(rect, cellValue);
                }
            }
        }

        System.out.println("Background refreshed. Filled cells: " + filledCells);
    }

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
                            ghostRect.setFill(baseColor.deriveColor(0, 1, 1, 0.25));
                            ghostRect.setStroke(baseColor.deriveColor(0, 1, 0.7, 0.4));
                            ghostRect.setStrokeWidth(1.0);
                            ghostRect.setVisible(true);
                        } else {
                            ghostRect.setVisible(false);
                        }
                    }
                }
            }
        }
    }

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
    }

    /**
     * FIXED: Handle row clearing with immediate board update
     */
    private void handleRowClearing(DownData data) {
        ClearRow clearRow = data.getClearRow();
        if (clearRow != null && clearRow.getLinesRemoved() > 0) {
            System.out.println("=== LINE CLEARING DETECTED ===");
            System.out.println("Lines removed: " + clearRow.getLinesRemoved());
            System.out.println("Cleared rows: " + clearRow.getClearedRows());

            SoundManager.playLineClearSound();

            // Store cleared rows for animation
            pendingClearedRows = new ArrayList<>(clearRow.getClearedRows());

            // CRITICAL FIX: Immediately update the board with cleared state
            if (clearRow.getNewMatrix() != null) {
                System.out.println("Immediately updating board with cleared matrix");
                updateGameState(clearRow.getNewMatrix());
                refreshBackground();
            }

            // Play animation over the already cleared board
            playSimpleLineClearAnimation(clearRow, () -> {
                System.out.println("Animation completed");

                // Clear pending state
                pendingClearedRows.clear();

                // Spawn next brick
                spawnNextBrick();
            });
        } else {
            System.out.println("No lines cleared, spawning next brick");
            spawnNextBrick();
        }
    }

    /**
     * Simplified line clear animation that works with already cleared board
     */
    private void playSimpleLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            if (onComplete != null) onComplete.run();
            return;
        }

        isAnimatingLineClear = true;
        List<Integer> clearedRows = clearRow.getClearedRows();

        System.out.println("Playing animation for rows: " + clearedRows);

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
     * Quick flash effect that works with already cleared board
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
     * Show line clear notification text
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

    private void spawnNextBrick() {
        System.out.println("=== SPAWNING NEXT BRICK ===");
        if (eventListener != null) {
            ViewData nextBrick = eventListener.spawnNextPiece();
            if (nextBrick != null) {
                this.currentBrick = nextBrick;
                refreshForeground(nextBrick);
                refreshGhost(nextBrick);
                refreshNextPiece(nextBrick);
                System.out.println("Next brick spawned successfully");
            } else {
                System.out.println("Game over - cannot spawn next brick");
                gameOver();
            }
        } else {
            System.err.println("❌ Event listener is null, cannot spawn next brick");
        }
    }

    // ============================
    // COMPATIBILITY METHODS
    // ============================

    public void refreshBrick(ViewData brick) {
        refreshForeground(brick);
    }

    /**
     * Main method to refresh game background from board matrix
     */
    public void refreshGameBackground(int[][] boardMatrix) {
        if (boardMatrix != null) {
            updateGameState(boardMatrix);
            refreshBackground();
            System.out.println("Game background refreshed from external source");
        }
    }

    public void updateBoardMatrix(int[][] boardMatrix) {
        updateGameState(boardMatrix);
        refreshBackground();
    }

    // ============================
    // BRICK COLORS
    // ============================

    private Color getBrickColor(int brickType) {
        switch (brickType) {
            case 1:  return Color.CYAN;
            case 2:  return Color.BLUE;
            case 3:  return Color.ORANGE;
            case 4:  return Color.YELLOW;
            case 5:  return Color.GREEN;
            case 6:  return Color.PURPLE;
            case 7:  return Color.RED;
            case 0:
            default: return Color.rgb(25, 25, 35);
        }
    }

    // ============================
    // NEXT PIECE PREVIEW
    // ============================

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

    // ============================
    // UTILITY METHODS
    // ============================

    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
    }

    public void gameOver() {
        System.out.println("=== GAME OVER ===");
        if (slideTimeline != null) slideTimeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        SoundManager.playGameOverSound();
        SoundManager.stopBackgroundMusic();

        // FIX: Show game over panel
        if (gameOverPanel != null) {
            gameOverPanel.setVisible(true);
            gameOverPanel.setManaged(true);
            // You can also set a custom message if your GameOverPanel supports it
            // gameOverPanel.setMessage("GAME OVER");
        }

        if (pauseOverlay != null) pauseOverlay.setVisible(false);

        // NEW: Clean up boss mode
        deactivateBossMode();
    }

    // Sound control methods
    private void toggleMasterSound() {
        boolean newState = soundToggleButton.isSelected();
        SoundManager.setSoundsEnabled(newState);
        updateToggleButtonText(soundToggleButton);

        if (!newState) {
            musicToggleButton.setSelected(false);
            soundsToggleButton.setSelected(false);
            updateToggleButtonText(musicToggleButton);
            updateToggleButtonText(soundsToggleButton);
            SoundManager.setMusicVolume(0);
            SoundManager.setSoundVolume(0);
            SoundManager.pauseBackgroundMusic();
        } else {
            musicToggleButton.setSelected(true);
            soundsToggleButton.setSelected(true);
            updateToggleButtonText(musicToggleButton);
            updateToggleButtonText(soundsToggleButton);
            SoundManager.setMusicVolume(0.5);
            SoundManager.setSoundVolume(0.7);
            SoundManager.resumeBackgroundMusic();
        }
        updateSoundDisplay();
    }

    private void toggleMusic() {
        boolean newState = musicToggleButton.isSelected();
        if (newState) {
            SoundManager.setMusicVolume(0.5);
            SoundManager.resumeBackgroundMusic();
        } else {
            SoundManager.setMusicVolume(0);
            SoundManager.pauseBackgroundMusic();
        }
        updateToggleButtonText(musicToggleButton);
        updateSoundDisplay();
    }

    private void toggleSoundEffects() {
        boolean newState = soundsToggleButton.isSelected();
        if (newState) {
            SoundManager.setSoundVolume(0.7);
        } else {
            SoundManager.setSoundVolume(0);
        }
        updateToggleButtonText(soundsToggleButton);
        updateSoundDisplay();
    }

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

    public void updateSoundDisplay() {
        boolean soundsEnabled = SoundManager.isSoundsEnabled();
        soundToggleButton.setSelected(soundsEnabled);
        musicToggleButton.setSelected(SoundManager.getCurrentMusicVolume() > 0);
        soundsToggleButton.setSelected(SoundManager.getCurrentSoundVolume() > 0);

        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
        effectsPanel.createPowerUpAnimation(gamePanel, "POWER-UP");
        SoundManager.playSound(SoundManager.SOUND_LEVEL_UP);
    }

    public void playRotationSound() { SoundManager.playRotationSound(); }
    public void playMoveSound() { SoundManager.playMoveSound(); }

    /**
     * NEW: Enhanced level up effect
     */
    public void playEnhancedLevelUpEffect() {
        playLevelUpSound();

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
     * NEW: Show level up notification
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

    public void playLevelUpSound() { SoundManager.playLevelUpSound(); }

    public void onSoundSettingsChanged() { updateSoundDisplay(); }

    // NEW: Cleanup method - call on game over or exit
    public void cleanup() {
        if (particleSystem != null) {
            particleSystem.stop();
        }
        deactivateBossMode();
    }

    /**
     * NEW: Public method for GameController to trigger boss level
     */
    public void setBossLevel(int level) {
        Platform.runLater(() -> checkBossLevel(level));
    }

    // Getters
    public boolean isPaused() { return isPause.get(); }
    public boolean isGameOver() { return isGameOver.get(); }
    public InputEventListener.SlidingState getSlidingState() { return slidingState; }
    public double getCellWidth() { return cellWidth; }
    public double getCellHeight() { return cellHeight; }
    public int[][] getCurrentVisibleBoardMatrix() { return gameStateMatrix; }
    public ViewData getCurrentBrick() { return currentBrick; }
    public ViewData getNextBrick() { return nextBrick; }
    public int getGridRows() { return GRID_ROWS; }
    public int getGridCols() { return GRID_COLS; }
    public boolean isAnimatingLineClear() { return isAnimatingLineClear; }

    // NEW: Boss level getters
    public boolean isBossLevel() { return isBossLevel; }
    public int getCurrentLevel() { return currentLevel; }

    /**
     * Play line clear animation - compatibility method for GameController
     */
    public void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        playSimpleLineClearAnimation(clearRow, onComplete);
    }
}