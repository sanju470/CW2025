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

import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Fully fixed GuiController for Tetris:
 * - Brick and ghost clamping
 * - Hidden rows respected
 * - Slide input improved
 * - Particle cap retained
 * - Score, lines, and level updates
 */
public class GuiController implements Initializable {

    private static final int HIDDEN_ROWS = 4;

    @FXML private GridPane gamePanel;
    @FXML private GridPane brickPanel;
    @FXML private GridPane ghostPanel;
    @FXML private GridPane nextPiecePanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private BorderPane gameBoard;

    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;

    @FXML private Label nextPieceLabel;
    @FXML private Label levelLabel;
    @FXML private Label linesLabel;
    @FXML private Label scoreLabel;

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
        } catch (Exception ignored) {}

        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(ghostPanel);
        Objects.requireNonNull(nextPiecePanel);
        Objects.requireNonNull(groupNotification);
        Objects.requireNonNull(gameOverPanel);
        Objects.requireNonNull(menuGroup);
        Objects.requireNonNull(gameBoard);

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

        // Standard Tetris scoring for 1, 2, 3, or 4 lines (pts is a placeholder array for values 0-4)
        int[] pts = {0, 40, 100, 300, 1200};
        // Use Math.min(cleared, 4) to ensure we don't go out of bounds if more than 4 lines are somehow cleared
        score.set(score.get() + pts[Math.min(cleared, 4)] * level.get());

        // Level up every 10 lines
        level.set(lines.get() / 10 + 1);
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
            case UP, W, SHIFT -> refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
            case DOWN, S -> moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
            default -> {}
        }
        e.consume();
    }

    private void handleKeyReleased(KeyEvent e) {
        if (e == null || eventListener == null) return;
        KeyCode code = e.getCode();
        switch (code) {
            case LEFT, A -> { moveLeftPressed = false; leftPressedAt = 0; lastLeftRepeatAt = 0; }
            case RIGHT, D -> { moveRightPressed = false; rightPressedAt = 0; lastRightRepeatAt = 0; }
            default -> {}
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
        bg.setFill(Color.rgb(0,0,0,0.5));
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
            isPause.set(true);
            if (timeline != null) timeline.pause();
            if (slideTimeline != null) slideTimeline.pause();
            if (pauseOverlay != null) pauseOverlay.setVisible(true);
        }
    }

    private void startGame() {
        level.set(1); lines.set(0); score.set(0);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isPause.set(false); isGameOver.set(false);
        if (eventListener != null) eventListener.createNewGame();
        if (gamePanel != null) gamePanel.requestFocus();
    }

    private void resumeGame() { if (!isGameOver.get()) togglePause(); }

    private void quitGame() { System.exit(0); }

    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        if (timeline != null) { timeline.stop(); timeline = null; }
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
        int rows = matrix.length;
        int cols = matrix[0].length;
        displayMatrix = new Rectangle[rows][cols];
        gamePanel.getChildren().clear();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(getFillColor(matrix[r][c]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                displayMatrix[r][c] = rect;
                gamePanel.add(rect, c, r);
            }
        }

        if (pauseOverlay != null && !gamePanel.getChildren().contains(pauseOverlay))
            gamePanel.getChildren().add(pauseOverlay);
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
                rect.setFill(getFillColor(shape[r][c]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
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

        if (ghostRectangles != null) {
            for (int r = 0; r < ghostRectangles.length; r++)
                for (int c = 0; c < ghostRectangles[r].length; c++)
                    ghostRectangles[r][c].setFill(Color.TRANSPARENT);
        }

        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        for (int r = 0; r < shape.length; r++)
            for (int c = 0; c < shape[r].length; c++)
                rectangles[r][c].setFill(getFillColor(shape[r][c]));

        drawGhostPiece(brick);
    }

    private void updateBrickPanelPosition(ViewData brick) {
        if (brickPanel == null || brick == null || displayMatrix == null) return;
        int boardCols = displayMatrix[0].length;
        int totalRows = displayMatrix.length;

        int[][] shape = brick.getShape();
        int shapeWidth = Arrays.stream(shape).mapToInt(row -> row != null ? row.length : 0).max().orElse(0);
        int shapeHeight = shape.length;

        // Clamp X between 0 and board width - shape width
        int x = Math.max(0, Math.min(brick.getX(), boardCols - shapeWidth));
        // Clamp Y between -HIDDEN_ROWS (spawn area) and total rows - shape height
        int y = Math.max(-HIDDEN_ROWS, Math.min(brick.getY(), totalRows - shapeHeight));

        brickPanel.setLayoutX(x * cellSize);
        brickPanel.setLayoutY(y * cellSize);
    }

    private void updateGhostPanelPosition(ViewData brick) {
        if (ghostPanel == null || brick == null || displayMatrix == null) return;
        int boardCols = displayMatrix[0].length;
        int totalRows = displayMatrix.length;

        int[][] shape = brick.getShape();
        int shapeWidth = Arrays.stream(shape).mapToInt(row -> row != null ? row.length : 0).max().orElse(0);
        int shapeHeight = shape.length;

        // Clamp X between 0 and board width - shape width
        int x = Math.max(0, Math.min(brick.getX(), boardCols - shapeWidth));
        // Clamp Ghost Y between -HIDDEN_ROWS (spawn area) and total rows - shape height
        int ghostY = Math.max(-HIDDEN_ROWS, Math.min(brick.getGhostY(), totalRows - shapeHeight));

        ghostPanel.setLayoutX(x * cellSize);
        ghostPanel.setLayoutY(ghostY * cellSize);
    }

    private void drawGhostPiece(ViewData brick) {
        if (brick == null || ghostRectangles == null) return;
        int[][] shape = brick.getShape();
        for (int r = 0; r < shape.length; r++)
            for (int c = 0; c < shape[r].length; c++)
                ghostRectangles[r][c].setFill(shape[r][c] != 0 ? getFillColor(shape[r][c]).deriveColor(0,1,1,0.2) : Color.TRANSPARENT);
    }

    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return; // FIX: Changed 'eventListener' to 'eventListener == null' for correct check
        DownData data = eventListener.onDownEvent(e);
        if (data == null) return;

        if (data.isLocked()) {
            addLockedBrickToBoard(data.getViewData(), data.getBoardMatrix());
            spawnLockParticles(data.getViewData());
            List<Integer> clearedRows = (data.getClearRow() != null) ? data.getClearRow().getClearedRows() : Collections.emptyList();

            onLinesCleared(clearedRows.size());

            for (int row : clearedRows) animateLineClear(row);
            ViewData nextBrick = eventListener.spawnNextPiece();
            refreshBrick(nextBrick);
            refreshNextPiece(nextBrick);
        } else {
            refreshBrick(data.getViewData());
        }
    }

    private void addLockedBrickToBoard(ViewData brick, int[][] boardMatrix) {
        if (brick == null || boardMatrix == null || displayMatrix == null) return;
        int[][] shape = brick.getShape();
        int x = brick.getX(), y = brick.getY();
        for (int r = 0; r < shape.length; r++)
            for (int c = 0; c < shape[r].length; c++)
                if (shape[r][c] != 0) {
                    int br = y + r, bc = x + c;
                    if (br >= 0 && br < boardMatrix.length && bc >= 0 && bc < boardMatrix[0].length) {
                        boardMatrix[br][bc] = shape[r][c];
                        if (displayMatrix[br][bc] != null) {
                            displayMatrix[br][bc].setFill(getFillColor(shape[r][c]));
                            displayMatrix[br][bc].setOpacity(1.0);
                        }
                    }
                }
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
                        if (particleQueue.size() >= MAX_PARTICLES_ON_SCREEN) {
                            javafx.scene.Node old = particleQueue.pollFirst();
                            if (old != null) gamePanel.getChildren().remove(old);
                        }
                        Rectangle particle = new Rectangle(cellSize/4.0, cellSize/4.0, color);
                        particle.setTranslateX(bc * cellSize + Math.random()*cellSize);
                        particle.setTranslateY(br * cellSize + Math.random()*cellSize);
                        particleQueue.addLast(particle);
                        gamePanel.getChildren().add(particle);

                        TranslateTransition tt = new TranslateTransition(Duration.millis(220 + i*15), particle);
                        tt.setByX((Math.random()-0.5)*30);
                        tt.setByY((Math.random()-0.5)*30);
                        FadeTransition ft = new FadeTransition(Duration.millis(220 + i*15), particle);
                        ft.setFromValue(1);
                        ft.setToValue(0);
                        ParallelTransition pt = new ParallelTransition(tt, ft);
                        pt.setOnFinished(_evt -> { gamePanel.getChildren().remove(particle); particleQueue.remove(particle); });
                        pt.play();
                    }
                }
            }
        }
    }

    private void animateLineClear(int row) {
        if (displayMatrix == null || displayMatrix.length == 0) return;
        for (int c = 0; c < displayMatrix[0].length; c++) {
            Rectangle rect = displayMatrix[row][c];
            if (rect == null) continue;
            ScaleTransition st = new ScaleTransition(Duration.millis(200), rect);
            st.setToX(0); st.setToY(0);
            FadeTransition ft = new FadeTransition(Duration.millis(200), rect);
            ft.setToValue(0);
            ParallelTransition pt = new ParallelTransition(st, ft);
            pt.setOnFinished(_evt -> { rect.setFill(Color.TRANSPARENT); rect.setScaleX(1); rect.setScaleY(1); rect.setOpacity(1); });
            pt.play();
        }
    }

    public void setEventListener(InputEventListener listener) { this.eventListener = listener; }

    public void gameOver() {
        if (timeline != null) { timeline.stop(); timeline = null; }
        if (slideTimeline != null) slideTimeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        gameOverPanel.setVisible(true);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
    }

    public void newGame() {
        if (timeline != null) { timeline.stop(); timeline = null; }
        if (slideTimeline != null) slideTimeline.stop();
        gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        level.set(1); lines.set(0); score.set(0);

        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        if (gamePanel != null) gamePanel.requestFocus();
        if (slideTimeline != null) slideTimeline.play();
    }

    public void showPowerUpActivated() {
        // NotificationPanel is assumed to be an existing class in the package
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