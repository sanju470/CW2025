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
import javafx.scene.effect.Reflection;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * GuiController manages all GUI elements of the Tetris game.
 */
public class GuiController implements Initializable {

    @FXML private GridPane gamePanel;
    @FXML private GridPane brickPanel;
    @FXML private GridPane ghostPanel; // NEW
    @FXML private GridPane nextPiecePanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private BorderPane gameBoard;

    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;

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

    // Fixed size for the Next Piece Panel (max size of a Tetris piece is 4x4)
    private static final int PREVIEW_SIZE = 4;
    private static final double PREVIEW_CELL_SIZE = 20;


    @Override
    public void initialize(URL location, ResourceBundle resources) {

        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
        } catch (Exception ignored) {}

        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(ghostPanel);
        Objects.requireNonNull(nextPiecePanel);
        Objects.requireNonNull(groupNotification);
        Objects.requireNonNull(gameOverPanel);
        Objects.requireNonNull(menuGroup);

        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.requestFocus();

        Reflection reflection = new Reflection();
        reflection.setFraction(0.8);
        reflection.setTopOpacity(0.9);

        pauseOverlay = createPauseOverlay();

        startButton.setOnAction(e -> startGame());
        resumeButton.setOnAction(e -> resumeGame());
        quitButton.setOnAction(e -> quitGame());

        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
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

    private void handleKeyPressed(KeyEvent e) {
        if (e == null || eventListener == null) return;

        KeyCode code = e.getCode();

        if (code == KeyCode.P) { togglePause(); return; }
        if (code == KeyCode.N) { newGame(null); return; }

        if (isPause.get() || isGameOver.get()) return;

        switch (code) {
            case LEFT, A ->
                    refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
            case RIGHT, D ->
                    refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
            case UP, W, SHIFT ->
                    refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
            case DOWN, S ->
                    moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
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

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        System.exit(0);
    }

    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {

        if (timeline != null) timeline.stop();

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;

        cellSize = Math.min(
                gamePanel.getPrefWidth() / cols,
                gamePanel.getPrefHeight() / rows);

        initializeStaticBoard(boardMatrix);

        initializeBrickPanel(brick); // sets up both moving and ghost
        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        // Call initNextPieceView with the fixed size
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

        // MOVING BRICK
        rectangles = new Rectangle[rows][cols];
        brickPanel.getChildren().clear();

        // GHOST BRICK
        ghostRectangles = new Rectangle[rows][cols];
        ghostPanel.getChildren().clear();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {

                // moving brick
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(getFillColor(shape[r][c]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);

                // ghost brick
                Rectangle ghostRect = new Rectangle(cellSize, cellSize);
                ghostRect.setFill(getFillColor(shape[r][c]).deriveColor(0,1,1,0.2)); // 20% opacity
                ghostRect.setArcWidth(cellSize * 0.2);
                ghostRect.setArcHeight(cellSize * 0.2);
                ghostRectangles[r][c] = ghostRect;
                ghostPanel.add(ghostRect, c, r);
            }
        }
    }

    // FIX: Initialize the preview panel to a fixed size (4x4)
    public void initNextPieceView() {
        nextPiecePanel.getChildren().clear();
        previewMatrix = new Rectangle[PREVIEW_SIZE][PREVIEW_SIZE];

        for (int r = 0; r < PREVIEW_SIZE; r++) {
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                Rectangle rect = new Rectangle(PREVIEW_CELL_SIZE, PREVIEW_CELL_SIZE);
                rect.setArcWidth(PREVIEW_CELL_SIZE * 0.2);
                rect.setArcHeight(PREVIEW_CELL_SIZE * 0.2);
                rect.setFill(Color.TRANSPARENT); // Initialize to transparent
                previewMatrix[r][c] = rect;
                nextPiecePanel.add(rect, c, r);
            }
        }
    }

    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;

        int[][] data = nextBrick.getShape();

        // 1. Clear the entire preview matrix
        for (int r = 0; r < PREVIEW_SIZE; r++) {
            for (int c = 0; c < PREVIEW_SIZE; c++) {
                previewMatrix[r][c].setFill(Color.TRANSPARENT);
            }
        }

        // 2. Draw the piece onto the preview matrix
        // The loops must only go up to the dimensions of the piece data.
        for (int r = 0; r < data.length; r++) {
            // FIX: check the bounds of the inner array for jagged arrays,
            // though Tetris pieces are usually rectangular matrices.
            int pieceCols = data[r].length;
            for (int c = 0; c < pieceCols; c++) {
                // We rely on the fact that piece dimensions are <= PREVIEW_SIZE
                // No bounds check needed here since we only loop up to data.length/data[r].length
                if (r < PREVIEW_SIZE && c < PREVIEW_SIZE) {
                    previewMatrix[r][c].setFill(getFillColor(data[r][c]));
                }
            }
        }
    }

    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;

        int[][] shape = brick.getShape();

        // reinitialize if shape size changed
        if (rectangles == null || rectangles.length != shape.length || rectangles[0].length != shape[0].length) {
            initializeBrickPanel(brick);
        }

        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        // update moving brick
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

    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
    }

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
        // if needed later
    }

    // Changed return type to Color to allow deriveColor calls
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