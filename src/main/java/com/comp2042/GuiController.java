package com.comp2042;

import javafx.animation.*;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;
import javafx.animation.PauseTransition;

import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Fixed GuiController for Tetris:
 * - Fixed brick boundaries
 * - Fixed invisible bricks after landing
 * - Fixed line clear animation
 * - FINAL FIX: Ensured the moving brick panel is cleared when a new piece spawns.
 */
public class GuiController implements Initializable {

    private static final int HIDDEN_ROWS = 4;

    @FXML
    private GridPane gamePanel;
    @FXML
    private GridPane brickPanel;
    @FXML
    private GridPane ghostPanel;
    @FXML
    private GridPane nextPiecePanel;
    @FXML
    private Group groupNotification;
    @FXML
    private GameOverPanel gameOverPanel;
    @FXML
    private BorderPane gameBoard;

    @FXML
    private Group menuGroup;
    @FXML
    private Button startButton;
    @FXML
    private Button resumeButton;
    @FXML
    private Button quitButton;

    @FXML
    private Label nextPieceLabel;

    // Added FXML score & level labels per your request
    @FXML
    private Label scoreLabel;
    @FXML
    private Label levelLabel;
    @FXML
    private Label linesLabel;

    // --- ADDED: Public update methods as requested, despite property binding ---
    public void updateScore(int s) {
        if (scoreLabel != null) scoreLabel.setText("Score: " + s);
    }

    public void updateLevel(int l) {
        if (levelLabel != null) levelLabel.setText("Level: " + l);
    }
    // -------------------------------------------------------------------------

    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty score = new SimpleIntegerProperty(0);

    private Rectangle[][] displayMatrix;
    private Rectangle[][] rectangles;
    private Rectangle[][] ghostRectangles;
    private Rectangle[][] previewMatrix;

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;
    private Group pauseOverlay;

    private static final int PREVIEW_SIZE = 4;
    private static final double PREVIEW_CELL_SIZE = 20;

    // Sliding key flags
    private boolean moveLeftPressed = false;
    private boolean moveRightPressed = false;
    private Timeline slideTimeline;
    private static final long SLIDE_INITIAL_DELAY_MS = 150;
    private static final long SLIDE_REPEAT_MS = 80;
    private long leftPressedAt = 0;
    private long rightPressedAt = 0;
    private long lastLeftRepeatAt = 0;
    private long lastRightRepeatAt = 0;

    // Particle cap
    private static final int PARTICLES_PER_CELL = 3;
    private static final int MAX_PARTICLES_ON_SCREEN = 80;
    private final Deque<javafx.scene.Node> particleQueue = new ConcurrentLinkedDeque<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            URL orbitronUrl = getClass().getResource("/fonts/Orbitron-Bold.ttf");
            if (orbitronUrl != null) Font.loadFont(orbitronUrl.toExternalForm(), 26);
        } catch (Exception ignored) {
        }

        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(ghostPanel);
        Objects.requireNonNull(nextPiecePanel);
        Objects.requireNonNull(groupNotification);
        // Assuming GameOverPanel is defined elsewhere and is accessible
        // Objects.requireNonNull(gameOverPanel);
        Objects.requireNonNull(menuGroup);
        Objects.requireNonNull(gameBoard);

        // Bind the UI properties (fall back to local properties if external bindings not provided)
        levelLabel.textProperty().bind(level.asString());
        linesLabel.textProperty().bind(lines.asString());
        scoreLabel.textProperty().bind(score.asString());

        applyWallGlow();
        initNextPieceLabelFont();
        pauseOverlay = createPauseOverlay();

        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);
        gamePanel.requestFocus();

        slideTimeline = new Timeline(new KeyFrame(Duration.millis(16), _unused -> handleSliding()));
        slideTimeline.setCycleCount(Timeline.INDEFINITE);
        slideTimeline.play();

        startButton.setOnAction(_e -> startGame());
        resumeButton.setOnAction(_e -> resumeGame());
        quitButton.setOnAction(_e -> quitGame());

        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
    }

    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabel != null && levelProperty != null) levelLabel.textProperty().bind(levelProperty.asString());
    }

    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null) linesLabel.textProperty().bind(linesProperty.asString());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabel != null && scoreProperty != null) scoreLabel.textProperty().bind(scoreProperty.asString());
    }

    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;
        lines.set(lines.get() + cleared);

        int[] pts = {0, 40, 100, 300, 1200};
        score.set(score.get() + pts[Math.min(cleared, 4)] * level.get());

        level.set(lines.get() / 10 + 1);
    }

    private void handleKeyPressed(KeyEvent e) {
        if (e == null || eventListener == null) return;
        KeyCode code = e.getCode();

        if (code == KeyCode.P) {
            togglePause();
            e.consume();
            return;
        }
        if (code == KeyCode.N) {
            newGame();
            e.consume();
            return;
        }
        if (isPause.get() || isGameOver.get()) {
            e.consume();
            return;
        }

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
            default -> {
            }
        }
        e.consume();
    }

    private void handleKeyReleased(KeyEvent e) {
        if (e == null || eventListener == null) return;
        KeyCode code = e.getCode();
        switch (code) {
            case LEFT, A -> {
                moveLeftPressed = false;
                leftPressedAt = 0;
                lastLeftRepeatAt = 0;
            }
            case RIGHT, D -> {
                moveRightPressed = false;
                rightPressedAt = 0;
                lastRightRepeatAt = 0;
            }
            default -> {
            }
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

    private void initNextPieceLabelFont() {
        if (nextPieceLabel == null) return;
        try {
            nextPieceLabel.setFont(Font.font("Orbitron", FontWeight.BOLD, 26));
            nextPieceLabel.setTextFill(Color.web("#00ffff"));
            nextPieceLabel.setEffect(new DropShadow(5, Color.web("#00ffff")));
        } catch (Exception ex) {
            nextPieceLabel.setFont(Font.font("Verdana", FontWeight.BOLD, 22));
            nextPieceLabel.setTextFill(Color.web("#00ffff"));
        }
    }

    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle();
        bg.setFill(Color.rgb(0, 0, 0, 0.5));
        if (gamePanel != null) {
            bg.widthProperty().bind(gamePanel.widthProperty());
            bg.heightProperty().bind(gamePanel.heightProperty());
        }
        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana", 48));
        if (gamePanel != null) {
            pauseText.yProperty().bind(gamePanel.heightProperty().divide(2));
            pauseText.xProperty().bind(gamePanel.widthProperty().divide(2).subtract(80));
        }
        overlay.getChildren().addAll(bg, pauseText);
        overlay.setVisible(false);
        return overlay;
    }

    private void applyWallGlow() {
        DropShadow glow1 = new DropShadow(25, Color.MAGENTA);
        DropShadow glow2 = new DropShadow(40, Color.HOTPINK);
        glow1.setInput(glow2);
        if (gameBoard != null) gameBoard.setEffect(glow1);
    }

    public void togglePause() {
        if (isGameOver.get()) return;
        if (isPause.get()) {
            isPause.set(false);
            if (timeline != null) timeline.play();
            if (slideTimeline != null) slideTimeline.play();
            if (pauseOverlay != null) pauseOverlay.setVisible(false);
        } else {
            isPause.get(); // ensure property exists
            isPause.set(true);
            if (timeline != null) timeline.pause();
            if (slideTimeline != null) slideTimeline.pause();
            if (pauseOverlay != null) pauseOverlay.setVisible(true);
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
        if (gamePanel != null) gamePanel.requestFocus();
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        System.exit(0);
    }

    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        if (boardMatrix == null || boardMatrix.length == 0 || boardMatrix[0].length == 0) return;

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        double width = (gamePanel.getWidth() > 0) ? gamePanel.getWidth() : gamePanel.getPrefWidth();
        double height = (gamePanel.getHeight() > 0) ? gamePanel.getHeight() : gamePanel.getPrefHeight();
        cellSize = Math.min(width / cols, height / rows);
        if (cellSize <= 0) cellSize = 20;

        initializeStaticBoard(boardMatrix);
        initializeBrickPanel(brick);
        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        initNextPieceView();
        refreshNextPiece(nextBrick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                _unused -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void initializeStaticBoard(int[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0].length == 0) return;

        int rows = matrix.length;
        int cols = matrix[0].length;

        displayMatrix = new Rectangle[rows][cols];
        gamePanel.getChildren().clear();

        // Calculate cell size based on ACTUAL matrix dimensions
        double width = (gamePanel.getWidth() > 0) ? gamePanel.getWidth() : 300;
        double height = (gamePanel.getHeight() > 0) ? gamePanel.getHeight() : 600;

        // CRITICAL: Use matrix dimensions, not arbitrary values
        cellSize = Math.min(width / cols, height / rows);
        if (cellSize <= 0) cellSize = 20;

        System.out.println("=== BOARD INITIALIZATION ===");
        System.out.println("Matrix dimensions: " + rows + " x " + cols);
        System.out.println("Panel size: " + width + " x " + height);
        System.out.println("Cell size: " + cellSize);
        System.out.println("===========================");

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(getFillColor(matrix[r][c]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                rect.setStroke(Color.rgb(80, 80, 80, 0.3));
                rect.setStrokeWidth(1);

                displayMatrix[r][c] = rect;
                gamePanel.add(rect, c, r);
            }
        }

        if (pauseOverlay != null && !gamePanel.getChildren().contains(pauseOverlay))
            gamePanel.getChildren().add(pauseOverlay);
    }


    // --- START OF NEW/MODIFIED METHODS ---

    /**
     * Redraws the entire static game board based on the current board matrix.
     * This is crucial after line clears to show shifted blocks.
     *
     * @param boardMatrix The current state of the game board matrix.
     */
    private void refreshBoard(int[][] boardMatrix) {
        if (displayMatrix == null || boardMatrix == null) return;
        for (int r = 0; r < boardMatrix.length; r++) {
            for (int c = 0; c < boardMatrix[0].length; c++) {
                int cellValue = boardMatrix[r][c];
                Rectangle rect = displayMatrix[r][c];
                if (rect != null) {
                    Color fillColor = getFillColor(cellValue);
                    rect.setFill(fillColor);
                    rect.setOpacity(1.0); // Ensure visibility
                    rect.setScaleX(1); // Reset scale
                    rect.setScaleY(1); // Reset scale

                    // Enhanced visibility for filled cells
                    if (cellValue != 0) {
                        rect.setStroke(Color.WHITE); // Bright white border for filled cells
                        rect.setStrokeWidth(2);
                    } else {
                        rect.setStroke(Color.rgb(80, 80, 80, 0.3)); // Subtle border for empty cells
                        rect.setStrokeWidth(1);
                    }
                }
            }
        }
    }


    private void initializeBrickPanel(ViewData brick) {
        if (brick == null) return;
        int[][] shape = brick.getShape();
        int rows = shape.length;
        int cols = shape[0].length;

        rectangles = new Rectangle[rows][cols];
        brickPanel.getChildren().clear();

        ghostRectangles = new Rectangle[rows][cols];
        ghostPanel.getChildren().clear();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(Color.TRANSPARENT);
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                rect.setStroke(Color.rgb(80, 80, 80, 0.3)); // Add subtle border
                rect.setStrokeWidth(1);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);

                Rectangle ghostRect = new Rectangle(cellSize, cellSize);
                ghostRect.setFill(Color.TRANSPARENT);
                ghostRect.setArcWidth(cellSize * 0.2);
                ghostRect.setArcHeight(cellSize * 0.2);
                ghostRectangles[r][c] = ghostRect;
                ghostPanel.add(ghostRect, c, r);
            }
        }
    }

    public void initNextPieceView() {
        if (nextPiecePanel == null) return;
        nextPiecePanel.getChildren().clear();
        previewMatrix = new Rectangle[PREVIEW_SIZE][PREVIEW_SIZE];

        for (int r = 0; r < PREVIEW_SIZE; r++)
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                Rectangle rect = new Rectangle(PREVIEW_CELL_SIZE, PREVIEW_CELL_SIZE);
                rect.setArcWidth(PREVIEW_CELL_SIZE * 0.2);
                rect.setArcHeight(PREVIEW_CELL_SIZE * 0.2);
                rect.setFill(Color.TRANSPARENT);
                previewMatrix[r][c] = rect;
                nextPiecePanel.add(rect, c, r);
            }
    }

    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;
        int[][] data = nextBrick.getShape();

        for (Rectangle[] row : previewMatrix)
            for (Rectangle rect : row) rect.setFill(Color.TRANSPARENT);

        for (int r = 0; r < data.length; r++)
            for (int c = 0; c < data[r].length; c++)
                if (r < PREVIEW_SIZE && c < PREVIEW_SIZE)
                    previewMatrix[r][c].setFill(getFillColor(data[r][c]));
    }

    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;
        int[][] shape = brick.getShape();

        if (rectangles == null || rectangles.length != shape.length || rectangles[0].length != shape[0].length)
            initializeBrickPanel(brick);

        // --- CORE FIX: Clear the old piece's visuals on the brickPanel ---
        if (rectangles != null) {
            for (Rectangle[] row : rectangles)
                for (Rectangle rect : row)
                    if (rect != null) rect.setFill(Color.TRANSPARENT);
        }
        // -----------------------------------------------------------------

        if (ghostRectangles != null) {
            for (int r = 0; r < ghostRectangles.length; r++)
                for (int c = 0; c < ghostRectangles[r].length; c++)
                    ghostRectangles[r][c].setFill(Color.TRANSPARENT);
        }

        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        for (int r = 0; r < shape.length; r++)
            for (int c = 0; c < shape[r].length; c++)
                if (shape[r][c] != 0) // Only set color if the cell is part of the brick
                    rectangles[r][c].setFill(getFillColor(shape[r][c]));

        drawGhostPiece(brick);
    }

    private void updateBrickPanelPosition(ViewData brick) {
        if (brickPanel == null || brick == null || displayMatrix == null) return;

        int boardCols = displayMatrix[0].length;
        int totalRows = displayMatrix.length;

        int[][] shape = brick.getShape();
        int shapeWidth = shape[0].length;
        int shapeHeight = shape.length;

        int x = brick.getX();
        int y = brick.getY();

        // REMOVED CLAMPING - let the piece render wherever it actually is
        // The collision detection in SimpleBoard already prevents invalid positions

        brickPanel.setLayoutX(x * cellSize);
        brickPanel.setLayoutY(y * cellSize);
    }

    private void updateGhostPanelPosition(ViewData brick) {
        if (ghostPanel == null || brick == null || displayMatrix == null) return;

        int x = brick.getX();
        int ghostY = brick.getGhostY();

        ghostPanel.setLayoutX(x * cellSize);
        ghostPanel.setLayoutY(ghostY * cellSize);
    }

    private void drawGhostPiece(ViewData brick) {
        if (brick == null || ghostRectangles == null) return;
        int[][] shape = brick.getShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (r < ghostRectangles.length && c < ghostRectangles[r].length) {
                    if (shape[r][c] != 0) {
                        Color base = getFillColor(shape[r][c]);
                        ghostRectangles[r][c].setFill(base.deriveColor(0, 1, 1, 0.20));
                    } else {
                        ghostRectangles[r][c].setFill(Color.TRANSPARENT);
                    }
                }
            }
        }
    }

    // Replace your moveDown method with this:
    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;
        DownData data = eventListener.onDownEvent(e);
        if (data == null) return;

        if (data.isLocked()) {
            // CRITICAL FIX: Lock brick FIRST, THEN animate
            addLockedBrickToBoard(data.getViewData(), data.getBoardMatrix());

            // Clear the moving brick panel immediately
            if (rectangles != null) {
                for (Rectangle[] row : rectangles) {
                    for (Rectangle rect : row) {
                        if (rect != null) rect.setFill(Color.TRANSPARENT);
                    }
                }
            }

            spawnLockParticles(data.getViewData());
            List<Integer> clearedRows = (data.getClearRow() != null) ?
                    data.getClearRow().getClearedRows() : Collections.emptyList();

            onLinesCleared(clearedRows.size());

            if (!clearedRows.isEmpty()) {
                // Animate line clear AFTER locking
                for (int row : clearedRows) {
                    animateLineClear(row, data.getBoardMatrix());
                }

                // Wait for animation to complete, THEN refresh and spawn
                PauseTransition delay = new PauseTransition(Duration.millis(250));
                delay.setOnFinished(_evt -> {
                    refreshBoard(data.getBoardMatrix());
                    ViewData nextBrick = eventListener.spawnNextPiece();
                    refreshBrick(nextBrick);
                    refreshNextPiece(nextBrick);
                });
                delay.play();
            } else {
                // No lines cleared - spawn immediately
                ViewData nextBrick = eventListener.spawnNextPiece();
                refreshBrick(nextBrick);
                refreshNextPiece(nextBrick);
            }

        } else {
            refreshBrick(data.getViewData());
        }
    }

    private void addLockedBrickToBoard(ViewData brick, int[][] boardMatrix) {
        if (brick == null || boardMatrix == null || displayMatrix == null) return;

        int[][] shape = brick.getShape();
        int x = brick.getX();
        int y = brick.getY();

        System.out.println("=== LOCKING BRICK (GuiController) ===");
        System.out.println("Brick position: (" + x + ", " + y + ")");
        System.out.println("Brick type: " + brick.getBrickType());
        System.out.println("Board matrix size: " + boardMatrix.length + "x" + boardMatrix[0].length);
        System.out.println("Display matrix size: " + displayMatrix.length + "x" + displayMatrix[0].length);

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int br = y + r;
                    int bc = x + c;

                    // Validate bounds
                    if (br >= 0 && br < boardMatrix.length &&
                            bc >= 0 && bc < boardMatrix[0].length) {

                        // The boardMatrix should already have the correct type from SimpleBoard
                        int typeId = boardMatrix[br][bc];

                        // Update visual representation
                        Rectangle rect = displayMatrix[br][bc];
                        if (rect != null) {
                            Color fillColor = getFillColor(typeId);

                            rect.setFill(fillColor);
                            rect.setOpacity(1.0);
                            rect.setStroke(Color.WHITE);
                            rect.setStrokeWidth(2.0);
                            rect.setVisible(true);
                            rect.toFront();

                            System.out.println("  GUI locked cell [" + br + "][" + bc +
                                    "] = type " + typeId + " -> " + fillColor);
                        }
                    }
                }
            }
        }
        System.out.println("======================================");
    }

    public void debugBoardDimensions() {
        System.out.println("=== BOARD DIMENSIONS DEBUG ===");
        System.out.println("GamePanel size: " + gamePanel.getWidth() + " x " + gamePanel.getHeight());
        System.out.println("Cell size: " + cellSize);
        if (displayMatrix != null) {
            System.out.println("Display matrix: " + displayMatrix.length + " rows x " +
                    displayMatrix[0].length + " cols");
            System.out.println("Calculated board size: " + (displayMatrix[0].length * cellSize) +
                    " x " + (displayMatrix.length * cellSize));
        }
        System.out.println("==============================");
    }


    private void spawnLockParticles(ViewData brick) {
        if (brick == null || gamePanel == null) return;
        int[][] shape = brick.getShape();
        int x = brick.getX(), y = brick.getY();

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int br = y + r, bc = x + c;
                    Color color = getFillColor(shape[r][c]);

                    for (int i = 0; i < PARTICLES_PER_CELL; i++) {
                        // Ensure particle limit
                        while (particleQueue.size() >= MAX_PARTICLES_ON_SCREEN) {
                            javafx.scene.Node old = particleQueue.pollFirst();
                            if (old != null) gamePanel.getChildren().remove(old);
                        }

                        // Create particle
                        Rectangle particle = new Rectangle(cellSize / 4.0, cellSize / 4.0, color);
                        particle.setTranslateX(bc * cellSize + Math.random() * (cellSize - particle.getWidth()));
                        particle.setTranslateY(br * cellSize + Math.random() * (cellSize - particle.getHeight()));
                        particleQueue.addLast(particle);
                        gamePanel.getChildren().add(particle);

                        // Animation
                        TranslateTransition tt = new TranslateTransition(Duration.millis(220 + i * 15), particle);
                        tt.setByX((Math.random() - 0.5) * 20); // slightly smaller spread
                        tt.setByY((Math.random() - 0.5) * 20);

                        FadeTransition ft = new FadeTransition(Duration.millis(220 + i * 15), particle);
                        ft.setFromValue(1);
                        ft.setToValue(0);

                        ParallelTransition pt = new ParallelTransition(tt, ft);
                        pt.setOnFinished(evt -> {
                            particleQueue.remove(particle);
                            gamePanel.getChildren().remove(particle);
                        });
                        pt.play();
                    }
                }
            }
        }
    }


    private void animateLineClear(int row, int[][] boardMatrix) {
        if (displayMatrix == null || displayMatrix.length == 0 || boardMatrix == null) return;

        List<Transition> transitions = new ArrayList<>();

        for (int c = 0; c < displayMatrix[0].length; c++) {
            Rectangle rect = displayMatrix[row][c];
            if (rect == null) continue;

            // Animate only cells that have content (i.e., not transparent background)
            if (rect.getFill() != Color.TRANSPARENT) {
                // Ensure the animation is applied to the currently visible block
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
        // The reset and redraw (filling with transparent or new color) is handled by refreshBoard after the animation finishes.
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
        // NotificationPanel needs to be available in the package
        // NotificationPanel n = new NotificationPanel("POWER-UP!");
        // groupNotification.getChildren().add(n);
        // n.showScore(groupNotification.getChildren());
    }

    private Color getFillColor(int v) {
        return switch (v) {
            case 0 -> Color.TRANSPARENT;
            case 1 -> Color.YELLOW;   // O-piece
            case 2 -> Color.CYAN;     // I-piece
            case 3 -> Color.PURPLE;   // T-piece
            case 4 -> Color.LIME;     // S-piece
            case 5 -> Color.RED;      // Z-piece
            case 6 -> Color.BLUE;     // J-piece
            case 7 -> Color.ORANGE;   // L-piece
            default -> Color.WHITE;
        };
    }
}