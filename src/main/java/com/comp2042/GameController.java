package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.util.Duration;

/**
 * GameController: Handles game logic, falling, user input, and board updates.
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;

    /** Score system */
    private final Score score = new Score();
    public Score getScore() { return score; }

    // Game state properties
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    // Game stats properties
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty scoreValue = new SimpleIntegerProperty(0);

    // Sliding control
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200;
    private static final int REPEAT_INTERVAL = 50;

    // Falling timeline
    private Timeline fallTimeline;
    private static final int BASE_FALL_SPEED = 1000;

    public GameController(GuiController controller) {
        this.viewGuiController = controller;
        viewGuiController.setEventListener(this);

        board.newGame();
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        viewGuiController.bindScore(scoreValue);
        viewGuiController.bindLevel(level);
        viewGuiController.bindLines(lines);

        initFallingTimeline();
    }

    public void startGame() {
        level.set(1);
        lines.set(0);
        scoreValue.set(0);
        score.reset();
        isPause.set(false);
        isGameOver.set(false);
        board.newGame();
        updateFallSpeed();

        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );
    }

    public void togglePause() {
        if (isGameOver.get()) return;
        isPause.set(!isPause.get());
        if (isPause.get()) {
            if (fallTimeline != null) fallTimeline.pause();
        } else {
            if (fallTimeline != null) fallTimeline.play();
        }
    }

    public void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    public void gameOver() {
        isGameOver.set(true);
        if (fallTimeline != null) fallTimeline.stop();
    }

    public void newGame() {
        startGame();
    }

    public boolean isPaused() {
        return isPause.get();
    }

    public boolean isGameOver() {
        return isGameOver.get();
    }

    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    private void initFallingTimeline() {
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED),
                e -> {
                    if (!isPause.get() && !isGameOver.get()) {
                        onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
                    }
                }
        ));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    private void updateFallSpeed() {
        int currentLevel = level.get();
        int speed = Math.max(100, BASE_FALL_SPEED - (currentLevel - 1) * 50);

        if (fallTimeline != null) {
            fallTimeline.stop();
            fallTimeline.getKeyFrames().clear();
            fallTimeline.getKeyFrames().add(new KeyFrame(
                    Duration.millis(speed),
                    e -> {
                        if (!isPause.get() && !isGameOver.get()) {
                            onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get()) {
                fallTimeline.play();
            }
        }
    }

    public void updateScore(int newScore) {
        scoreValue.set(newScore);
    }

    public void updateLevel(int newLevel) {
        level.set(newLevel);
        updateFallSpeed();
    }

    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        lines.set(lines.get() + cleared);
        int[] pts = {0, 40, 100, 300, 1200};
        int points = pts[Math.min(cleared, 4)] * level.get();
        scoreValue.set(scoreValue.get() + points);

        int newLevel = lines.get() / 10 + 1;
        if (newLevel != level.get()) {
            level.set(newLevel);
            updateFallSpeed();
        }
        score.addLines(cleared);
    }

    @Override
    public DownData onDownEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return null;
        }

        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;
        boolean isLocked = false;

        if (!moved) {
            isLocked = true;

            board.mergeBrickToBackground();

            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            clearRow = board.clearRows();
            if (clearRow != null && clearRow.getClearedRows() != null) {
                int clearedCount = clearRow.getClearedRows().size();
                if (clearedCount > 0) {
                    onLinesCleared(clearedCount);
                }
            }

            if (!board.createNewBrick()) {
                gameOver();
                viewGuiController.gameOver();
                return null;
            }
        } else if (event.getEventSource() == EventSource.USER) {
            scoreValue.set(scoreValue.get() + 1);
            score.add(1);
        }

        DownData result = new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getBoardMatrix(),
                isLocked
        );

        viewGuiController.handleDownResult(result);

        return result;
    }

    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return board.getViewData();
        }
        if (board.moveBrickLeft()) {
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return board.getViewData();
        }
        if (board.moveBrickRight()) {
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRotateEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return board.getViewData();
        }
        BrickRotator brick = board.getCurrentBrick();
        if (brick != null) {
            if (event.getEventType() == EventType.ROTATE_LEFT) {
                board.rotateLeftBrick();
            } else {
                board.rotateRightBrick();
            }
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public void createNewGame() {
        startGame();
    }

    @Override
    public ViewData spawnNextPiece() {
        if (isGameOver.get()) {
            return null;
        }
        boolean created = board.createNewBrick();
        if (!created) {
            gameOver();
            viewGuiController.gameOver();
            return null;
        }
        ViewData newBrick = board.getViewData();
        viewGuiController.refreshBrick(newBrick);
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());
        return newBrick;
    }

    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        if (isPause.get() || isGameOver.get()) return;

        slideDelay += 100;
        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickLeft())
                viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickRight())
                viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }

    @Override
    public void handleKeyPressed(javafx.scene.input.KeyEvent e, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver) return;

        switch (e.getCode()) {
            case LEFT:
                onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                break;
            case RIGHT:
                onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                break;
            case DOWN:
                onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                break;
            case UP:
            case X:
                onRotateEvent(new MoveEvent(EventType.ROTATE_RIGHT, EventSource.USER));
                break;
            case Z:
                onRotateEvent(new MoveEvent(EventType.ROTATE_LEFT, EventSource.USER));
                break;
            case P:
                togglePause();
                break;
            case SPACE:
                hardDrop();
                break;
        }
    }

    @Override
    public void handleKeyReleased(javafx.scene.input.KeyEvent e, SlidingState slidingState) {
        switch (e.getCode()) {
            case LEFT:
                slidingState.setMoveLeftPressed(false);
                break;
            case RIGHT:
                slidingState.setMoveRightPressed(false);
                break;
        }
    }

    @Override
    public void handleSlidingMovement(SlidingState slidingState, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver) return;
        handleSliding(slidingState.isMoveLeftPressed(), slidingState.isMoveRightPressed());
    }

    /**
     * Hard drop: instantly drop the piece to the bottom
     */
    private void hardDrop() {
        if (isPause.get() || isGameOver.get()) return;

        int dropDistance = 0;
        while (board.moveBrickDown()) {
            dropDistance++;
        }

        if (dropDistance > 0) {
            int points = dropDistance * 2;
            scoreValue.set(scoreValue.get() + points);
            score.add(points);

            onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
        }
    }

    public BooleanProperty isPauseProperty() { return isPause; }
    public BooleanProperty isGameOverProperty() { return isGameOver; }
    public IntegerProperty levelProperty() { return level; }
    public IntegerProperty linesProperty() { return lines; }
    public IntegerProperty scoreProperty() { return scoreValue; }
}