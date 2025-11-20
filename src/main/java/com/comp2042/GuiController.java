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
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

public class GuiController implements Initializable {

    @FXML private GridPane gamePanel;      // STATIC grid layer (background)
    @FXML private GridPane brickPanel;     // MOVING bricks layer
    @FXML private Group groupNotification; // Overlay
    @FXML private GameOverPanel gameOverPanel;
    @FXML private BorderPane gameBoard;

    private Rectangle[][] displayMatrix;
    private Rectangle[][] rectangles;

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load digital font
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
        } catch (Exception ignored) {}

        Objects.requireNonNull(gamePanel);
        Objects.requireNonNull(brickPanel);
        Objects.requireNonNull(groupNotification);
        Objects.requireNonNull(gameOverPanel);

        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.requestFocus();

        gameOverPanel.setVisible(false);

        // Reflection effect
        Reflection reflection = new Reflection();
        reflection.setFraction(0.8);
        reflection.setTopOpacity(0.9);
        reflection.setTopOffset(-12);
    }

    /* ============================================================
       KEY HANDLING WITH DEBUG LOGGING
       ============================================================ */
    private void handleKeyPressed(KeyEvent e) {
        if (e == null) return;

        KeyCode code = e.getCode();
        System.out.println("[DEBUG] Key Pressed: " + code); // <-- Debug log

        if (!isPause.get() && !isGameOver.get() && eventListener != null) {
            switch (code) {
                case LEFT, A -> {
                    System.out.println("[DEBUG] LEFT key pressed");
                    refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
                }
                case RIGHT, D -> {
                    System.out.println("[DEBUG] RIGHT key pressed");
                    refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
                }
                case UP, W -> {
                    System.out.println("[DEBUG] ROTATE key pressed");
                    refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
                }
                case DOWN, S -> {
                    System.out.println("[DEBUG] DOWN key pressed");
                    moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
                }
                default -> { }
            }
            e.consume();
        }

        if (code == KeyCode.N) {
            System.out.println("[DEBUG] N key pressed: starting new game");
            newGame(null);
        }
    }

    /* ============================================================
       INITIALIZE GAME VIEW
       ============================================================ */
    public void initGameView(int[][] boardMatrix, ViewData brick) {
        if (timeline != null) timeline.stop();

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;

        cellSize = Math.min(gamePanel.getPrefWidth() / cols, gamePanel.getPrefHeight() / rows);

        // STATIC GRID LAYER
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

        // MOVING BRICK LAYER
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

        updateBrickPanelPosition(brick);

        // AUTODROP LOOP
        timeline = new Timeline(new KeyFrame(Duration.millis(400), ae -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /* ============================================================
       COLOR MAP
       ============================================================ */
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

    /* ============================================================
       UPDATE MOVING BRICK
       ============================================================ */
    private void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;

        updateBrickPanelPosition(brick);

        int[][] data = brick.getBrickData();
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

    /* ============================================================
       BRICK DROP
       ============================================================ */
    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;

        System.out.println("[DEBUG] moveDown triggered: " + e.getEventSource());
        DownData data = eventListener.onDownEvent(e);
        refreshBrick(data.getViewData());

        // refresh background after brick moves
        refreshGameBackground(data.getBoardMatrix());

        gamePanel.requestFocus();
    }

    /* ============================================================
       REFRESH GAME BACKGROUND
       ============================================================ */
    public void refreshGameBackground(int[][] board) {
        if (board == null || displayMatrix == null) return;

        for (int r = 0; r < board.length; r++) {
            for (int c = 0; c < board[r].length; c++) {
                displayMatrix[r][c].setFill(getFillColor(board[r][c]));
            }
        }
    }

    /* ============================================================
       EVENTS
       ============================================================ */
    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
    }

    public void gameOver() {
        if (timeline != null) timeline.stop();
        gameOverPanel.setVisible(true);
        isGameOver.set(true);
    }

    public void newGame(ActionEvent e) {
        if (timeline != null) timeline.stop();
        gameOverPanel.setVisible(false);

        if (eventListener != null) eventListener.createNewGame();

        isPause.set(false);
        isGameOver.set(false);
        gamePanel.requestFocus();
    }

    public void pauseGame(ActionEvent actionEvent) {
        gamePanel.requestFocus();
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        // Optional
    }
}
