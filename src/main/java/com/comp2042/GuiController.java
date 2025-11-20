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
import javafx.scene.paint.Paint;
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
 * Handles key input, updates moving bricks, static grid, notifications, pause logic, and menu.
 */
public class GuiController implements Initializable {

    @FXML private GridPane gamePanel;
    @FXML private GridPane brickPanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private BorderPane gameBoard;

    // Menu overlay
    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;

    private Rectangle[][] displayMatrix;
    private Rectangle[][] rectangles;

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;
    private Group pauseOverlay;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load custom font
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
        } catch (Exception ignored) {}

        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(groupNotification);
        Objects.requireNonNull(gameOverPanel);
        Objects.requireNonNull(menuGroup);

        // Key input
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.requestFocus();

        // Reflection effect (aesthetic)
        Reflection reflection = new Reflection();
        reflection.setFraction(0.8);
        reflection.setTopOpacity(0.9);
        reflection.setTopOffset(-12);

        // Initialize pause overlay
        pauseOverlay = createPauseOverlay();

        // Menu button handlers
        startButton.setOnAction(e -> startGame());
        resumeButton.setOnAction(e -> resumeGame());
        quitButton.setOnAction(e -> quitGame());

        // Initially show menu
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
    }

    /* ============================================================
       PAUSE OVERLAY
    ============================================================ */
    private Group createPauseOverlay() {
        Group overlay = new Group();

        Rectangle background = new Rectangle();
        background.setFill(Color.rgb(0,0,0,0.5));
        background.widthProperty().bind(gamePanel.widthProperty());
        background.heightProperty().bind(gamePanel.heightProperty());

        Text pauseText = new Text("PAUSED");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font("Verdana",48));
        pauseText.xProperty().bind(gamePanel.widthProperty().subtract(pauseText.getLayoutBounds().getWidth()).divide(2));
        pauseText.yProperty().bind(gamePanel.heightProperty().divide(2));

        overlay.getChildren().addAll(background, pauseText);
        overlay.setVisible(false);
        gamePanel.getChildren().add(overlay);
        return overlay;
    }

    /* ============================================================
       KEY HANDLING
    ============================================================ */
    private void handleKeyPressed(KeyEvent e) {
        if (e == null) return;
        KeyCode code = e.getCode();
        System.out.println("[DEBUG] Key Pressed: " + code);

        if (code == KeyCode.P) { togglePause(); e.consume(); return; }
        if (code == KeyCode.N) { newGame(null); e.consume(); return; }

        if (!isPause.get() && !isGameOver.get() && eventListener != null) {
            switch (code) {
                case LEFT, A -> refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
                case RIGHT, D -> refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
                case UP, W, SHIFT -> refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
                case DOWN, S -> moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
                default -> {}
            }
            e.consume();
        }
    }

    /* ============================================================
       PAUSE TOGGLE
    ============================================================ */
    public void togglePause() {
        if (isGameOver.get()) return;

        if (isPause.get()) {
            isPause.set(false);
            if (timeline != null) timeline.play();
            pauseOverlay.setVisible(false);
            System.out.println("[DEBUG] Game Resumed");
        } else {
            isPause.set(true);
            if (timeline != null) timeline.pause();
            pauseOverlay.setVisible(true);
            System.out.println("[DEBUG] Game Paused");
        }
    }

    /* ============================================================
       MENU BUTTON ACTIONS
    ============================================================ */
    private void startGame() {
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        if (eventListener != null) eventListener.createNewGame();
        isPause.set(false);
        isGameOver.set(false);
        pauseOverlay.setVisible(false);
        gamePanel.requestFocus();
        if (timeline != null) timeline.play();
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        System.exit(0);
    }

    /* ============================================================
       INITIALIZE GAME VIEW
    ============================================================ */
    public void initGameView(int[][] boardMatrix, ViewData brick) {
        if (timeline != null) timeline.stop();

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        cellSize = Math.min(gamePanel.getPrefWidth() / cols, gamePanel.getPrefHeight() / rows);

        initializeStaticBoard(boardMatrix);
        initializeBrickPanel(brick);
        updateBrickPanelPosition(brick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                ae -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void initializeStaticBoard(int[][] boardMatrix) {
        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;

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
        int bRows = brick.getBrickData().length;
        int bCols = brick.getBrickData()[0].length;

        rectangles = new Rectangle[bRows][bCols];
        brickPanel.getChildren().clear();

        for (int r = 0; r < bRows; r++) {
            for (int c = 0; c < bCols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(getFillColor(brick.getBrickData()[r][c]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);
            }
        }
    }

    private Paint getFillColor(int v) {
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

    private void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;

        int[][] data = brick.getBrickData();
        if (rectangles == null || rectangles.length != data.length || rectangles[0].length != data[0].length) {
            initializeBrickPanel(brick);
        }

        updateBrickPanelPosition(brick);

        for (int r = 0; r < data.length; r++) {
            for (int c = 0; c < data[r].length; c++) {
                setRectangleData(data[r][c], rectangles[r][c]);
            }
        }
    }

    private void updateBrickPanelPosition(ViewData brick) {
        double baseX = gamePanel.getLayoutX();
        double baseY = gamePanel.getLayoutY();
        brickPanel.setLayoutX(baseX + brick.getxPosition() * cellSize);
        brickPanel.setLayoutY(baseY + brick.getyPosition() * cellSize);
    }

    private void setRectangleData(int v, Rectangle rect) {
        rect.setFill(getFillColor(v));
        rect.setArcWidth(cellSize * 0.2);
        rect.setArcHeight(cellSize * 0.2);
    }

    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;

        DownData data = eventListener.onDownEvent(e);
        ViewData viewData = data.getViewData();

        if (rectangles == null || rectangles.length != viewData.getBrickData().length ||
                rectangles[0].length != viewData.getBrickData()[0].length) {
            initializeBrickPanel(viewData);
        }

        refreshBrick(viewData);
        refreshGameBackground(data.getBoardMatrix());
        gamePanel.requestFocus();
    }

    public void refreshGameBackground(int[][] board) {
        if (board == null || displayMatrix == null) return;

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
        gameOverPanel.setVisible(true);
        menuGroup.setVisible(true);   // show menu on game over
        gameBoard.setVisible(false);
        isGameOver.set(true);
        pauseOverlay.setVisible(false);
    }

    public void newGame(ActionEvent e) {
        if (timeline != null) timeline.stop();
        gameOverPanel.setVisible(false);
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);

        if (eventListener != null) eventListener.createNewGame();

        isPause.set(false);
        isGameOver.set(false);
        pauseOverlay.setVisible(false);
        gamePanel.requestFocus();

        if (timeline != null) timeline.play();
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        // Optional: bind to score UI element
    }
}
