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
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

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

    // Properties for game stats
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty score = new SimpleIntegerProperty(0);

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

    // Sliding key handling
    private boolean moveLeftPressed = false;
    private boolean moveRightPressed = false;
    private Timeline slideTimeline;
    private static final long SLIDE_INITIAL_DELAY_MS = 150;
    private static final long SLIDE_REPEAT_MS = 80;
    private long leftPressedAt = 0;
    private long rightPressedAt = 0;
    private long lastLeftRepeatAt = 0;
    private long lastRightRepeatAt = 0;

    // Particle effects
    private static final int PARTICLES_PER_CELL = 3;
    private static final int MAX_PARTICLES_ON_SCREEN = 80;
    private final Deque<javafx.scene.Node> particleQueue = new ConcurrentLinkedDeque<>();

    // Current board state - CRITICAL: This must always reflect the true state
    private int[][] currentBoardMatrix;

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

        // Bind stats labels
        if (levelLabel != null) levelLabel.textProperty().bind(level.asString("Level: %d"));
        if (scoreLabel != null) scoreLabel.textProperty().bind(score.asString("Score: %d"));
        if (levelLabelInternal != null) levelLabelInternal.textProperty().bind(level.asString());
        if (linesLabel != null) linesLabel.textProperty().bind(lines.asString());
        if (scoreLabelInternal != null) scoreLabelInternal.textProperty().bind(score.asString());

        // Setup input handling
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);
        gamePanel.requestFocus();

        // Initialize overlays
        pauseOverlay = createPauseOverlay();

        // Sliding key timeline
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

    // Public methods for external score/level updates
    public void updateScore(int s) {
        score.set(s);
    }

    public void updateLevel(int l) {
        level.set(l);
    }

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

    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;
        lines.set(lines.get() + cleared);

        int[] pts = {0, 40, 100, 300, 1200};
        score.set(score.get() + pts[Math.min(cleared, 4)] * level.get());

        level.set(lines.get() / 10 + 1);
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

    private void handleKeyPressed(KeyEvent e) {
        if (e == null || eventListener == null) return;
        KeyCode code = e.getCode();

        if (code == KeyCode.P) { togglePause(); e.consume(); return; }
        if (code == KeyCode.N) { newGame(); e.consume(); return; }

        if (isPause.get() || isGameOver.get()) { e.consume(); return; }

        switch (code) {
            case LEFT, A -> {
                if (!moveLeftPressed) {
                    moveLeftPressed = true;
                    leftPressedAt = System.currentTimeMillis();
                    lastLeftRepeatAt = 0;
                    refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
                }
            }
            case RIGHT, D -> {
                if (!moveRightPressed) {
                    moveRightPressed = true;
                    rightPressedAt = System.currentTimeMillis();
                    lastRightRepeatAt = 0;
                    refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
                }
            }
            case UP, W, SHIFT ->
                    refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
            case DOWN, S -> moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
        }
        e.consume();
    }

    private void handleKeyReleased(KeyEvent e) {
        if (e == null) return;
        KeyCode code = e.getCode();
        switch (code) {
            case LEFT, A -> { moveLeftPressed = false; leftPressedAt = 0; lastLeftRepeatAt = 0; }
            case RIGHT, D -> { moveRightPressed = false; rightPressedAt = 0; lastRightRepeatAt = 0; }
        }
    }

    private void handleSliding() {
        if (isPause.get() || isGameOver.get() || eventListener == null) return;
        long now = System.currentTimeMillis();

        if (moveLeftPressed) {
            long held = now - leftPressedAt;
            if (held >= SLIDE_INITIAL_DELAY_MS && (lastLeftRepeatAt == 0 || now - lastLeftRepeatAt >= SLIDE_REPEAT_MS)) {
                lastLeftRepeatAt = now;
                refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
            }
        }
        if (moveRightPressed) {
            long held = now - rightPressedAt;
            if (held >= SLIDE_INITIAL_DELAY_MS && (lastRightRepeatAt == 0 || now - lastRightRepeatAt >= SLIDE_REPEAT_MS)) {
                lastRightRepeatAt = now;
                refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
            }
        }
    }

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
        level.set(1);
        lines.set(0);
        score.set(0);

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

    /**
     * CRITICAL FIX: Enhanced initialization with proper board state management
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

        System.out.println("DEBUG: Board size=" + rows + "x" + cols +
                ", cellSize=" + cellSize +
                ", visibleRows=" + visibleRows);

        // CRITICAL: Store board state with deep copy BEFORE initializing display
        updateBoardMatrix(boardMatrix);

        // Initialize layers in correct order
        initializeStaticBoard(currentBoardMatrix); // Use currentBoardMatrix, not parameter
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

        // CRITICAL: Refresh board BEFORE refreshing brick
        refreshBoard(currentBoardMatrix);
        refreshBrick(brick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                _unused -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /**
     * CRITICAL: Add this method to properly update the current board matrix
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
     * Deep copy matrix to ensure we don't have reference issues
     */
    private int[][] deepCopyMatrix(int[][] original) {
        if (original == null) return null;
        int[][] copy = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = Arrays.copyOf(original[i], original[i].length);
        }
        return copy;
    }

    /**
     * LAYER 1: Initialize background grid with ZERO GAPS for perfect alignment
     * CRITICAL: Only creates rectangles for VISIBLE rows (skips hidden rows)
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

                // CRITICAL FIX: Initialize with actual board colors from currentBoardMatrix
                int logicalRow = r + HIDDEN_ROWS;
                if (logicalRow < matrix.length) {
                    int cellValue = matrix[logicalRow][c];
                    Color fillColor = getFillColor(cellValue);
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
     * LAYERS 2 & 3: Initialize brick and ghost panels with ZERO GAPS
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
                Color brickColor = getFillColor(shape[r][c]);
                rect.setFill(shape[r][c] != 0 ? brickColor : Color.TRANSPARENT);
                rect.setStroke(Color.BLACK);
                rect.setStrokeWidth(0.5);
                rect.setArcWidth(2);
                rect.setArcHeight(2);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);

                // Ghost brick (semi-transparent)
                Rectangle ghostRect = new Rectangle(cellSize, cellSize);
                Color ghostColor = getFillColor(shape[r][c]);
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

        // Draw next piece
        for (int r = 0; r < data.length; r++)
            for (int c = 0; c < data[r].length; c++)
                if (r < PREVIEW_SIZE && c < PREVIEW_SIZE && data[r][c] != 0)
                    previewMatrix[r][c].setFill(getFillColor(data[r][c]));
    }

    /**
     * CRITICAL FIX: Refresh brick with proper background preservation
     */
    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;
        int[][] shape = brick.getShape();

        // Reinitialize if shape size changed
        if (rectangles == null || rectangles.length != shape.length ||
                rectangles[0].length != shape[0].length) {
            initializeBrickPanel(brick);
        }

        // CRITICAL FIX: Always refresh background FIRST to ensure it's visible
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

        // Draw new brick
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0 && rectangles != null && r < rectangles.length && c < rectangles[r].length) {
                    Color brickColor = getFillColor(shape[r][c]);
                    rectangles[r][c].setFill(brickColor);
                }
            }
        }

        drawGhostPiece(brick);

        // CRITICAL: Ensure proper z-order
        if (ghostPanel != null) ghostPanel.toFront();
        if (brickPanel != null) brickPanel.toFront();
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
                    Color baseColor = getFillColor(shape[r][c]);
                    ghostRectangles[r][c].setFill(baseColor.deriveColor(0, 1, 1, 0.25));
                } else if (r < ghostRectangles.length && c < ghostRectangles[r].length) {
                    ghostRectangles[r][c].setFill(Color.TRANSPARENT);
                }
            }
        }
    }

    /**
     * CRITICAL FIX: Enhanced moveDown with proper board state management
     */
    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;
        DownData data = eventListener.onDownEvent(e);
        if (data == null) return;

        if (data.isLocked()) {
            // CRITICAL: Update board matrix BEFORE any visual operations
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

            // Spawn particles
            spawnLockParticles(data.getViewData());

            // Handle line clears
            List<Integer> clearedRows = (data.getClearRow() != null) ?
                    data.getClearRow().getClearedRows() : Collections.emptyList();

            onLinesCleared(clearedRows.size());

            if (!clearedRows.isEmpty()) {
                // Animate line clear
                for (int row : clearedRows) {
                    animateLineClear(row, newBoardMatrix);
                }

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
     * Add locked brick to background board
     * CRITICAL: Maps logical board coordinates to visual display coordinates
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
                            Color fillColor = getFillColor(typeId);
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
     * CRITICAL FIX: Enhanced refreshBoard with proper visibility management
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
                    Color fillColor = getFillColor(cellValue);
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

    /**
     * Spawn particle effects when brick locks
     */
    private void spawnLockParticles(ViewData brick) {
        if (brick == null || gamePanel == null) return;
        int[][] shape = brick.getShape();
        int x = brick.getX(), y = brick.getY();

        int visibleStartRow = HIDDEN_ROWS;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int br = y + r, bc = x + c;

                    // Skip particles for hidden rows
                    if (br < visibleStartRow) continue;

                    // Convert logical row to display row
                    int displayRow = br - HIDDEN_ROWS;

                    // Safety check
                    if (displayRow < 0 || displayRow >= displayMatrix.length) continue;

                    Color color = getFillColor(shape[r][c]);

                    for (int i = 0; i < PARTICLES_PER_CELL; i++) {
                        // Maintain particle limit
                        while (particleQueue.size() >= MAX_PARTICLES_ON_SCREEN) {
                            javafx.scene.Node old = particleQueue.pollFirst();
                            if (old != null) gamePanel.getChildren().remove(old);
                        }

                        // Create particle
                        Rectangle particle = new Rectangle(cellSize / 4.0, cellSize / 4.0, color);
                        particle.setTranslateX(bc * cellSize + Math.random() * cellSize);
                        particle.setTranslateY(displayRow * cellSize + Math.random() * cellSize);
                        particleQueue.addLast(particle);
                        gamePanel.getChildren().add(particle);

                        // Animate
                        TranslateTransition tt = new TranslateTransition(Duration.millis(220 + i * 15), particle);
                        tt.setByX((Math.random() - 0.5) * 20);
                        tt.setByY((Math.random() - 0.5) * 20);

                        FadeTransition ft = new FadeTransition(Duration.millis(220 + i * 15), particle);
                        ft.setFromValue(1);
                        ft.setToValue(0);

                        ParallelTransition pt = new ParallelTransition(tt, ft);
                        pt.setOnFinished(_evt -> {
                            particleQueue.remove(particle);
                            gamePanel.getChildren().remove(particle);
                        });
                        pt.play();
                    }
                }
            }
        }
    }

    /**
     * Animate line clear with scale and fade
     */
    private void animateLineClear(int row, int[][] boardMatrix) {
        if (displayMatrix == null || displayMatrix.length == 0 || boardMatrix == null) return;

        // Convert logical row to display row
        if (row < HIDDEN_ROWS) return;
        int displayRow = row - HIDDEN_ROWS;

        // Safety check
        if (displayRow < 0 || displayRow >= displayMatrix.length) return;

        List<Transition> transitions = new ArrayList<>();

        for (int c = 0; c < displayMatrix[0].length; c++) {
            Rectangle rect = displayMatrix[displayRow][c];
            if (rect == null) continue;

            if (rect.getFill() != Color.TRANSPARENT) {
                ScaleTransition st = new ScaleTransition(Duration.millis(200), rect);
                st.setToX(0.01);
                st.setToY(0.01);

                FadeTransition ft = new FadeTransition(Duration.millis(200), rect);
                ft.setToValue(0);

                ParallelTransition pt = new ParallelTransition(st, ft);
                transitions.add(pt);
            }
        }

        if (!transitions.isEmpty()) {
            ParallelTransition rowClear = new ParallelTransition();
            rowClear.getChildren().addAll(transitions);
            rowClear.play();
        }
    }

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

    public void newGame() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        if (slideTimeline != null) slideTimeline.stop();
        if (gameOverPanel != null) gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        level.set(1);
        lines.set(0);
        score.set(0);

        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        if (gamePanel != null) gamePanel.requestFocus();
        if (slideTimeline != null) slideTimeline.play();
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
    }

    private Color getFillColor(int v) {
        return switch (v) {
            case 0 -> Color.TRANSPARENT;
            case 1 -> Color.AQUA;
            case 2 -> Color.BLUEVIOLET;
            case 3 -> Color.DARKGREEN;
            case 4 -> Color.YELLOW;
            case 5 -> Color.RED;
            case 6 -> Color.BEIGE;
            case 7 -> Color.BURLYWOOD;
            default -> Color.WHITE;
        };
    }
}