package com.comp2042;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Group;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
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
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * GuiController - COMPLETE FIX for grid and visual board alignment
 */
public class GuiController implements Initializable {

    // FXML injections - CHANGED: GridPane to Pane
    @FXML private Pane gamePanel;        // Changed from GridPane
    @FXML private Pane brickPanel;       // Changed from GridPane
    @FXML private Pane ghostPanel;       // Changed from GridPane
    @FXML private Pane nextPiecePanel;   // Changed from GridPane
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

    // Rendering components
    private Rectangle[][] backgroundMatrix;
    private Rectangle[][] foregroundMatrix;
    private Rectangle[][] ghostMatrix;
    private Rectangle[][] previewMatrix;

    private InputEventListener eventListener;
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    // 🎯 GRID DIMENSIONS - FIXED VALUES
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

        SoundManager.setSoundsEnabled(true);
        SoundManager.setMusicVolume(0.5);
        SoundManager.setSoundVolume(0.7);
        updateSoundDisplay();

        System.out.println("=== GUI CONTROLLER INITIALIZED ===");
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
    }

    private void setupInputHandling() {
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);

        gamePanel.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && gameBoard.isVisible() && !isPause.get() && !isGameOver.get()) {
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
        if (gameBoard.isVisible() && !isPause.get() && !isGameOver.get()) {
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
        if (eventListener != null) {
            eventListener.handleKeyPressed(e, isPause.get(), isGameOver.get(), this);
        }
    }

    private void handleKeyReleased(KeyEvent e) {
        if (eventListener != null) {
            eventListener.handleKeyReleased(e, slidingState);
        }
    }

    private void handleSliding() {
        if (eventListener != null) {
            eventListener.handleSlidingMovement(slidingState, isPause.get(), isGameOver.get(), this);
        }
    }

    public void togglePause() {
        if (isGameOver.get()) return;
        if (isPause.get()) {
            isPause.set(false);
            if (slideTimeline != null) slideTimeline.play();
            pauseOverlay.setVisible(false);
            SoundManager.resumeBackgroundMusic();
            refocusGamePanel();
        } else {
            isPause.set(true);
            if (slideTimeline != null) slideTimeline.pause();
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
        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        refocusGamePanel();
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    public void newGame() {
        if (slideTimeline != null) slideTimeline.stop();
        if (gameOverPanel != null) gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        SoundManager.startGameMusic();
        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        refocusGamePanel();
        if (slideTimeline != null) slideTimeline.play();
    }

    // ============================
    // 🎯 CORE FIX: GRID AND VISUAL BOARD ALIGNMENT
    // ============================

    /**
     * Initialize game view with proper grid dimensions
     */
    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        System.out.println("=== INITIALIZING GAME VIEW ===");

        // 🎯 FIXED: Use consistent grid dimensions
        cellWidth = GRID_WIDTH / GRID_COLS;
        cellHeight = GRID_HEIGHT / GRID_ROWS;

        System.out.println("Grid: " + GRID_ROWS + "x" + GRID_COLS + ", Cell: " + cellWidth + "x" + cellHeight);
        System.out.println("Game Panel Size: " + GRID_WIDTH + "x" + GRID_HEIGHT);

        // Initialize all layers with consistent cell sizes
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
     * 🎯 FIXED: Initialize BACKGROUND grid with Pane (not GridPane)
     */
    private void initializeBackgroundGrid() {
        backgroundMatrix = new Rectangle[GRID_ROWS][GRID_COLS];
        gamePanel.getChildren().clear();

        // 🎯 CRITICAL FIX: Set exact dimensions and constraints
        gamePanel.setPrefSize(GRID_WIDTH, GRID_HEIGHT);
        gamePanel.setStyle("-fx-background-color: rgb(25, 25, 35);");

        // Create background cells with absolute positioning
        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                Rectangle rect = new Rectangle(cellWidth, cellHeight);
                rect.setFill(Color.rgb(25, 25, 35));
                rect.setStroke(Color.rgb(40, 40, 50));
                rect.setStrokeWidth(0.5);

                // Position using absolute coordinates
                rect.setLayoutX(col * cellWidth);
                rect.setLayoutY(row * cellHeight);

                backgroundMatrix[row][col] = rect;
                gamePanel.getChildren().add(rect);  // CHANGED: from gamePanel.add(rect, col, row)
            }
        }

        System.out.println("✓ Background grid initialized: " + GRID_ROWS + "x" + GRID_COLS);
    }

    /**
     * 🎯 FIXED: Initialize FOREGROUND panel as Pane with absolute positioning
     */
    private void initializeForegroundPanel(ViewData brick) {
        brickPanel.getChildren().clear();

        int brickRows = 4; // Default maximum brick size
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
                // Position using absolute coordinates
                rect.setLayoutX(c * cellWidth);
                rect.setLayoutY(r * cellHeight);
                foregroundMatrix[r][c] = rect;
                brickPanel.getChildren().add(rect);  // CHANGED: from brickPanel.add(rect, c, r)
            }
        }

        System.out.println("✓ Foreground panel initialized: " + brickRows + "x" + brickCols);
    }

    /**
     * 🎯 FIXED: Initialize GHOST panel as Pane with absolute positioning
     */
    private void initializeGhostPanel(ViewData brick) {
        ghostPanel.getChildren().clear();

        int brickRows = 4; // Default maximum brick size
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
                // Position using absolute coordinates
                rect.setLayoutX(c * cellWidth);
                rect.setLayoutY(r * cellHeight);
                ghostMatrix[r][c] = rect;
                ghostPanel.getChildren().add(rect);  // CHANGED: from ghostPanel.add(rect, c, r)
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

    /**
     * 🎯 Ensure proper layer order
     */
    private void enforceLayerOrder() {
        gamePanel.setViewOrder(1000);
        ghostPanel.setViewOrder(500);
        brickPanel.setViewOrder(0);
    }

    /**
     * 🎯 Update game state matrix
     */
    public void updateGameState(int[][] boardMatrix) {
        if (boardMatrix == null) {
            System.err.println("❌ Cannot update game state: boardMatrix is null");
            return;
        }

        gameStateMatrix = new int[GRID_ROWS][GRID_COLS];
        for (int r = 0; r < GRID_ROWS; r++) {
            for (int c = 0; c < GRID_COLS; c++) {
                if (r < boardMatrix.length && c < boardMatrix[r].length) {
                    gameStateMatrix[r][c] = boardMatrix[r][c];
                } else {
                    gameStateMatrix[r][c] = 0;
                }
            }
        }
    }

    // ============================
    // 🎯 CORE RENDERING METHODS - FIXED GRID ALIGNMENT
    // ============================

    public void handleDownResult(DownData data) {
        if (data == null) {
            System.err.println("❌ handleDownResult: data is null");
            return;
        }

        Platform.runLater(() -> {
            try {
                if (data.getBoardMatrix() != null) {
                    updateGameState(data.getBoardMatrix());
                }

                if (data.getViewData() != null) {
                    this.currentBrick = data.getViewData();
                }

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
                refreshBackground();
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

    private void handleMovingBrick(DownData data) {
        Platform.runLater(() -> {
            try {
                refreshBackground();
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
     * 🎯 FIXED: Refresh BACKGROUND with proper grid alignment
     */
    private void refreshBackground() {
        if (backgroundMatrix == null || gameStateMatrix == null) {
            System.err.println("❌ Cannot refresh background: matrices not initialized");
            return;
        }

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                Rectangle rect = backgroundMatrix[row][col];
                if (rect != null) {
                    int cellValue = gameStateMatrix[row][col];
                    if (cellValue == 0) {
                        rect.setFill(Color.rgb(25, 25, 35));
                        rect.setStroke(Color.rgb(40, 40, 50));
                    } else {
                        Color brickColor = getBrickColor(cellValue);
                        rect.setFill(brickColor);
                        rect.setStroke(Color.BLACK);
                        rect.setStrokeWidth(1.0);
                    }
                    rect.setVisible(true);
                }
            }
        }
    }

    /**
     * 🎯 FIXED: Refresh FOREGROUND with proper positioning
     */
    private void refreshForeground(ViewData brick) {
        if (brick == null || isPause.get() || foregroundMatrix == null) {
            return;
        }

        int[][] shape = brick.getShape();
        if (shape == null) return;

        // 🎯 CRITICAL FIX: Update position using exact pixel coordinates
        double pixelX = brick.getX() * cellWidth;
        double pixelY = brick.getY() * cellHeight;

        brickPanel.setLayoutX(pixelX);
        brickPanel.setLayoutY(pixelY);

        // Ensure foreground panel is properly sized for current brick
        if (foregroundMatrix.length != shape.length ||
                (shape.length > 0 && foregroundMatrix[0].length != shape[0].length)) {
            initializeForegroundPanel(brick);
        }

        // Render the falling brick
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
     * 🎯 FIXED: Refresh GHOST piece with proper positioning
     */
    private void refreshGhost(ViewData brick) {
        if (brick == null || ghostMatrix == null) {
            return;
        }

        int[][] shape = brick.getShape();
        if (shape == null) return;

        // 🎯 CRITICAL FIX: Update ghost position using exact pixel coordinates
        double pixelX = brick.getX() * cellWidth;
        double pixelY = brick.getGhostY() * cellHeight;

        ghostPanel.setLayoutX(pixelX);
        ghostPanel.setLayoutY(pixelY);

        // Ensure ghost panel is properly sized for current brick
        if (ghostMatrix.length != shape.length ||
                (shape.length > 0 && ghostMatrix[0].length != shape[0].length)) {
            initializeGhostPanel(brick);
        }

        // Render ghost piece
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

    private void handleRowClearing(DownData data) {
        ClearRow clearRow = data.getClearRow();
        if (ClearRow.hasClearedRows(clearRow)) {
            SoundManager.playLineClearSound();
            flashClearedRows(clearRow.getClearedRows());
            PauseTransition delay = new PauseTransition(Duration.millis(400));
            delay.setOnFinished(e -> spawnNextBrick());
            delay.play();
        } else {
            spawnNextBrick();
        }
    }

    private void flashClearedRows(List<Integer> clearedRows) {
        if (clearedRows.isEmpty() || backgroundMatrix == null) return;

        for (int row : clearedRows) {
            for (int col = 0; col < GRID_COLS; col++) {
                if (backgroundMatrix[row][col] != null) {
                    backgroundMatrix[row][col].setFill(Color.WHITE);
                }
            }
        }

        PauseTransition flash = new PauseTransition(Duration.millis(200));
        flash.setOnFinished(e -> refreshBackground());
        flash.play();
    }

    private void spawnNextBrick() {
        if (eventListener != null) {
            ViewData nextBrick = eventListener.spawnNextPiece();
            if (nextBrick != null) {
                this.currentBrick = nextBrick;
                refreshForeground(nextBrick);
                refreshGhost(nextBrick);
                refreshNextPiece(nextBrick);
            } else {
                // Game over condition
                gameOver();
            }
        }
    }

    // ============================
    // COMPATIBILITY METHODS
    // ============================

    public void refreshBrick(ViewData brick) {
        refreshForeground(brick);
    }

    public void refreshGameBackground(int[][] boardMatrix) {
        if (boardMatrix != null) {
            updateGameState(boardMatrix);
        }
        refreshBackground();
    }

    public void updateBoardMatrix(int[][] boardMatrix) {
        updateGameState(boardMatrix);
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
    // NEXT PIECE PREVIEW - UPDATED FOR PANE
    // ============================

    public void initNextPieceView() {
        if (nextPiecePanel == null) return;
        nextPiecePanel.getChildren().clear();

        previewMatrix = new Rectangle[4][4];

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                Rectangle rect = new Rectangle(20, 20);
                rect.setFill(Color.TRANSPARENT);
                // Position using absolute coordinates
                rect.setLayoutX(c * 20);
                rect.setLayoutY(r * 20);
                previewMatrix[r][c] = rect;
                nextPiecePanel.getChildren().add(rect);  // CHANGED: from nextPiecePanel.add(rect, c, r)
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
        if (slideTimeline != null) slideTimeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        SoundManager.playGameOverSound();
        SoundManager.stopBackgroundMusic();
        if (gameOverPanel != null) gameOverPanel.setVisible(true);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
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
    public void playLevelUpSound() { SoundManager.playLevelUpSound(); }
    public void onSoundSettingsChanged() { updateSoundDisplay(); }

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
}