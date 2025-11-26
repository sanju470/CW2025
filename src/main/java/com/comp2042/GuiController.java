package com.comp2042;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Reflection;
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
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * GuiController manages all GUI elements of the Tetris game.
 * Ensures per-brick color rendering and ghost transparency.
 */
public class GuiController implements Initializable {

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

    private Rectangle[][] displayMatrix;
    private Rectangle[][] rectangles;       // moving brick
    private Rectangle[][] ghostRectangles;  // ghost brick
    private Rectangle[][] previewMatrix;

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;
    private Group pauseOverlay;

    private static final int PREVIEW_SIZE = 4;
    private static final double PREVIEW_CELL_SIZE = 20;

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        // Load custom font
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

        applyWallGlow();
        initNextPieceLabelFont();

        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.requestFocus();

        pauseOverlay = createPauseOverlay();

        startButton.setOnAction(e -> startGame());
        resumeButton.setOnAction(e -> resumeGame());
        quitButton.setOnAction(e -> quitGame());

        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
    }

    private void initNextPieceLabelFont() {
        if (nextPieceLabel != null) {
            try {
                nextPieceLabel.setFont(Font.font("Orbitron", FontWeight.BOLD, 26));
                nextPieceLabel.setTextFill(Color.web("#00ffff"));
                nextPieceLabel.setEffect(new DropShadow(5, Color.web("#00ffff")));
            } catch (Exception ex) {
                nextPieceLabel.setFont(Font.font("Verdana", FontWeight.BOLD, 22));
                nextPieceLabel.setTextFill(Color.web("#00ffff"));
            }
        }
    }

    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle();
        bg.setFill(Color.rgb(0,0,0,0.5));
        bg.widthProperty().bind(gamePanel.widthProperty());
        bg.heightProperty().bind(gamePanel.heightProperty());

        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana", 48));
        pauseText.yProperty().bind(gamePanel.heightProperty().divide(2));
        pauseText.xProperty().bind(gamePanel.widthProperty().divide(2).subtract(80));

        overlay.getChildren().addAll(bg, pauseText);
        overlay.setVisible(false);
        gamePanel.getChildren().add(overlay);
        return overlay;
    }

    private void applyWallGlow() {
        DropShadow glow1 = new DropShadow(25, Color.MAGENTA);
        DropShadow glow2 = new DropShadow(40, Color.HOTPINK);
        glow1.setInput(glow2);
        gameBoard.setEffect(glow1);
    }

    private void handleKeyPressed(KeyEvent e) {
        if (e == null || eventListener == null) return;

        KeyCode code = e.getCode();
        if (code == KeyCode.P) { togglePause(); return; }
        if (code == KeyCode.N) { newGame(null); return; }

        if (isPause.get() || isGameOver.get()) return;

        switch (code) {
            case LEFT, A -> refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
            case RIGHT, D -> refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
            case UP, W, SHIFT -> refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
            case DOWN, S -> moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
        }

        e.consume();
    }

    public void togglePause() {
        if (isGameOver.get()) return;

        if (isPause.get()) {
            isPause.set(false);
            if (timeline != null) timeline.play();
            pauseOverlay.setVisible(false);
        } else {
            isPause.set(true);
            if (timeline != null) timeline.pause();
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

    private void resumeGame() { if (!isGameOver.get()) togglePause(); }

    private void quitGame() { System.exit(0); }

    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        if (timeline != null) timeline.stop();
        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        cellSize = Math.min(gamePanel.getPrefWidth() / cols, gamePanel.getPrefHeight() / rows);

        initializeStaticBoard(boardMatrix);
        initializeBrickPanel(brick);
        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        initNextPieceView();
        refreshNextPiece(nextBrick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                ae -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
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
                rect.setFill(Color.TRANSPARENT);
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                displayMatrix[r][c] = rect;
                gamePanel.add(rect, c, r);
            }
        }

        gamePanel.getChildren().add(pauseOverlay);
    }

    private void initializeBrickPanel(ViewData brick) {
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
                ghostRect.setFill(getFillColor(shape[r][c]).deriveColor(0,1,1,0.2));
                ghostRect.setArcWidth(cellSize * 0.2);
                ghostRect.setArcHeight(cellSize * 0.2);
                ghostRectangles[r][c] = ghostRect;
                ghostPanel.add(ghostRect, c, r);
            }
        }
    }

    public void initNextPieceView() {
        nextPiecePanel.getChildren().clear();
        previewMatrix = new Rectangle[PREVIEW_SIZE][PREVIEW_SIZE];

        for (int r = 0; r < PREVIEW_SIZE; r++) {
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                Rectangle rect = new Rectangle(PREVIEW_CELL_SIZE, PREVIEW_CELL_SIZE);
                rect.setArcWidth(PREVIEW_CELL_SIZE * 0.2);
                rect.setArcHeight(PREVIEW_CELL_SIZE * 0.2);
                rect.setFill(Color.TRANSPARENT);
                previewMatrix[r][c] = rect;
                nextPiecePanel.add(rect, c, r);
            }
        }
    }

    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;

        int[][] data = nextBrick.getShape();

        for (int r = 0; r < PREVIEW_SIZE; r++) {
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                previewMatrix[r][c].setFill(Color.TRANSPARENT);
            }
        }

        for (int r = 0; r < data.length; r++) {
            int pieceCols = data[r].length;
            for (int c = 0; c < pieceCols; c++) {
                if (r < PREVIEW_SIZE && c < PREVIEW_SIZE) {
                    previewMatrix[r][c].setFill(getFillColor(data[r][c]));
                }
            }
        }
    }

    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;

        int[][] shape = brick.getShape();

        if (rectangles == null || rectangles.length != shape.length || rectangles[0].length != shape[0].length) {
            initializeBrickPanel(brick);
        }

        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                rectangles[r][c].setFill(getFillColor(shape[r][c]));
            }
        }

        drawGhostPiece(brick);
    }

    private void updateBrickPanelPosition(ViewData brick) {
        brickPanel.setLayoutX(brick.getX() * cellSize);
        brickPanel.setLayoutY(brick.getY() * cellSize);
    }

    private void updateGhostPanelPosition(ViewData brick) {
        ghostPanel.setLayoutX(brick.getX() * cellSize);
        ghostPanel.setLayoutY(brick.getGhostY() * cellSize);
    }

    private void drawGhostPiece(ViewData brick) {
        int[][] shape = brick.getShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                ghostRectangles[r][c].setFill(getFillColor(shape[r][c]).deriveColor(0,1,1,0.2));
            }
        }
    }

    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;

        DownData data = eventListener.onDownEvent(e);

        refreshBrick(data.getViewData());
        refreshNextPiece(data.getNextBrickViewData());
        refreshGameBackground(data.getBoardMatrix());
    }

    public void refreshGameBackground(int[][] board) {
        for (int r = 0; r < board.length; r++) {
            for (int c = 0; c < board[r].length; c++) {
                displayMatrix[r][c].setFill(getFillColor(board[r][c]));
            }
        }
    }

    public void setEventListener(InputEventListener listener) { this.eventListener = listener; }

    public void gameOver() {
        if (timeline != null) timeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        gameOverPanel.setVisible(true);
        pauseOverlay.setVisible(false);
    }

    public void newGame(ActionEvent e) {
        if (timeline != null) timeline.stop();

        gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        if (eventListener != null) eventListener.createNewGame();

        isGameOver.set(false);
        isPause.set(false);
        pauseOverlay.setVisible(false);

        gamePanel.requestFocus();
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        // can bind later
    }

    /** Per-brick color mapping */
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
