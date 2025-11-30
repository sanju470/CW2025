package com.comp2042;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Group;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * GuiController (fixed):
 * - Ensures landed (background) bricks are visible and permanent.
 * - Keeps moving-piece layer separate from background layer.
 * - Proper hidden-row handling and consistent cell mapping.
 */
public class GuiController implements Initializable {

    @FXML private GridPane gamePanel;
    @FXML private GridPane brickPanel;
    @FXML private GridPane ghostPanel;
    @FXML private GridPane nextPiecePanel;
    @FXML private Group groupNotification;
    @FXML private GameOverPanel gameOverPanel;
    @FXML private Group gameBoard;
    @FXML private Pane gameContainer;

    @FXML private Group menuGroup;
    @FXML private Button startButton;
    @FXML private Button resumeButton;
    @FXML private Button quitButton;

    @FXML private Label levelLabelInternal;
    @FXML private Label scoreLabelInternal;
    @FXML private Label linesLabel;

    // Sound controls display - updated for toggle buttons
    @FXML private VBox soundPanel;
    @FXML private ToggleButton soundToggleButton;
    @FXML private ToggleButton musicToggleButton;
    @FXML private ToggleButton soundsToggleButton;

    // Background grid (landed bricks) - size: visibleRows x cols
    private Rectangle[][] displayMatrix;
    // Moving-piece grid (keeps shape-size rectangles); drawn on brickPanel
    private Rectangle[][] rectangles;
    private Rectangle[][] ghostRectangles;
    private Rectangle[][] previewMatrix;

    private InputEventListener eventListener;
    private Timeline timeline;

    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    private double cellSize;
    private Group pauseOverlay;

    private InputEventListener.SlidingState slidingState;
    private Timeline slideTimeline;

    private int[][] currentBoardMatrix; // full logical board (including hidden rows)
    private NotificationPanel effectsPanel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadCustomFonts();
        validateFxmlElements();
        effectsPanel = new NotificationPanel("");
        slidingState = InputEventListener.createDefaultSlidingState();
        setupInputHandling();
        pauseOverlay = createPauseOverlay();
        initializeSlideTimeline();
        setupMenuButtons();
        setupSoundToggleButtons();
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);

        // Initialize sound manager with default settings
        SoundManager.setSoundsEnabled(true);
        SoundManager.setMusicVolume(0.5);
        SoundManager.setSoundVolume(0.7);

        // Initialize sound display
        updateSoundDisplay();
    }

    private void loadCustomFonts() {
        try {
            URL fontUrl = getClass().getClassLoader().getResource("digital.ttf");
            if (fontUrl != null) Font.loadFont(fontUrl.toExternalForm(), 38);
            URL orbitronUrl = getClass().getResource("/fonts/Orbitron-Bold.ttf");
            if (orbitronUrl != null) Font.loadFont(orbitronUrl.toExternalForm(), 26);
        } catch (Exception ignored) {}
    }

    private void validateFxmlElements() {
        Objects.requireNonNull(gamePanel, "gamePanel not injected");
        Objects.requireNonNull(brickPanel, "brickPanel not injected");
        Objects.requireNonNull(ghostPanel, "ghostPanel not injected");
        Objects.requireNonNull(nextPiecePanel, "nextPiecePanel not injected");
        Objects.requireNonNull(groupNotification, "groupNotification not injected");
        Objects.requireNonNull(menuGroup, "menuGroup not injected");
        Objects.requireNonNull(gameContainer, "gameContainer not injected");
        Objects.requireNonNull(soundPanel, "soundPanel not injected");
        Objects.requireNonNull(soundToggleButton, "soundToggleButton not injected");
        Objects.requireNonNull(musicToggleButton, "musicToggleButton not injected");
        Objects.requireNonNull(soundsToggleButton, "soundsToggleButton not injected");
    }

    private void setupInputHandling() {
        gamePanel.setFocusTraversable(true);
        gamePanel.setOnKeyPressed(this::handleKeyPressed);
        gamePanel.setOnKeyReleased(this::handleKeyReleased);

        // Make sure the game panel can receive focus
        gamePanel.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                System.out.println("Game panel focused");
            }
        });

        gamePanel.requestFocus();
    }

    private void initializeSlideTimeline() {
        slideTimeline = new Timeline(new KeyFrame(
                Duration.millis(InputEventListener.SLIDE_TIMELINE_INTERVAL),
                _unused -> handleSliding()
        ));
        slideTimeline.setCycleCount(Timeline.INDEFINITE);
        slideTimeline.play();
    }

    private void setupMenuButtons() {
        startButton.setOnAction(_e -> startGame());
        resumeButton.setOnAction(_e -> resumeGame());
        quitButton.setOnAction(_e -> quitGame());
    }

    private void setupSoundToggleButtons() {
        // Set initial states based on current sound settings
        soundToggleButton.setSelected(SoundManager.isSoundsEnabled());
        musicToggleButton.setSelected(SoundManager.getCurrentMusicVolume() > 0);
        soundsToggleButton.setSelected(SoundManager.getCurrentSoundVolume() > 0);

        // Make toggle buttons non-focusable so they don't steal focus from game
        soundToggleButton.setFocusTraversable(false);
        musicToggleButton.setFocusTraversable(false);
        soundsToggleButton.setFocusTraversable(false);

        // Add event handlers for toggle buttons
        soundToggleButton.setOnAction(_e -> {
            toggleMasterSound();
            refocusGamePanel(); // Refocus game panel after button click
        });
        musicToggleButton.setOnAction(_e -> {
            toggleMusic();
            refocusGamePanel(); // Refocus game panel after button click
        });
        soundsToggleButton.setOnAction(_e -> {
            toggleSoundEffects();
            refocusGamePanel(); // Refocus game panel after button click
        });

        // Update button text based on state
        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    private void refocusGamePanel() {
        // Force refocus to game panel after UI interactions
        if (gameBoard.isVisible() && !isPause.get() && !isGameOver.get()) {
            gamePanel.requestFocus();
        }
    }

    private void toggleMasterSound() {
        boolean newState = soundToggleButton.isSelected();
        SoundManager.setSoundsEnabled(newState);
        updateToggleButtonText(soundToggleButton);

        // If turning off master sound, also turn off music and sound effects visually
        if (!newState) {
            musicToggleButton.setSelected(false);
            soundsToggleButton.setSelected(false);
            updateToggleButtonText(musicToggleButton);
            updateToggleButtonText(soundsToggleButton);
            SoundManager.setMusicVolume(0);
            SoundManager.setSoundVolume(0);
            SoundManager.pauseBackgroundMusic();
        } else {
            // If turning on master sound, restore previous volumes
            musicToggleButton.setSelected(true);
            soundsToggleButton.setSelected(true);
            updateToggleButtonText(musicToggleButton);
            updateToggleButtonText(soundsToggleButton);
            SoundManager.setMusicVolume(0.5);
            SoundManager.setSoundVolume(0.7);
            SoundManager.resumeBackgroundMusic();
        }

        updateSoundDisplay();
    }

    private void toggleMusic() {
        boolean newState = musicToggleButton.isSelected();
        if (newState) {
            SoundManager.setMusicVolume(0.5); // Restore default volume
            SoundManager.resumeBackgroundMusic();
        } else {
            SoundManager.setMusicVolume(0);
            SoundManager.pauseBackgroundMusic();
        }
        updateToggleButtonText(musicToggleButton);
        updateSoundDisplay();
    }

    private void toggleSoundEffects() {
        boolean newState = soundsToggleButton.isSelected();
        if (newState) {
            SoundManager.setSoundVolume(0.7); // Restore default volume
        } else {
            SoundManager.setSoundVolume(0);
        }
        updateToggleButtonText(soundsToggleButton);
        updateSoundDisplay();
    }

    private void updateToggleButtonText(ToggleButton button) {
        if (button.isSelected()) {
            button.setText("ON");
            button.setStyle("-fx-background-color: #00cc00; -fx-text-fill: white; -fx-font-weight: bold; " +
                    "-fx-border-color: #00ff00; -fx-border-width: 1; -fx-border-radius: 3; " +
                    "-fx-background-radius: 3;");
        } else {
            button.setText("OFF");
            button.setStyle("-fx-background-color: #cc0000; -fx-text-fill: white; -fx-font-weight: bold; " +
                    "-fx-border-color: #ff0000; -fx-border-width: 1; -fx-border-radius: 3; " +
                    "-fx-background-radius: 3;");
        }
    }

    private Group createPauseOverlay() {
        Group overlay = new Group();
        Rectangle bg = new Rectangle(300, 600);
        bg.setFill(Color.rgb(0,0,0,0.5));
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

    public void bindLevel(IntegerProperty levelProperty) {
        if (levelLabelInternal != null && levelProperty != null)
            levelLabelInternal.textProperty().bind(levelProperty.asString());
    }

    public void bindLines(IntegerProperty linesProperty) {
        if (linesLabel != null && linesProperty != null)
            linesLabel.textProperty().bind(linesProperty.asString());
    }

    public void bindScore(IntegerProperty scoreProperty) {
        if (scoreLabelInternal != null && scoreProperty != null)
            scoreLabelInternal.textProperty().bind(scoreProperty.asString());
    }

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

    public void togglePause() {
        if (isGameOver.get()) return;
        if (isPause.get()) {
            isPause.set(false);
            if (timeline != null) timeline.play();
            if (slideTimeline != null) slideTimeline.play();
            pauseOverlay.setVisible(false);
            SoundManager.resumeBackgroundMusic(); // Resume music when unpausing
            refocusGamePanel(); // Refocus when unpausing
        } else {
            isPause.set(true);
            if (timeline != null) timeline.pause();
            if (slideTimeline != null) slideTimeline.pause();
            pauseOverlay.setVisible(true);
            SoundManager.pauseBackgroundMusic(); // Pause music when pausing
        }
    }

    private void startGame() {
        menuGroup.setVisible(false);
        gameBoard.setVisible(true);
        isPause.set(false);
        isGameOver.set(false);
        SoundManager.startGameMusic(); // Start background music
        if (eventListener != null) eventListener.createNewGame();
        refocusGamePanel(); // Ensure focus after starting game
    }

    private void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    private void quitGame() {
        SoundManager.stopBackgroundMusic(); // Stop music when quitting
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
        SoundManager.startGameMusic(); // Start music for new game
        if (eventListener != null) eventListener.createNewGame();
        isGameOver.set(false);
        isPause.set(false);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
        refocusGamePanel(); // Ensure focus after new game
        if (slideTimeline != null) slideTimeline.play();
    }

    /**
     * Initialize layers with proper z-order guarantees
     */
    public void initGameView(int[][] boardMatrix, ViewData brick, ViewData nextBrick) {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }

        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        int visibleRows = rows - SimpleBoard.HIDDEN_ROWS;
        cellSize = 600.0 / visibleRows;

        updateBoardMatrix(boardMatrix);
        initializeStaticBoard(currentBoardMatrix);
        initializeBrickPanel(brick);

        enforceZOrder();

        // keep panels mouse transparent so gamePanel receives focus for input
        brickPanel.setMouseTransparent(true);
        ghostPanel.setMouseTransparent(true);
        gamePanel.setMouseTransparent(false);

        initNextPieceView();
        refreshNextPiece(nextBrick);

        // ensure background reflects current board
        refreshGameBackground(currentBoardMatrix);
        refreshBrick(brick);

        timeline = new Timeline(new KeyFrame(Duration.millis(400),
                _unused -> moveDown(new MoveEvent(EventType.DOWN, EventSource.THREAD))));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();

        refocusGamePanel(); // Ensure focus after initializing game view
    }

    private void enforceZOrder() {
        // Smaller viewOrder renders in front. Keep brickPanel in front.
        gamePanel.setViewOrder(1000);
        ghostPanel.setViewOrder(500);
        brickPanel.setViewOrder(0);
    }

    public void updateBoardMatrix(int[][] boardMatrix) {
        if (boardMatrix == null) return;
        int rows = boardMatrix.length;
        int cols = boardMatrix[0].length;
        currentBoardMatrix = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(boardMatrix[r], 0, currentBoardMatrix[r], 0, cols);
        }
    }

    /**
     * Initialize background grid. Important: displayMatrix uses VISIBLE rows only.
     */
    private void initializeStaticBoard(int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int visibleRows = rows - SimpleBoard.HIDDEN_ROWS;

        displayMatrix = new Rectangle[visibleRows][cols];
        gamePanel.getChildren().clear();

        gamePanel.setHgap(0);
        gamePanel.setVgap(0);
        gamePanel.setPadding(new Insets(0));
        gamePanel.setStyle("-fx-background-color: transparent;");
        gamePanel.setPrefWidth(300);
        gamePanel.setPrefHeight(600);

        // Add a background rectangle at index 0 so grid cells are drawn on top
        Rectangle background = new Rectangle(300, 600);
        background.setFill(Color.rgb(25, 25, 35));
        gamePanel.getChildren().add(0, background);

        for (int r = 0; r < visibleRows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                int logicalRow = r + SimpleBoard.HIDDEN_ROWS;
                if (logicalRow < matrix.length) {
                    int cellValue = matrix[logicalRow][c];
                    updateCellAppearance(rect, cellValue);
                } else {
                    updateCellAppearance(rect, 0);
                }
                rect.setArcWidth(0);
                rect.setArcHeight(0);
                rect.setVisible(true);
                rect.setOpacity(1.0);
                displayMatrix[r][c] = rect;
                gamePanel.add(rect, c, r);
            }
        }

        if (!gamePanel.getChildren().contains(pauseOverlay)) {
            gamePanel.getChildren().add(pauseOverlay);
        }
    }

    private void initializeBrickPanel(ViewData brick) {
        if (brick == null) return;
        int[][] shape = brick.getShape();
        if (shape == null) return;

        int rows = shape.length;
        int cols = shape[0].length;

        rectangles = new Rectangle[rows][cols];
        brickPanel.getChildren().clear();

        brickPanel.setHgap(0);
        brickPanel.setVgap(0);
        brickPanel.setPadding(new Insets(0));
        brickPanel.setStyle("-fx-background-color: transparent;");
        brickPanel.setPrefWidth(300);
        brickPanel.setPrefHeight(600);

        ghostRectangles = new Rectangle[rows][cols];
        ghostPanel.getChildren().clear();
        ghostPanel.setHgap(0);
        ghostPanel.setVgap(0);
        ghostPanel.setPadding(new Insets(0));
        ghostPanel.setStyle("-fx-background-color: transparent;");
        ghostPanel.setPrefWidth(300);
        ghostPanel.setPrefHeight(600);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Rectangle rect = new Rectangle(cellSize, cellSize);
                rect.setFill(Color.TRANSPARENT);
                rect.setStroke(Color.BLACK);
                rect.setStrokeWidth(0.5);
                rect.setArcWidth(0);
                rect.setArcHeight(0);
                rect.setVisible(true);
                rect.setOpacity(1.0);
                rectangles[r][c] = rect;
                brickPanel.add(rect, c, r);

                Rectangle ghostRect = new Rectangle(cellSize, cellSize);
                ghostRect.setFill(Color.TRANSPARENT);
                ghostRect.setStroke(Color.TRANSPARENT);
                ghostRect.setArcWidth(0);
                ghostRect.setArcHeight(0);
                ghostRect.setVisible(true);
                ghostRect.setOpacity(1.0);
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

        previewMatrix = new Rectangle[NextShapeInfo.PREVIEW_SIZE][NextShapeInfo.PREVIEW_SIZE];

        for (int r = 0; r < NextShapeInfo.PREVIEW_SIZE; r++) {
            for (int c = 0; c < NextShapeInfo.PREVIEW_SIZE; c++) {
                Rectangle rect = new Rectangle(NextShapeInfo.PREVIEW_CELL_SIZE, NextShapeInfo.PREVIEW_CELL_SIZE);
                rect.setArcWidth(0);
                rect.setArcHeight(0);
                rect.setFill(Color.TRANSPARENT);
                previewMatrix[r][c] = rect;
                nextPiecePanel.add(rect, c, r);
            }
        }
    }

    public void refreshNextPiece(ViewData nextBrick) {
        if (nextBrick == null || previewMatrix == null) return;
        int[][] data = NextShapeInfo.fromViewData(nextBrick).getCenteredPreviewShape();
        for (Rectangle[] row : previewMatrix) for (Rectangle rect : row) rect.setFill(Color.TRANSPARENT);
        for (int r = 0; r < data.length; r++) for (int c = 0; c < data[r].length; c++) if (data[r][c] != 0) previewMatrix[r][c].setFill(getBrickColorForCell(data[r][c]));
    }

    public void handleDownResult(DownData data) {
        if (data == null) return;

        if (data.isLocked()) {
            // Play landing sound when piece locks
            SoundManager.playLandingSound();

            // clear moving piece layer
            clearMovingPieces();

            int[][] newBoardMatrix = data.getBoardMatrix();
            if (newBoardMatrix != null) {
                updateBoardMatrix(newBoardMatrix);
                refreshGameBackground(currentBoardMatrix);
            }

            ClearRow clearRow = data.getClearRow();
            if (ClearRow.hasClearedRows(clearRow)) {
                // Play line clear sound
                SoundManager.playLineClearSound();

                clearRow.playAppropriateAnimation(gamePanel, displayMatrix, SimpleBoard.HIDDEN_ROWS);

                PauseTransition delay = new PauseTransition(Duration.millis(350));
                delay.setOnFinished(_evt -> {
                    if (data.getBoardMatrix() != null) {
                        updateBoardMatrix(data.getBoardMatrix());
                        refreshGameBackground(currentBoardMatrix);
                    }
                    spawnNextBrick();
                });
                delay.play();
            } else {
                if (data.getBoardMatrix() != null) {
                    updateBoardMatrix(data.getBoardMatrix());
                    refreshGameBackground(currentBoardMatrix);
                }
                spawnNextBrick();
            }
        } else {
            if (data.getBoardMatrix() != null) updateBoardMatrix(data.getBoardMatrix());
            refreshBrick(data.getViewData());
        }
    }

    public void refreshBrick(ViewData brick) {
        if (brick == null || isPause.get()) return;
        int[][] shape = brick.getShape();
        if (shape == null) return;

        if (rectangles == null || rectangles.length != shape.length || rectangles[0].length != shape[0].length) initializeBrickPanel(brick);

        // clear only moving layer
        clearMovingPieces();

        updateBrickPanelPosition(brick);
        updateGhostPanelPosition(brick);

        // draw moving piece into rectangles (shape-local coordinates)
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    Color brickColor = getBrickColorForCell(shape[r][c]);
                    rectangles[r][c].setFill(brickColor);
                    rectangles[r][c].setStroke(Color.BLACK);
                    rectangles[r][c].setStrokeWidth(0.5);
                }
            }
        }

        drawGhostPiece(brick);
    }

    /**
     * Clear only moving pieces (active brick and ghost), preserve landed bricks
     */
    private void clearMovingPieces() {
        // Clear only the moving piece layer, NOT the background
        if (rectangles != null) {
            for (Rectangle[] row : rectangles) {
                for (Rectangle rect : row) {
                    if (rect != null) {
                        rect.setFill(Color.TRANSPARENT);
                        rect.setStroke(Color.TRANSPARENT);
                    }
                }
            }
        }

        // Clear ghost pieces
        if (ghostRectangles != null) {
            for (Rectangle[] row : ghostRectangles) {
                for (Rectangle rect : row) {
                    if (rect != null) {
                        rect.setFill(Color.TRANSPARENT);
                        rect.setStroke(Color.TRANSPARENT);
                    }
                }
            }
        }
    }

    private void spawnNextBrick() {
        if (eventListener != null) {
            ViewData nextBrick = eventListener.spawnNextPiece();
            if (nextBrick != null) { refreshBrick(nextBrick); refreshNextPiece(nextBrick); }
        }
    }

    private void moveDown(MoveEvent e) {
        if (isPause.get() || eventListener == null) return;
        DownData data = eventListener.onDownEvent(e);
        handleDownResult(data);
    }

    private void updateBrickPanelPosition(ViewData brick) {
        if (brick == null) return;
        // visualY accounts for hidden rows: brick.getY() is logical board row
        int visualY = brick.getY() - SimpleBoard.HIDDEN_ROWS;
        double pixelX = brick.getX() * cellSize;
        double pixelY = visualY * cellSize;
        brickPanel.setLayoutX(pixelX);
        brickPanel.setLayoutY(pixelY);
    }

    private void updateGhostPanelPosition(ViewData brick) {
        if (brick == null) return;
        int visualY = brick.getGhostY() - SimpleBoard.HIDDEN_ROWS;
        double pixelX = brick.getX() * cellSize;
        double pixelY = visualY * cellSize;
        ghostPanel.setLayoutX(pixelX);
        ghostPanel.setLayoutY(pixelY);
    }

    private void drawGhostPiece(ViewData brick) {
        if (brick == null || ghostRectangles == null) return;
        int[][] shape = brick.getShape();
        for (int r = 0; r < shape.length; r++) for (int c = 0; c < shape[r].length; c++) {
            if (shape[r][c] != 0 && r < ghostRectangles.length && c < ghostRectangles[r].length) {
                Color baseColor = getBrickColorForCell(shape[r][c]);
                ghostRectangles[r][c].setFill(baseColor.deriveColor(0,1,1,0.25));
                ghostRectangles[r][c].setStroke(baseColor.deriveColor(0,1,0.7,0.4));
                ghostRectangles[r][c].setStrokeWidth(1.0);
            } else if (r < ghostRectangles.length && c < ghostRectangles[r].length) {
                ghostRectangles[r][c].setFill(Color.TRANSPARENT);
                ghostRectangles[r][c].setStroke(Color.TRANSPARENT);
            }
        }
    }

    /**
     * Refresh background: synchronize display with actual board state
     */
    public void refreshGameBackground(int[][] boardMatrix) {
        if (displayMatrix == null || boardMatrix == null) return;
        int visibleRows = displayMatrix.length;
        int hiddenRows = SimpleBoard.HIDDEN_ROWS;

        for (int displayRow = 0; displayRow < visibleRows; displayRow++) {
            int logicalRow = displayRow + hiddenRows;
            if (logicalRow >= boardMatrix.length) continue;

            for (int col = 0; col < boardMatrix[logicalRow].length; col++) {
                int cellValue = boardMatrix[logicalRow][col];
                Rectangle rect = displayMatrix[displayRow][col];
                if (rect == null) continue;

                // CRITICAL FIX: Update appearance based on actual board state
                updateCellAppearance(rect, cellValue);
                rect.setVisible(true);
                rect.setOpacity(1.0);
            }
        }
    }

    private Color getBrickColorForCell(int cellValue) {
        switch (cellValue) {
            case 0: return Color.rgb(30, 30, 30);  // FIXED: Never transparent for background
            case 1: return Color.CYAN;
            case 2: return Color.BLUE;
            case 3: return Color.ORANGE;
            case 4: return Color.YELLOW;
            case 5: return Color.GREEN;
            case 6: return Color.PURPLE;
            case 7: return Color.RED;
            default: return Color.WHITE;
        }
    }

    /**
     * Update cell appearance helper method - ensures consistency
     */
    private void updateCellAppearance(Rectangle rect, int cellValue) {
        if (cellValue == 0) {
            rect.setFill(Color.rgb(30, 30, 30));
            rect.setStroke(Color.rgb(60, 60, 60));
            rect.setStrokeWidth(0.5);
            rect.setOpacity(1.0);
        } else {
            rect.setFill(getBrickColorForCell(cellValue));
            rect.setStroke(Color.WHITE);
            rect.setStrokeWidth(1.2);
            rect.setOpacity(1.0);
        }
    }

    public void setEventListener(InputEventListener listener) {
        this.eventListener = listener;
    }

    public void gameOver() {
        if (timeline != null) { timeline.stop(); timeline = null; }
        if (slideTimeline != null) slideTimeline.stop();
        isGameOver.set(true);
        menuGroup.setVisible(true);
        gameBoard.setVisible(false);
        SoundManager.playGameOverSound(); // Play game over sound
        SoundManager.stopBackgroundMusic(); // Stop background music
        if (gameOverPanel != null) gameOverPanel.setVisible(true);
        if (pauseOverlay != null) pauseOverlay.setVisible(false);
    }

    public void showPowerUpActivated() {
        NotificationPanel n = new NotificationPanel("POWER-UP!");
        groupNotification.getChildren().add(n);
        n.showScore(groupNotification.getChildren());
        effectsPanel.createPowerUpAnimation(gamePanel, "POWER-UP");
        // Optional: Play a special sound for power-up activation
        SoundManager.playSound(SoundManager.SOUND_LEVEL_UP);
    }

    // Method to play rotation sound (call this from your InputEventListener when rotation occurs)
    public void playRotationSound() {
        SoundManager.playRotationSound();
    }

    // Method to play move sound (call this from your InputEventListener when piece moves left/right)
    public void playMoveSound() {
        SoundManager.playMoveSound();
    }

    // Method to play level up sound
    public void playLevelUpSound() {
        SoundManager.playLevelUpSound();
    }

    /**
     * Update sound controls display with current settings
     */
    public void updateSoundDisplay() {
        boolean soundsEnabled = SoundManager.isSoundsEnabled();

        // Update toggle button states
        soundToggleButton.setSelected(soundsEnabled);
        musicToggleButton.setSelected(SoundManager.getCurrentMusicVolume() > 0);
        soundsToggleButton.setSelected(SoundManager.getCurrentSoundVolume() > 0);

        // Update button text and styling
        updateToggleButtonText(soundToggleButton);
        updateToggleButtonText(musicToggleButton);
        updateToggleButtonText(soundsToggleButton);
    }

    /**
     * Called when sound settings change to update the display
     */
    public void onSoundSettingsChanged() {
        updateSoundDisplay();
    }

    public boolean isPaused() { return isPause.get(); }
    public boolean isGameOver() { return isGameOver.get(); }
    public InputEventListener.SlidingState getSlidingState() { return slidingState; }
    public double getCellSize() { return cellSize; }
    public int[][] getCurrentBoardMatrix() { return currentBoardMatrix; }
}