package com.comp2042;

import javafx.animation.*;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Group;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;

/**
 * GuiController manages all GUI elements of the Tetris game.
 * FIXED: Background colors persist when foreground pieces are falling
 */
public class GuiController implements Initializable {

    private static final int HIDDEN_ROWS = 4;

    @FXML private GridPane gamePanel;      // Layer 1: Background grid
    @FXML private GridPane brickPanel;     // Layer 3: Moving brick
    @FXML private GridPane ghostPanel;     // Layer 2: Ghost piece
    @FXML private GridPane nextPiecePanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private Group gameBoard;
    @FXML private Pane gameContainer;      // Container with clipping

    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;

    // Stats labels
    @FXML private Label scoreLabel;
    @FXML private Label levelLabel;
    @FXML private Label linesLabel;
    @FXML private Label levelLabelInternal;
    @FXML private Label scoreLabelInternal;

    private Rectangle[][] displayMatrix;    // Background static blocks
    private Rectangle[][] rectangles;       // Moving brick
    private Rectangle[][] ghostRectangles;  // Ghost brick
    private Rectangle[][] previewMatrix;    // Next piece preview

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;
    private Group pauseOverlay;

    private static final int PREVIEW_SIZE = 4;
    private static final double PREVIEW_CELL_SIZE = 20;

    // Sliding key handling - now using the interface's SlidingState
    private InputEventListener.SlidingState slidingState;
    private Timeline slideTimeline;

    // Current board state
    private int[][] currentBoardMatrix;

    // Notification panel for effects
    private NotificationPanel effectsPanel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load custom font
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);

            URL orbitronUrl = getClass().getResource("/fonts/Orbitron-Bold.ttf");
            if (orbitronUrl != null) Font.loadFont(orbitronUrl.toExternalForm(), 26);
        } catch (Exception ignored) {}

        // Validate FXML elements
        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(ghostPanel);
        Objects.requireNonNull(nextPiecePanel);
        Objects.requireNonNull(groupNotification);
        Objects.requireNonNull(menuGroup);
        Objects.requireNonNull(gameContainer);

        // Initialize effects panel
        effectsPanel = new NotificationPanel("");

        // Initialize sliding state
        slidingState = new InputEventListener.SlidingState();

        // Setup input handling using interface methods
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);
        gamePanel.requestFocus();

        // Initialize overlays
        pauseOverlay = createPauseOverlay();

        // Sliding key timeline - now uses interface method
        slideTimeline = new Timeline(new KeyFrame(Duration.millis(16), _unused -> handleSliding()));
        slideTimeline.setCycleCount(Timeline.INDEFINITE);
        slideTimeline.play();

        // Menu buttons
        startButton.setOnAction(_e -> startGame());
        resumeButton.setOnAction(_e -> resumeGame());
        quitButton.setOnAction(_e -> quitGame());

        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
    }

    // ============================
    // Core GUI Responsibilities
    // ============================

    // Binding methods for properties
    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabel != null && levelProperty != null)
            levelLabel.textProperty().bind(levelProperty.asString("Level: %d"));
    }

    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null)
            linesLabel.textProperty().bind(linesProperty.asString());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabel != null && scoreProperty != null)
            scoreLabel.textProperty().bind(scoreProperty.asString("Score: %d"));
    }

    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle(300, 600);
        bg.setFill(Color.rgb(0, 0, 0, 0.5));

        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana", 48));
        pauseText.setX(60);
        pauseText.setY(300);

        overlay.getChildren().addAll(bg, pauseText);
        overlay.setVisible(false);
        gameContainer.getChildren().add(overlay);
        return overlay;
    }

    // ============================
    // Simplified Input Handling (delegates to interface)
    // ============================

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

    // ============================
    // Game State Management
    // ============================

    public void togglePause() {
        if (isGameOver.get()) return;

        if (isPause.get()) {
            isPause.set(false);
            if (timeline != null) timeline.play();
            if (slideTimeline != null) slideTimeline.play();
            pauseOverlay.setVisible(false);
        } else {
            isPause.set(true);
            if (timeline != null) timeline.pause();
            if (slideTimeline != null) slideTimeline.pause();
            pauseOverlay.setVisible(true);
        }
    }

    private void startGame() {
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isPause.set(false);
        isGameOver.set(false);

        if (eventListener != null) eventListener.createNewGame();
        gamePanel.requestFocus();
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        System.exit(0);
    }

    public void newGame() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        if (slideTimeline != null) slideTimeline.stop();
        if (gameOverPanel != null) gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        if (gamePanel != null) gamePanel.requestFocus();
        if (slideTimeline != null) slideTimeline.play();
    }

    // ============================
    // Visual Refresh Methods
    // ============================

    /**
     * Initialize game view with proper board state management
     */
    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;

        // Calculate cell size based on VISIBLE rows only
        int visibleRows = rows - HIDDEN_ROWS;
        cellSize = 600.0 / visibleRows;

        // Store board state
        updateBoardMatrix(boardMatrix);

        // Initialize layers in correct order
        initializeStaticBoard(currentBoardMatrix);
        initializeBrickPanel(brick);

        // Position all layers at (0,0)
        gamePanel.setLayoutX(0);
        gamePanel.setLayoutY(0);
        brickPanel.setLayoutX(0);
        brickPanel.setLayoutY(0);
        ghostPanel.setLayoutX(0);
        ghostPanel.setLayoutY(0);

        initNextPieceView();
        refreshNextPiece(nextBrick);

        // Refresh board BEFORE refreshing brick
        refreshBoard(currentBoardMatrix);
        refreshBrick(brick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                _unused -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /**
     * Update the current board matrix from external source
     */
    public void updateBoardMatrix(int[][] boardMatrix) {
        if (boardMatrix == null) return;

        // Deep copy to avoid reference issues
        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        currentBoardMatrix = new int[rows][cols];

        for (int r = 0; r < rows; r++) {
            System.arraycopy(boardMatrix[r], 0, currentBoardMatrix[r], 0, cols);
        }
    }

    /**
     * Initialize background grid with ZERO GAPS for perfect alignment
     */
    private void initializeStaticBoard(int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int visibleRows = rows - HIDDEN_ROWS;

        displayMatrix = new Rectangle[visibleRows][cols];
        gamePanel.getChildren().clear();

        // CRITICAL: Zero gaps and padding for pixel-perfect alignment
        gamePanel.setHgap(0);
        gamePanel.setVgap(0);
        gamePanel.setPadding(new Insets(0));
        gamePanel.setStyle("-fx-background-color: rgba(0,0,0,0.9);");

        // Exact size to match container
        gamePanel.setPrefWidth(300);
        gamePanel.setPrefHeight(600);
        gamePanel.setMinWidth(300);
        gamePanel.setMinHeight(600);
        gamePanel.setMaxWidth(300);
        gamePanel.setMaxHeight(600);
        gamePanel.setLayoutX(0);
        gamePanel.setLayoutY(0);

        // Only create rectangles for visible rows
        for (int r = 0; r < visibleRows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);

                // Initialize with actual board colors from currentBoardMatrix
                int logicalRow = r + HIDDEN_ROWS;
                if (logicalRow < matrix.length) {
                    int cellValue = matrix[logicalRow][c];
                    // Use ViewData's color mapping logic
                    Color fillColor = ViewData.getFillColor(cellValue);
                    rect.setFill(fillColor);

                    if (cellValue != 0) {
                        rect.setStroke(Color.WHITE);
                        rect.setStrokeWidth(2);
                        rect.setOpacity(1.0);
                    } else {
                        rect.setStroke(Color.rgb(60, 60, 60));
                        rect.setStrokeWidth(0.5);
                    }
                } else {
                    rect.setFill(Color.rgb(30, 30, 30));
                    rect.setStroke(Color.rgb(60, 60, 60));
                    rect.setStrokeWidth(0.5);
                }

                rect.setArcWidth(2);
                rect.setArcHeight(2);

                displayMatrix[r][c] = rect;
                gamePanel.add(rect, c, r);
            }
        }

        // Add pause overlay if not already added
        if (!gamePanel.getChildren().contains(pauseOverlay)) {
            gamePanel.getChildren().add(pauseOverlay);
        }
    }

    /**
     * Initialize brick and ghost panels with ZERO GAPS
     */
    private void initializeBrickPanel(ViewData brick) {
        if (brick == null) return;

        int[][] shape = brick.getShape();
        int rows = shape.length;
        int cols = shape[0].length;

        // LAYER 3: Moving brick
        rectangles = new Rectangle[rows][cols];
        brickPanel.getChildren().clear();
        brickPanel.setHgap(0);
        brickPanel.setVgap(0);
        brickPanel.setPadding(new Insets(0));
        brickPanel.setStyle("-fx-background-color: transparent;");
        brickPanel.setPrefWidth(300);
        brickPanel.setPrefHeight(600);
        brickPanel.setMinWidth(300);
        brickPanel.setMinHeight(600);
        brickPanel.setMaxWidth(300);
        brickPanel.setMaxHeight(600);
        brickPanel.setLayoutX(0);
        brickPanel.setLayoutY(0);

        // LAYER 2: Ghost brick
        ghostRectangles = new Rectangle[rows][cols];
        ghostPanel.getChildren().clear();
        ghostPanel.setHgap(0);
        ghostPanel.setVgap(0);
        ghostPanel.setPadding(new Insets(0));
        ghostPanel.setStyle("-fx-background-color: transparent;");
        ghostPanel.setPrefWidth(300);
        ghostPanel.setPrefHeight(600);
        ghostPanel.setMinWidth(300);
        ghostPanel.setMinHeight(600);
        ghostPanel.setMaxWidth(300);
        ghostPanel.setMaxHeight(600);
        ghostPanel.setLayoutX(0);
        ghostPanel.setLayoutY(0);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // Moving brick
                Rectangle rect = new Rectangle(cellSize, cellSize);
                // Use ViewData's color mapping logic
                Color brickColor = ViewData.getFillColor(shape[r][c]);
                rect.setFill(shape[r][c] != 0 ? brickColor : Color.TRANSPARENT);
                rect.setStroke(Color.BLACK);
                rect.setStrokeWidth(0.5);
                rect.setArcWidth(2);
                rect.setArcHeight(2);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);

                // Ghost brick (semi-transparent)
                Rectangle ghostRect = new Rectangle(cellSize, cellSize);
                // Use ViewData's color mapping logic for ghost
                Color ghostColor = ViewData.getFillColor(shape[r][c]);
                ghostRect.setFill(shape[r][c] != 0 ? ghostColor.deriveColor(0, 1, 1, 0.25) : Color.TRANSPARENT);
                ghostRect.setStroke(shape[r][c] != 0 ? ghostColor.deriveColor(0, 1, 0.7, 0.4) : Color.TRANSPARENT);
                ghostRect.setStrokeWidth(1.0);
                ghostRect.setArcWidth(2);
                ghostRect.setArcHeight(2);
                ghostRectangles[r][c] = ghostRect;
                ghostPanel.add(ghostRect, c, r);
            }
        }
    }

    public void initNextPieceView() {
        if (nextPiecePanel == null) return;
        nextPiecePanel.getChildren().clear();
        nextPiecePanel.setHgap(0);
        nextPiecePanel.setVgap(0);
        nextPiecePanel.setPadding(new Insets(0));

        previewMatrix = new Rectangle[PREVIEW_SIZE][PREVIEW_SIZE];

        for (int r = 0; r < PREVIEW_SIZE; r++) {
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                Rectangle rect = new Rectangle(PREVIEW_CELL_SIZE, PREVIEW_CELL_SIZE);
                rect.setArcWidth(2);
                rect.setArcHeight(2);
                rect.setFill(Color.TRANSPARENT);
                previewMatrix[r][c] = rect;
                nextPiecePanel.add(rect, c, r);
            }
        }
    }

    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;
        int[][] data = nextBrick.getShape();

        // Clear all preview cells
        for (Rectangle[] row : previewMatrix)
            for (Rectangle rect : row) rect.setFill(Color.TRANSPARENT);

        // Draw next piece using ViewData's color mapping
        for (int r = 0; r < data.length; r++)
            for (int c = 0; c < data[r].length; c++)
                if (r < PREVIEW_SIZE && c < PREVIEW_SIZE && data[r][c] != 0)
                    previewMatrix[r][c].setFill(ViewData.getFillColor(data[r][c]));
    }

    /**
     * Refresh brick with proper background preservation
     */
    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;
        int[][] shape = brick.getShape();

        // Reinitialize if shape size changed
        if (rectangles == null || rectangles.length != shape.length ||
                rectangles[0].length != shape[0].length) {
            initializeBrickPanel(brick);
        }

        // Always refresh background FIRST to ensure it's visible
        if (currentBoardMatrix != null) {
            refreshBoard(currentBoardMatrix);
        }

        // Clear old brick visuals
        if (rectangles != null) {
            for (Rectangle[] row : rectangles)
                for (Rectangle rect : row)
                    if (rect != null) rect.setFill(Color.TRANSPARENT);
        }

        // Clear ghost visuals
        if (ghostRectangles != null) {
            for (Rectangle[] row : ghostRectangles)
                for (Rectangle rect : row)
                    if (rect != null) rect.setFill(Color.TRANSPARENT);
        }

        // Update positions
        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        // Draw new brick using ViewData's color mapping
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0 && rectangles != null && r < rectangles.length && c < rectangles[r].length) {
                    Color brickColor = ViewData.getFillColor(shape[r][c]);
                    rectangles[r][c].setFill(brickColor);
                }
            }
        }

        drawGhostPiece(brick);

        // Ensure proper z-order
        if (ghostPanel != null) ghostPanel.toFront();
        if (brickPanel != null) brickPanel.toFront();
    }

    /**
     * Handle down event result with proper board state management
     */
    public void handleDownResult(DownData data) {
        if (data == null) return;

        if (data.isLocked()) {
            // Update board matrix BEFORE any visual operations
            int[][] newBoardMatrix = data.getBoardMatrix();
            if (newBoardMatrix != null) {
                updateBoardMatrix(newBoardMatrix);
            }

            // Lock brick to board
            addLockedBrickToBoard(data.getViewData(), newBoardMatrix);

            // Clear moving brick panel
            if (rectangles != null) {
                for (Rectangle[] row : rectangles)
                    for (Rectangle rect : row)
                        if (rect != null) rect.setFill(Color.TRANSPARENT);
            }

            // Spawn particles using NotificationPanel
            effectsPanel.spawnLockParticles(gamePanel, data.getViewData(), cellSize, HIDDEN_ROWS);

            // Handle line clears
            ClearRow clearRow = data.getClearRow();
            if (ClearRow.hasClearedRows(clearRow)) {
                // Animate line clear using ClearRow's animation logic
                clearRow.playAppropriateAnimation(gamePanel, displayMatrix, HIDDEN_ROWS);

                // Wait for animation, then refresh
                PauseTransition delay = new PauseTransition(Duration.millis(250));
                delay.setOnFinished(_evt -> {
                    // Get updated board after line clear
                    int[][] clearedBoard = data.getBoardMatrix();
                    if (clearedBoard != null) {
                        updateBoardMatrix(clearedBoard);
                        refreshBoard(currentBoardMatrix);
                    }
                    ViewData nextBrick = eventListener.spawnNextPiece();
                    refreshBrick(nextBrick);
                    refreshNextPiece(nextBrick);
                });
                delay.play();
            } else {
                // No lines cleared - spawn immediately
                refreshBoard(currentBoardMatrix);
                ViewData nextBrick = eventListener.spawnNextPiece();
                refreshBrick(nextBrick);
                refreshNextPiece(nextBrick);
            }
        } else {
            // Just falling - update position but keep board visible
            if (data.getBoardMatrix() != null) {
                updateBoardMatrix(data.getBoardMatrix());
            }
            refreshBrick(data.getViewData());
        }
    }

    /**
     * Enhanced moveDown with proper board state management
     */
    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;
        DownData data = eventListener.onDownEvent(e);
        handleDownResult(data);
    }

    /**
     * Position brick panel at correct grid coordinates
     */
    private void updateBrickPanelPosition(ViewData brick) {
        if (brick == null) return;

        int logicalX = brick.getX();
        int logicalY = brick.getY();

        // Convert logical Y to visual Y
        int visualY = logicalY - HIDDEN_ROWS;

        // Convert grid coordinates to pixel coordinates
        double pixelX = logicalX * cellSize;
        double pixelY = visualY * cellSize;

        brickPanel.setLayoutX(pixelX);
        brickPanel.setLayoutY(pixelY);
    }

    /**
     * Position ghost panel at correct grid coordinates
     */
    private void updateGhostPanelPosition(ViewData brick) {
        if (brick == null) return;

        int logicalX = brick.getX();
        int logicalGhostY = brick.getGhostY();

        // Convert logical Y to visual Y
        int visualY = logicalGhostY - HIDDEN_ROWS;

        double pixelX = logicalX * cellSize;
        double pixelY = visualY * cellSize;

        ghostPanel.setLayoutX(pixelX);
        ghostPanel.setLayoutY(pixelY);
    }

    private void drawGhostPiece(ViewData brick) {
        if (brick == null || ghostRectangles == null) return;

        int[][] shape = brick.getShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0 && r < ghostRectangles.length && c < ghostRectangles[r].length) {
                    Color baseColor = ViewData.getFillColor(shape[r][c]);
                    ghostRectangles[r][c].setFill(baseColor.deriveColor(0, 1, 1, 0.25));
                } else if (r < ghostRectangles.length && c < ghostRectangles[r].length) {
                    ghostRectangles[r][c].setFill(Color.TRANSPARENT);
                }
            }
        }
    }

    /**
     * Add locked brick to background board
     */
    private void addLockedBrickToBoard(ViewData brick, int[][] boardMatrix) {
        if (brick == null || boardMatrix == null || displayMatrix == null) return;

        int visibleStartRow = HIDDEN_ROWS;

        int[][] shape = brick.getShape();
        int x = brick.getX();
        int y = brick.getY();

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int br = y + r;
                    int bc = x + c;

                    // Only update cells in the visible area
                    if (br >= visibleStartRow && br < boardMatrix.length &&
                            bc >= 0 && bc < boardMatrix[0].length) {

                        // Convert logical row to display row
                        int displayRow = br - HIDDEN_ROWS;

                        // Safety check
                        if (displayRow < 0 || displayRow >= displayMatrix.length ||
                                bc >= displayMatrix[displayRow].length) continue;

                        int typeId = boardMatrix[br][bc];
                        Rectangle rect = displayMatrix[displayRow][bc];

                        if (rect != null) {
                            // Use ViewData's color mapping logic
                            Color fillColor = ViewData.getFillColor(typeId);
                            rect.setFill(fillColor);
                            rect.setOpacity(1.0);
                            rect.setStroke(Color.WHITE);
                            rect.setStrokeWidth(2.0);
                            rect.setVisible(true);
                        }
                    }
                }
            }
        }
    }

    /**
     * Enhanced refreshBoard with proper visibility management
     */
    private void refreshBoard(int[][] boardMatrix) {
        if (displayMatrix == null || boardMatrix == null) return;

        int visibleRows = displayMatrix.length;
        int visibleStartRow = HIDDEN_ROWS;

        for (int displayRow = 0; displayRow < visibleRows; displayRow++) {
            for (int c = 0; c < boardMatrix[0].length; c++) {
                int logicalRow = displayRow + visibleStartRow;

                // Safety check
                if (logicalRow >= boardMatrix.length || c >= boardMatrix[logicalRow].length) continue;

                int cellValue = boardMatrix[logicalRow][c];
                Rectangle rect = displayMatrix[displayRow][c];

                if (rect != null) {
                    // Use ViewData's color mapping logic
                    Color fillColor = ViewData.getFillColor(cellValue);
                    rect.setFill(fillColor);
                    rect.setOpacity(1.0);
                    rect.setScaleX(1);
                    rect.setScaleY(1);
                    rect.setVisible(true); // CRITICAL: Ensure visibility

                    if (cellValue != 0) {
                        rect.setStroke(Color.WHITE);
                        rect.setStrokeWidth(2);
                    } else {
                        rect.setStroke(Color.rgb(60, 60, 60));
                        rect.setStrokeWidth(0.5);
                    }
                }
            }
        }
    }

    // ============================
    // Game State Methods
    // ============================

    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
    }

    public void gameOver() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        if (slideTimeline != null) slideTimeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        if (gameOverPanel != null) gameOverPanel.setVisible(true);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());

        // Also show power-up animation
        effectsPanel.createPowerUpAnimation(gamePanel, "POWER-UP");
    }

    // ============================
    // Getters for game state
    // ============================

    public boolean isPaused() {
        return isPause.get();
    }

    public boolean isGameOver() {
        return isGameOver.get();
    }
}