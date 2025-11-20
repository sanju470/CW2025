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

    @FXML private GridPane gamePanel;      // Board background
    @FXML private Group groupNotification;
    @FXML private GridPane brickPanel;     // Moving brick layer
    @FXML private GameOverPanel gameOverPanel;
    @FXML private BorderPane gameBoard;

    private Rectangle[][] displayMatrix;
    private Rectangle[][] rectangles;

    private InputEventListener eventListener;
    private Timeline timeLine;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize; // dynamic size of each block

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

        gamePanel.setFocusTraversable(true);
        gamePanel.requestFocus();
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gameOverPanel.setVisible(false);

        Reflection reflection = new Reflection();
        reflection.setFraction(0.8);
        reflection.setTopOpacity(0.9);
        reflection.setTopOffset(-12);
    }

    private void handleKeyPressed(KeyEvent keyEvent) {
        if (keyEvent == null) return;

        if (!isPause.get() && !isGameOver.get() && eventListener != null) {
            switch (keyEvent.getCode()) {
                case LEFT, A -> refreshBrick(eventListener.onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER)));
                case RIGHT, D -> refreshBrick(eventListener.onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER)));
                case UP, W -> refreshBrick(eventListener.onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER)));
                case DOWN, S -> moveDown(new MoveEvent(EventType.DOWN, EventSource.USER));
            }
            keyEvent.consume();
        }

        if (keyEvent.getCode() == KeyCode.N) newGame(null);
    }

    /** Draw background board */
    public void drawBoard(int[][] board) {
        if (board == null || displayMatrix == null) return;

        System.out.println("Drawing board: rows=" + board.length + ", cols=" + board[0].length + ", cellSize=" + cellSize);

        for (int i = 0; i < board.length; i++) {
            for (int j = 0; j < board[i].length; j++) {
                Rectangle r = displayMatrix[i][j];
                if (r != null) setRectangleData(board[i][j], r);
            }
        }
    }

    public void refreshGameBackground(int[][] board) {
        drawBoard(board);
    }

    /** Initialize the game view */
    public void initGameView(int[][] boardMatrix, ViewData brick) {
        if (timeLine != null) timeLine.stop();

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;

        System.out.println("Initializing game view: rows=" + rows + ", cols=" + cols);

        // Calculate dynamic cell size to fit GridPane perfectly
        cellSize = Math.min(gamePanel.getPrefWidth() / cols, gamePanel.getPrefHeight() / rows);

        displayMatrix = new Rectangle[rows][cols];
        gamePanel.getChildren().clear();

        // Draw background blocks
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                Rectangle rectangle = new Rectangle(cellSize, cellSize);
                rectangle.setFill(Color.TRANSPARENT);
                rectangle.setArcWidth(cellSize * 0.2);
                rectangle.setArcHeight(cellSize * 0.2);
                displayMatrix[i][j] = rectangle;
                gamePanel.add(rectangle, j, i);
            }
        }

        // Draw moving brick
        int bRows = brick.getBrickData().length;
        int bCols = brick.getBrickData()[0].length;
        rectangles = new Rectangle[bRows][bCols];
        brickPanel.getChildren().clear();

        for (int i = 0; i < bRows; i++) {
            for (int j = 0; j < bCols; j++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(getFillColor(brick.getBrickData()[i][j]));
                rect.setArcWidth(cellSize * 0.2);
                rect.setArcHeight(cellSize * 0.2);
                rectangles[i][j] = rect;
                brickPanel.add(rect, j, i);
            }
        }

        updateBrickPanelPosition(brick);

        // Timeline for auto-drop
        timeLine = new Timeline(new KeyFrame(Duration.millis(400),
                ae -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeLine.setCycleCount(Timeline.INDEFINITE);
        timeLine.play();
    }

    private Paint getFillColor(int i) {
        return switch (i) {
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

        updateBrickPanelPosition(brick);

        for (int i = 0; i < brick.getBrickData().length; i++) {
            for (int j = 0; j < brick.getBrickData()[i].length; j++) {
                setRectangleData(brick.getBrickData()[i][j], rectangles[i][j]);
            }
        }
    }

    private void updateBrickPanelPosition(ViewData brick) {
        brickPanel.setLayoutX(gamePanel.getLayoutX() + brick.getxPosition() * cellSize);
        brickPanel.setLayoutY(gamePanel.getLayoutY() + brick.getyPosition() * cellSize);
    }

    private void setRectangleData(int color, Rectangle rectangle) {
        rectangle.setFill(getFillColor(color));
        rectangle.setArcWidth(cellSize * 0.2);
        rectangle.setArcHeight(cellSize * 0.2);
    }

    private void moveDown(MoveEvent event) {
        if (isPause.get() || eventListener == null) return;

        DownData downData = eventListener.onDownEvent(event);
        refreshBrick(downData.getViewData());
        gamePanel.requestFocus();
    }

    public void setEventListener(InputEventListener eventListener) {
        this.eventListener = eventListener;
    }

    public void gameOver() {
        if (timeLine != null) timeLine.stop();
        gameOverPanel.setVisible(true);
        isGameOver.set(true);
    }

    public void newGame(ActionEvent actionEvent) {
        if (timeLine != null) timeLine.stop();
        gameOverPanel.setVisible(false);
        if (eventListener != null) eventListener.createNewGame();
        gamePanel.requestFocus();
        isPause.set(false);
        isGameOver.set(false);
    }

    public void pauseGame(ActionEvent actionEvent) {
        gamePanel.requestFocus();
    }

    public void showPowerUpActivated() {
        NotificationPanel notificationPanel = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(notificationPanel);
        notificationPanel.showScore(groupNotification.getChildren());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        // Optional: bind to a Label if present
        // scoreLabel.textProperty().bind(scoreProperty.asString());
    }
}
