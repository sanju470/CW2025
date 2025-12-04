package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.util.Duration;

import java.util.Random;

/**
 * Main game controller that manages all game logic for a Tetris-like game.
 *
 * <p>This class implements the {@link InputEventListener} interface to handle
 * user input and coordinates with the {@link GuiController} for visual updates.
 * It manages the complete game lifecycle from initialization to victory/defeat.</p>
 *
 * <p><strong>Core Responsibilities:</strong></p>
 * <ul>
 *   <li>Game state management (paused, game over, victory)</li>
 *   <li>Brick movement and rotation logic</li>
 *   <li>Line clearing and scoring system</li>
 *   <li>3-level progression system with boss mode</li>
 *   <li>User input handling and keyboard shortcuts</li>
 *   <li>Visual effects coordination with GUI controller</li>
 *   <li>Sound effect coordination</li>
 *   <li>Game timing and animation scheduling</li>
 * </ul>
 *
 * <p><strong>Enhanced Features:</strong></p>
 * <ul>
 *   <li>3-level system with boss mode and victory condition</li>
 *   <li>Smoother falling speeds for better gameplay feel</li>
 *   <li>Fixed boss mode timing and glitches</li>
 *   <li>Victory sequence with "YOU WIN" panel</li>
 *   <li>Keyboard shortcuts (N/n = New Game, P/p = Pause/Resume)</li>
 *   <li>Proper animation timing and sequencing</li>
 *   <li>Comprehensive debugging and state verification</li>
 * </ul>
 *
 * <p><strong>Game Progression:</strong></p>
 * <ol>
 *   <li><strong>Level 1:</strong> Normal gameplay, 500ms fall speed</li>
 *   <li><strong>Level 2:</strong> Faster gameplay, 350ms fall speed (unlocks at 10 lines)</li>
 *   <li><strong>Level 3 (Boss Mode):</strong> Fastest gameplay, 200ms fall speed + garbage lines (unlocks at 25 lines)</li>
 *   <li><strong>Victory:</strong> Clear 10 lines in boss mode to win</li>
 * </ol>
 *
 * <p><strong>Thread Safety:</strong> This class manages JavaFX timelines and
 * must coordinate UI updates on the JavaFX Application Thread using
 * {@link Platform#runLater(Runnable)}.</p>
 *
 * <p><strong>See Also:</strong></p>
 * <ul>
 *   <li>{@link SimpleBoard} - Underlying game board implementation</li>
 *   <li>{@link GuiController} - Visual interface controller</li>
 *   <li>{@link Score} - Score tracking system</li>
 *   <li>{@link InputEventListener} - Input handling interface</li>
 * </ul>
 *
 * @version 1.0
 * @since 2024
 */
public class GameController implements InputEventListener {

    // ==================== GAME COMPONENTS ====================

    /** The underlying game board that manages brick positions and board state */
    private final SimpleBoard board = new SimpleBoard();

    /** The GUI controller for visual updates and user interaction */
    private final GuiController viewGuiController;

    /** Score tracking system */
    private final Score score = new Score();

    /**
     * Returns the current score object.
     *
     * @return The {@link Score} object tracking game points
     */
    public Score getScore() { return score; }

    // ==================== GAME STATE PROPERTIES ====================

    /** Property tracking whether the game is currently paused */
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);

    /** Property tracking whether the game is over (defeat condition) */
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    /** Property tracking whether the game has been won (victory condition) */
    private final BooleanProperty isGameWon = new SimpleBooleanProperty(false);

    // ==================== GAME STATISTICS PROPERTIES ====================

    /** Property tracking the current level (1-3) */
    private final IntegerProperty level = new SimpleIntegerProperty(1);

    /** Property tracking total lines cleared in current game */
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

    /** Property tracking the current score value */
    private final IntegerProperty scoreValue = new SimpleIntegerProperty(0);

    // ==================== LEVEL SYSTEM VARIABLES ====================

    /** Cumulative total of lines cleared across all levels */
    private int linesClearedTotal = 0;

    /**
     * Line count thresholds for level progression.
     * Index 0: unused, Index 1: lines to reach Level 2 (10), Index 2: lines to reach Level 3 (25)
     */
    private final int[] linesNeeded = {0, 10, 25};

    /** Lines required to defeat boss in Level 3 */
    private int bossLinesToDefeat = 10;

    /** Lines cleared during boss mode (Level 3) */
    private int bossLinesCleared = 0;

    /** Timeline for boss mode garbage line attacks */
    private Timeline bossAttack;

    /** Flag indicating if boss mode is currently active */
    private boolean isBossMode = false;

    /** Random number generator for boss attacks and other random events */
    private final Random random = new Random();

    // ==================== SLIDING CONTROL ====================

    /** Delay counter for sliding movement (holding arrow keys) */
    private int slideDelay = 0;

    /** Initial delay before sliding movement starts repeating (milliseconds) */
    private static final int INITIAL_DELAY = 200;

    /** Interval between repeated movements during sliding (milliseconds) */
    private static final int REPEAT_INTERVAL = 50;

    // ==================== TIMING CONTROL ====================

    /** Primary timeline for automatic brick falling */
    private Timeline fallTimeline;

    /** Fall speed for Level 1 (milliseconds per automatic drop) */
    private static final int BASE_FALL_SPEED_LEVEL_1 = 500;

    /** Fall speed for Level 2 (milliseconds per automatic drop) */
    private static final int BASE_FALL_SPEED_LEVEL_2 = 350;

    /** Fall speed for Level 3/Boss Mode (milliseconds per automatic drop) */
    private static final int BASE_FALL_SPEED_LEVEL_3 = 200;

    // ==================== ANIMATION STATE ====================

    /** Flag indicating if line clear animation is currently playing */
    private boolean isAnimatingLineClear = false;

    // ==================== CONSTRUCTOR ====================

    /**
     * Constructs a new GameController and initializes the game.
     *
     * <p>Performs the following initialization steps:</p>
     * <ol>
     *   <li>Sets up the GUI controller connection</li>
     *   <li>Initializes the game board</li>
     *   <li>Binds properties to the GUI</li>
     *   <li>Sets up falling timeline</li>
     *   <li>Logs initialization information</li>
     * </ol>
     *
     * @param controller The GUI controller to coordinate with for visual updates.
     *                   Must not be null.
     * @throws NullPointerException if controller is null
     */
    public GameController(GuiController controller) {
        this.viewGuiController = controller;
        viewGuiController.setEventListener(this);

        // Bind properties between controller and view
        viewGuiController.setGameController(this);

        board.newGame();

        // Use visible board matrix for rendering
        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        viewGuiController.bindScore(scoreValue);
        viewGuiController.bindLevel(level);
        viewGuiController.bindLines(lines);

        initFallingTimeline();

        System.out.println("=== GAME CONTROLLER INITIALIZED ===");
        System.out.println("Level System: " + linesNeeded[1] + " lines → Level 2, " + linesNeeded[2] + " total lines → Level 3 (BOSS)");
        System.out.println("Boss Victory: Clear " + bossLinesToDefeat + " lines in boss mode to win!");
        System.out.println("Level 1 Speed: " + BASE_FALL_SPEED_LEVEL_1 + "ms");
        System.out.println("Level 2 Speed: " + BASE_FALL_SPEED_LEVEL_2 + "ms");
        System.out.println("Level 3 Speed: " + BASE_FALL_SPEED_LEVEL_3 + "ms");
        debugBoardState();
    }

    // ==================== GAME LIFE CYCLE METHODS ====================

    /**
     * Starts a new game, resetting all game state and statistics.
     *
     * <p>This method is called from the GUI when starting a new game
     * or via the N/n keyboard shortcut. It performs a complete reset:</p>
     * <ul>
     *   <li>Resets all game state properties</li>
     *   <li>Clears boss mode progress</li>
     *   <li>Stops and cleans up any active timers</li>
     *   <li>Initializes a new game board</li>
     *   <li>Updates fall speed for Level 1</li>
     *   <li>Refreshes the GUI with initial state</li>
     * </ul>
     */
    public void startGame() {
        System.out.println("=== STARTING NEW GAME ===");

        // Reset game state
        level.set(1);
        lines.set(0);
        linesClearedTotal = 0;
        bossLinesCleared = 0;
        scoreValue.set(0);
        score.reset();
        isPause.set(false);
        isGameOver.set(false);
        isGameWon.set(false);
        isAnimatingLineClear = false;
        isBossMode = false;

        // Stop any boss attacks
        if (bossAttack != null) {
            bossAttack.stop();
            bossAttack = null;
        }

        board.newGame();
        updateFallSpeed();

        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        System.out.println("=== GAME STARTED ===");
        debugBoardState();
    }

    /**
     * Toggles the pause state of the game.
     *
     * <p>When paused:</p>
     * <ul>
     *   <li>All active timers are stopped (falling timeline, boss attacks)</li>
     *   <li>User input for game actions is disabled</li>
     * </ul>
     *
     * <p>When resumed:</p>
     * <ul>
     *   <li>Timers are restarted if not animating</li>
     *   <li>Game controls are re-enabled</li>
     * </ul>
     *
     * <p><strong>Note:</strong> Cannot pause when game is over or won.</p>
     */
    public void togglePause() {
        if (isGameOver.get() || isGameWon.get()) return;
        isPause.set(!isPause.get());
        if (isPause.get()) {
            if (fallTimeline != null) fallTimeline.pause();
            if (isBossMode && bossAttack != null) bossAttack.pause();
            System.out.println("=== GAME PAUSED ===");
        } else {
            if (fallTimeline != null && !isAnimatingLineClear) fallTimeline.play();
            if (isBossMode && bossAttack != null) bossAttack.play();
            System.out.println("=== GAME RESUMED ===");
        }
    }

    /**
     * Handles the P/p keyboard shortcut for pause/resume.
     *
     * <p>Called by the GUI controller when the P key is pressed.
     * Does nothing if game is over or won.</p>
     */
    public void handlePauseKey() {
        if (isGameOver.get() || isGameWon.get()) return;
        togglePause();
    }

    /**
     * Handles the N/n keyboard shortcut for starting a new game.
     *
     * <p>Called by the GUI controller when the N key is pressed.
     * Immediately starts a new game without confirmation.</p>
     */
    public void handleNewGameKey() {
        startGame();
    }

    /**
     * Resumes the game from a paused state.
     *
     * <p>Simply calls {@link #togglePause()} if the game is not over or won.
     * This is a convenience method for UI controls.</p>
     */
    public void resumeGame() {
        if (!isGameOver.get() && !isGameWon.get()) togglePause();
    }

    /**
     * Quits the game and exits the application.
     *
     * <p>Performs cleanup of resources before exiting:</p>
     * <ul>
     *   <li>Stops all active timers</li>
     *   <li>Stops background music</li>
     *   <li>Exits the application</li>
     * </ul>
     */
    public void quitGame() {
        cleanup();
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    /**
     * Handles the game over sequence (defeat condition).
     *
     * <p>Performs the following actions:</p>
     * <ul>
     *   <li>Sets the game over state property</li>
     *   <li>Stops all active timers</li>
     *   <li>Logs the game over event</li>
     * </ul>
     *
     * <p><strong>Note:</strong> The GUI controller is responsible for
     * displaying the game over screen.</p>
     */
    public void gameOver() {
        System.out.println("=== GAME OVER ===");
        isGameOver.set(true);
        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();
    }

    /**
     * Handles the victory sequence when the boss is defeated.
     *
     * <p>Performs the following actions:</p>
     * <ul>
     *   <li>Sets the victory state property</li>
     *   <li>Stops all active timers</li>
     *   <li>Plays victory sound sequence</li>
     *   <li>Displays victory panel</li>
     *   <li>Disables game controls</li>
     * </ul>
     */
    public void gameWon() {
        System.out.println("=== VICTORY! BOSS DEFEATED! ===");
        isGameWon.set(true);

        // Stop all timers
        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();

        // Play victory sound
        playVictorySound();

        // Display YOU WIN panel
        displayYouWinPanel();

        // Disable game controls
        disableGameControls();
    }

    /**
     * Plays the victory sound sequence.
     *
     * <p>Uses {@link SoundManager} to play victory sounds on the
     * JavaFX application thread.</p>
     */
    private void playVictorySound() {
        Platform.runLater(() -> {
            SoundManager.playVictorySequence();
        });
    }

    /**
     * Displays the "YOU WIN" victory panel.
     *
     * <p>Calls the GUI controller to show the victory panel with
     * appropriate styling. Executes on JavaFX Application Thread.</p>
     */
    private void displayYouWinPanel() {
        Platform.runLater(() -> {
            viewGuiController.showVictoryPanel();
            System.out.println("Displaying YOU WIN panel");
        });
    }

    /**
     * Disables game controls after victory.
     *
     * <p>Game controls are automatically disabled because:</p>
     * <ol>
     *   <li>{@code isGameWon} is set to true, which prevents input handling</li>
     *   <li>All timers are stopped</li>
     * </ol>
     */
    private void disableGameControls() {
        System.out.println("Game controls disabled - VICTORY!");
    }

    /**
     * Cleans up resources when the game ends or application exits.
     *
     * <p>Stops all animation timers and cleans up sound resources.
     * Should be called before application exit.</p>
     */
    public void cleanup() {
        if (fallTimeline != null) {
            fallTimeline.stop();
        }
        if (bossAttack != null) {
            bossAttack.stop();
        }
        SoundManager.cleanup();
    }

    /**
     * Alias for {@link #startGame()} for compatibility with interfaces.
     */
    public void newGame() {
        startGame();
    }

    // ==================== STATE QUERY METHODS ====================

    /**
     * Checks if the game is currently paused.
     *
     * @return {@code true} if the game is paused, {@code false} otherwise
     */
    public boolean isPaused() {
        return isPause.get();
    }

    /**
     * Checks if the game is over (defeat condition).
     *
     * @return {@code true} if the game is over, {@code false} otherwise
     */
    public boolean isGameOver() {
        return isGameOver.get();
    }

    /**
     * Checks if the game has been won (victory condition).
     *
     * @return {@code true} if the game is won, {@code false} otherwise
     */
    public boolean isGameWon() {
        return isGameWon.get();
    }

    // ==================== GAME MECHANICS ====================

    /**
     * Activates a power-up effect.
     *
     * <p>Currently shows a power-up notification and adds bonus points
     * to the score. Can be extended for different power-up types.</p>
     */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    /**
     * Initializes the falling timeline for automatic piece descent.
     *
     * <p>Creates an indefinite timeline that calls {@link #handleAutoFall()}
     * at intervals determined by the current level's fall speed.
     * The timeline respects pause, game over, and animation states.</p>
     */
    private void initFallingTimeline() {
        // Start with Level 1 speed
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED_LEVEL_1),
                e -> {
                    if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
                        handleAutoFall();
                    }
                }
        ));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    /**
     * Updates the falling speed based on the current level.
     *
     * <p>Stops the current timeline, creates a new one with the
     * appropriate speed for the current level, and restarts it
     * if the game is not paused, over, or won.</p>
     *
     * <p><strong>Fall Speeds:</strong></p>
     * <ul>
     *   <li>Level 1: {@value #BASE_FALL_SPEED_LEVEL_1}ms</li>
     *   <li>Level 2: {@value #BASE_FALL_SPEED_LEVEL_2}ms</li>
     *   <li>Level 3/Boss: {@value #BASE_FALL_SPEED_LEVEL_3}ms</li>
     * </ul>
     */
    private void updateFallSpeed() {
        int currentLevel = level.get();
        int speed;

        // Set different speeds for each level
        switch (currentLevel) {
            case 1:
                speed = BASE_FALL_SPEED_LEVEL_1;
                break;
            case 2:
                speed = BASE_FALL_SPEED_LEVEL_2;
                break;
            case 3:
                speed = BASE_FALL_SPEED_LEVEL_3;
                break;
            default:
                // Progressive speed increase for levels beyond 3
                speed = Math.max(50, BASE_FALL_SPEED_LEVEL_3 - (currentLevel - 3) * 30);
        }

        System.out.println("Updating fall speed to: " + speed + "ms for Level " + currentLevel);

        if (fallTimeline != null) {
            fallTimeline.stop();
            fallTimeline.getKeyFrames().clear();
            fallTimeline.getKeyFrames().add(new KeyFrame(
                    Duration.millis(speed),
                    e -> {
                        if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
                            handleAutoFall();
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
                fallTimeline.play();
            }
        }
    }

    /**
     * Updates the score display with a new score value.
     *
     * @param newScore The new score value to display
     */
    public void updateScore(int newScore) {
        scoreValue.set(newScore);
    }

    /**
     * Updates the level and adjusts fall speed accordingly.
     *
     * @param newLevel The new level value (should be 1-3)
     */
    public void updateLevel(int newLevel) {
        level.set(newLevel);
        updateFallSpeed();
    }

    /**
     * Updates game statistics when lines are cleared.
     *
     * <p>Performs the following actions:</p>
     * <ul>
     *   <li>Updates lines count and total lines cleared</li>
     *   <li>If in boss mode, tracks boss defeat progress</li>
     *   <li>Updates score using the {@link Score} class</li>
     *   <li>Checks for level progression (if not in boss mode)</li>
     *   <li>Triggers victory condition if boss is defeated</li>
     * </ul>
     *
     * @param cleared Number of lines cleared in the current move (1-4)
     */
    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        System.out.println("Lines cleared: " + cleared);

        // Update lines count
        lines.set(lines.get() + cleared);
        linesClearedTotal += cleared;

        // If in boss mode, track boss defeat progress
        if (isBossMode) {
            bossLinesCleared += cleared;
            System.out.println("Boss progress: " + bossLinesCleared + "/" + bossLinesToDefeat + " lines cleared");

            // Check victory condition
            if (bossLinesCleared >= bossLinesToDefeat) {
                gameWon();
                return;
            }
        }

        // Update score using the Score class
        score.addLines(cleared);
        int newScore = score.getScore();
        scoreValue.set(newScore);

        // Check for level progression (only if not in boss mode)
        updateLevel();
    }

    /**
     * Updates the current level based on total lines cleared.
     *
     * <p>Level progression rules:</p>
     * <ul>
     *   <li><strong>Level 1 → Level 2:</strong> When total lines ≥ 10</li>
     *   <li><strong>Level 2 → Level 3 (Boss):</strong> When total lines ≥ 25</li>
     * </ul>
     *
     * <p>Once in boss mode (Level 3), no further level progression occurs.</p>
     */
    private void updateLevel() {
        if (isBossMode) return; // Already in boss level

        int currentLevel = level.get();

        if (currentLevel == 1 && linesClearedTotal >= linesNeeded[1]) {
            level.set(2);
            updateFallSpeed();
            System.out.println("=== LEVEL UP! Now Level 2 (Faster: " + BASE_FALL_SPEED_LEVEL_2 + "ms) ===");
        }
        else if (currentLevel == 2 && linesClearedTotal >= linesNeeded[2]) {
            level.set(3);
            isBossMode = true;
            bossLinesCleared = 0;
            updateFallSpeed();
            startBossMode();
            System.out.println("=== BOSS LEVEL ACTIVATED! Level 3 (Fastest: " + BASE_FALL_SPEED_LEVEL_3 + "ms) ===");
            System.out.println("=== DEFEAT BOSS by clearing " + bossLinesToDefeat + " lines! ===");
        }
    }

    /**
     * Notifies the GUI controller about boss mode activation.
     *
     * <p>This helps synchronize visual effects with game logic by
     * calling the GUI controller's setBossLevel method if available.
     * Executes on JavaFX Application Thread.</p>
     */
    public void notifyBossModeActivation() {
        Platform.runLater(() -> {
            if (viewGuiController != null) {
                try {
                    viewGuiController.getClass().getMethod("setBossLevel", int.class)
                            .invoke(viewGuiController, 3);
                } catch (Exception e) {
                    System.out.println("GUI controller doesn't have setBossLevel method");
                }
            }
        });
    }

    /**
     * Starts boss mode special effects and attacks.
     *
     * <p>Activates boss mode, notifies the GUI, and starts a timeline
     * that adds garbage lines to the board every 10 seconds.
     * Boss attacks are skipped if the game is paused, over, won, or
     * animating line clears.</p>
     */
    private void startBossMode() {
        System.out.println("=== STARTING BOSS MODE ===");

        // Notify GUI about boss mode
        notifyBossModeActivation();

        // Every 10 seconds, add a garbage line
        bossAttack = new Timeline(new KeyFrame(
                Duration.seconds(10),
                e -> {
                    // Do a quick state check first
                    if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
                        System.out.println("Boss attack skipped (paused/gameover/victory/animating).");
                        return;
                    }

                    System.out.println("=== BOSS ATTACK: Adding garbage line ===");

                    // Ensure board mutation + GUI refresh happen on JavaFX thread
                    Platform.runLater(() -> {
                        try {
                            board.addGarbageLine();

                            // Refresh view safely
                            viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
                            viewGuiController.refreshBrick(board.getViewData());
                        } catch (Exception ex) {
                            System.err.println("Error during boss attack: " + ex);
                        }
                    });
                }
        ));
        bossAttack.setCycleCount(Timeline.INDEFINITE);
        bossAttack.play();
    }

    /**
     * Processes line clearing using the board's built-in method.
     *
     * @return {@link ClearRow} object containing information about cleared rows,
     *         or {@code null} if no rows were cleared
     */
    private ClearRow processLineClearing() {
        ClearRow clearRow = board.clearRows();

        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            return null;
        }

        System.out.println("Rows cleared: " + clearRow.getLinesRemoved() + ", visual rows: " + clearRow.getClearedRows());

        // Update game stats with the cleared lines
        onLinesCleared(clearRow.getLinesRemoved());

        return clearRow;
    }

    /**
     * Plays line clear animation using the GUI controller's animation system.
     *
     * <p>If the GUI controller supports animations, uses its animation system.
     * Otherwise, executes the callback immediately as a fallback.</p>
     *
     * @param clearRow The ClearRow data containing line clearing information
     * @param onComplete Callback to execute after animation completes
     */
    private void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        try {
            viewGuiController.getClass().getMethod("playLineClearAnimation", ClearRow.class, Runnable.class)
                    .invoke(viewGuiController, clearRow, onComplete);
            System.out.println("Using GUI controller animation");
        } catch (Exception e) {
            // Fallback: Just execute the callback immediately
            System.out.println("No animation support, executing callback immediately");
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }

    // ==================== MOVEMENT PROCESSING ====================

    /**
     * Handles automatic piece falling triggered by the timeline.
     *
     * <p>Called at regular intervals by the fallTimeline to move
     * the current piece down automatically. Delegates to
     * {@link #processDownMovement(EventSource)} with AUTO source.</p>
     */
    private void handleAutoFall() {
        System.out.println("=== AUTO FALL TRIGGERED ===");
        DownData result = processDownMovement(EventSource.AUTO);
        if (result != null) {
            viewGuiController.handleDownResult(result);
        }
    }

    /**
     * Handles user-initiated down movement (DOWN key press).
     *
     * <p>Implements {@link InputEventListener#onDownEvent(MoveEvent)}.
     * Processes down movement and updates GUI if successful.</p>
     *
     * @param event The MoveEvent containing event details
     * @return DownData object containing the result of the movement,
     *         or {@code null} if movement was blocked by game state
     */
    @Override
    public DownData onDownEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return null;
        }

        System.out.println("=== USER DOWN EVENT ===");
        DownData result = processDownMovement(event.getEventSource());
        if (result != null && event.getEventSource() == EventSource.USER) {
            viewGuiController.handleDownResult(result);
        }
        return result;
    }

    /**
     * Processes down movement with proper timing sequence.
     *
     * <p>Handles the complete sequence of moving a piece down,
     * checking for locking, processing line clearing, and spawning
     * new pieces with proper animation timing.</p>
     *
     * <p><strong>Sequence:</strong></p>
     * <ol>
     *   <li>Attempt to move brick down</li>
     *   <li>If brick locks:
     *     <ol type="a">
     *       <li>Process power-ups if applicable</li>
     *       <li>Check for line clearing</li>
     *       <li>If lines cleared:
     *         <ol type="i">
     *           <li>Start animation</li>
     *           <li>Pause game timers</li>
     *           <li>Play animation with callback to spawn new brick</li>
     *         </ol>
     *       </li>
     *       <li>If no lines cleared: spawn new brick immediately</li>
     *     </ol>
     *   </li>
     *   <li>Return movement result data</li>
     * </ol>
     *
     * @param source The source of the movement (USER or AUTO)
     * @return DownData object containing the result of the movement,
     *         or {@code null} if movement was blocked by game state
     */
    private DownData processDownMovement(EventSource source) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return null;
        }

        System.out.println("=== PROCESS DOWN MOVEMENT - Source: " + source + " ===");

        // Step 1: Attempt to move brick down
        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;
        boolean isLocked = false;

        System.out.println("Brick moved down: " + moved);

        if (!moved) {
            // Piece is locked
            isLocked = true;
            System.out.println("BRICK LOCKED - Starting proper sequence");

            // Handle power-ups (if any)
            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            // Get the CURRENT board state BEFORE any changes
            int[][] boardStateBeforeClear = board.getVisibleBoardMatrix();

            // Process line clearing (this only checks and clears, doesn't spawn new brick)
            clearRow = board.clearRows();

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Rows cleared: " + clearRow.getLinesRemoved());

                // Update game stats
                onLinesCleared(clearRow.getLinesRemoved());

                // Check if victory was achieved
                if (isGameWon.get()) {
                    return null;
                }

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Pause boss attacks during animation
                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
                }

                // Play animation with callback to continue sequence
                playLineClearAnimation(clearRow, () -> {
                    spawnNewBrickAfterClearing();
                });

                // Return early - animation will handle the rest
                return new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBeforeClear,
                        isLocked
                );
            } else {
                // No rows cleared, spawn new brick immediately
                System.out.println("No rows cleared, spawning new brick");
                spawnNewBrickAfterClearing();
            }

            System.out.println("Post-lock processing complete");
        } else if (source == EventSource.USER) {
            // Award points for user-initiated moves
            score.addSoftDrop(1);
            scoreValue.set(score.getScore());
        }

        // Return data with CURRENT state
        DownData result = new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getVisibleBoardMatrix(),
                isLocked
        );

        System.out.println("DownData created - Locked: " + isLocked + ", Has cleared rows: " + (clearRow != null));
        return result;
    }

    /**
     * Spawns a new brick after line clearing animation completes.
     *
     * <p>Handles the sequence after line clearing:</p>
     * <ol>
     *   <li>Spawns new brick</li>
     *   <li>Checks for game over (if no space for new brick)</li>
     *   <li>Refreshes GUI with new state</li>
     *   <li>Resumes game timers if not paused</li>
     * </ol>
     */
    private void spawnNewBrickAfterClearing() {
        System.out.println("=== SPAWNING NEW BRICK AFTER CLEARING ===");

        // Spawn new brick
        boolean newBrickCreated = board.createNewBrick();

        if (!newBrickCreated) {
            System.out.println("GAME OVER DETECTED - Cannot spawn new brick");
            gameOver();
            viewGuiController.gameOver();
            return;
        }

        // Refresh GUI with new state
        viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
        viewGuiController.refreshBrick(board.getViewData());
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        // Resume game
        isAnimatingLineClear = false;
        if (!isPause.get() && !isGameOver.get() && !isGameWon.get()) {
            if (fallTimeline != null) {
                fallTimeline.play();
            }
            // Resume boss attacks if in boss mode
            if (isBossMode && bossAttack != null) {
                bossAttack.play();
            }
        }

        System.out.println("New brick spawned successfully");
    }

    /**
     * Handles left movement (LEFT key press).
     *
     * @param event The MoveEvent containing event details
     * @return ViewData object for the updated brick position,
     *         or current position if movement blocked
     */
    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        if (board.moveBrickLeft()) {
            ViewData viewData = board.getViewData();
            viewGuiController.refreshBrick(viewData);
            return viewData;
        }
        return board.getViewData();
    }

    /**
     * Handles right movement (RIGHT key press).
     *
     * @param event The MoveEvent containing event details
     * @return ViewData object for the updated brick position,
     *         or current position if movement blocked
     */
    @Override
    public ViewData onRightEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        if (board.moveBrickRight()) {
            ViewData viewData = board.getViewData();
            viewGuiController.refreshBrick(viewData);
            return viewData;
        }
        return board.getViewData();
    }

    /**
     * Handles rotation events (Z, X, or UP key press).
     *
     * @param event The MoveEvent containing event details and rotation direction
     * @return ViewData object for the updated brick position,
     *         or current position if rotation blocked
     */
    @Override
    public ViewData onRotateEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        BrickRotator brick = board.getCurrentBrick();
        if (brick != null) {
            boolean rotated = false;
            if (event.getEventType() == EventType.ROTATE_LEFT) {
                rotated = board.rotateLeftBrick();
            } else {
                rotated = board.rotateRightBrick();
            }

            if (rotated) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
                return viewData;
            }
        }
        return board.getViewData();
    }

    /**
     * Creates a new game (alias for {@link #startGame()}).
     *
     * <p>Implements the {@link InputEventListener} interface method.</p>
     */
    @Override
    public void createNewGame() {
        startGame();
    }

    /**
     * Spawns the next piece programmatically.
     *
     * <p>Used when a new piece needs to be spawned outside of the
     * normal movement sequence (e.g., after game initialization).</p>
     *
     * @return ViewData for the new brick, or {@code null} if game over
     */
    @Override
    public ViewData spawnNextPiece() {
        if (isGameOver.get() || isGameWon.get()) {
            return null;
        }

        System.out.println("=== MANUAL SPAWN NEXT PIECE ===");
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

    /**
     * Handles sliding movement for continuous left/right movement.
     *
     * <p>Implements a delay system for smoother continuous movement
     * when arrow keys are held down. Uses initial delay and repeat
     * interval for responsive yet controllable movement.</p>
     *
     * @param moveLeftPressed Whether the left arrow key is pressed
     * @param moveRightPressed Whether the right arrow key is pressed
     */
    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) return;

        slideDelay += 100;
        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickLeft()) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickRight()) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }

    // ==================== INPUT EVENT HANDLING ====================

    /**
     * Handles key press events from the GUI.
     *
     * <p>Implements the {@link InputEventListener} interface method for
     * processing keyboard input during gameplay. Maps key codes to
     * appropriate game actions.</p>
     *
     * <p><strong>Key Bindings:</strong></p>
     * <ul>
     *   <li><strong>LEFT:</strong> Move brick left</li>
     *   <li><strong>RIGHT:</strong> Move brick right</li>
     *   <li><strong>DOWN:</strong> Move brick down (soft drop)</li>
     *   <li><strong>UP/X:</strong> Rotate brick clockwise</li>
     *   <li><strong>Z:</strong> Rotate brick counter-clockwise</li>
     *   <li><strong>P:</strong> Pause/resume game</li>
     *   <li><strong>N:</strong> Start new game</li>
     *   <li><strong>SPACE:</strong> Hard drop</li>
     * </ul>
     *
     * @param e The KeyEvent from JavaFX
     * @param isPause Whether the game is currently paused
     * @param isGameOver Whether the game is over
     * @param guiController The GUI controller reference
     */
    @Override
    public void handleKeyPressed(javafx.scene.input.KeyEvent e, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver || isAnimatingLineClear) return;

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
            case N:
                handleNewGameKey();
                break;
            case SPACE:
                hardDrop();
                break;
        }
    }

    /**
     * Handles key release events from the GUI.
     *
     * <p>Updates the sliding state when movement keys are released.</p>
     *
     * @param e The KeyEvent from JavaFX
     * @param slidingState The current sliding state to update
     */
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

    /**
     * Handles sliding movement based on current sliding state.
     *
     * <p>Called periodically to process continuous movement when
     * arrow keys are held down.</p>
     *
     * @param slidingState The current sliding state
     * @param isPause Whether the game is paused
     * @param isGameOver Whether the game is over
     * @param guiController The GUI controller reference
     */
    @Override
    public void handleSlidingMovement(SlidingState slidingState, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver || isAnimatingLineClear) return;
        handleSliding(slidingState.isMoveLeftPressed(), slidingState.isMoveRightPressed());
    }

    /**
     * Performs a hard drop (SPACE key).
     *
     * <p>Drops the current piece instantly to the bottom of the board,
     * awards points based on drop distance, and processes the result
     * including line clearing if applicable.</p>
     *
     * <p><strong>Point Calculation:</strong> Points awarded = drop distance × hard drop multiplier</p>
     */
    private void hardDrop() {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) return;

        System.out.println("=== HARD DROP INITIATED ===");

        int dropDistance = 0;
        int maxSafeDrop = board.getHeight() + SimpleBoard.HIDDEN_ROWS;

        // Perform the actual drop
        while (dropDistance < maxSafeDrop && board.moveBrickDown()) {
            dropDistance++;
        }

        System.out.println("Hard drop distance: " + dropDistance);

        if (dropDistance > 0) {
            // Award hard drop points
            score.addHardDrop(dropDistance);
            scoreValue.set(score.getScore());

            // Process the drop result - brick is now locked
            int[][] boardStateBefore = board.getVisibleBoardMatrix();

            // Check for line clearing
            ClearRow clearRow = board.clearRows();
            boolean isLocked = true;

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Hard drop cleared rows: " + clearRow.getLinesRemoved());

                // Update stats
                onLinesCleared(clearRow.getLinesRemoved());

                // Check if victory was achieved
                if (isGameWon.get()) {
                    return;
                }

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Pause boss attacks during animation
                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
                }

                // Play animation
                playLineClearAnimation(clearRow, () -> {
                    spawnNewBrickAfterClearing();
                });

                // Return early for animation
                DownData result = new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBefore,
                        isLocked
                );
                viewGuiController.handleDownResult(result);
                return;
            } else {
                // No rows cleared, spawn new brick immediately
                spawnNewBrickAfterClearing();
            }

            System.out.println("=== HARD DROP COMPLETED ===");
        }
    }

    // ==================== DEBUGGING AND DIAGNOSTICS ====================

    /**
     * Debug method to display current board state and game statistics.
     *
     * <p>Prints detailed information to the console including:</p>
     * <ul>
     *   <li>Game state (paused, game over, won, animating, boss mode)</li>
     *   <li>Statistics (level, lines, score, boss progress)</li>
     *   <li>Board matrix dimensions and filled cell counts</li>
     *   <li>Level progression status</li>
     * </ul>
     */
    public void debugBoardState() {
        System.out.println("=== GAME CONTROLLER BOARD STATE ===");
        System.out.println("Game State - Paused: " + isPause.get() + ", Game Over: " + isGameOver.get() +
                ", Game Won: " + isGameWon.get() + ", Animating: " + isAnimatingLineClear +
                ", Boss Mode: " + isBossMode);
        System.out.println("Stats - Level: " + level.get() + ", Lines: " + lines.get() +
                ", Total Lines: " + linesClearedTotal + ", Score: " + scoreValue.get());
        if (isBossMode) {
            System.out.println("Boss Progress: " + bossLinesCleared + "/" + bossLinesToDefeat + " lines cleared");
        }
        System.out.println("Level Progress - Lines to Level 2: " + Math.max(0, linesNeeded[1] - linesClearedTotal) +
                ", Lines to Level 3: " + Math.max(0, linesNeeded[2] - linesClearedTotal));

        int[][] visibleMatrix = board.getVisibleBoardMatrix();
        if (visibleMatrix != null) {
            System.out.println("Visible Matrix: " + visibleMatrix.length + "x" +
                    (visibleMatrix.length > 0 ? visibleMatrix[0].length : 0));

            // Count filled cells for debugging
            int filledCells = 0;
            for (int r = 0; r < visibleMatrix.length; r++) {
                int rowFilled = 0;
                for (int c = 0; c < visibleMatrix[r].length; c++) {
                    if (visibleMatrix[r][c] != 0) {
                        filledCells++;
                        rowFilled++;
                    }
                }
                if (rowFilled > 0) {
                    System.out.println("Row " + r + " has " + rowFilled + " filled cells");
                }
            }
            System.out.println("Total filled cells in visible matrix: " + filledCells);
        } else {
            System.out.println("ERROR: Visible matrix is NULL");
        }

        System.out.println("=== END BOARD STATE ===");
    }

    /**
     * Enhanced debug method to verify panel states.
     *
     * <p>Runs on the JavaFX application thread to safely check
     * and display current panel states. Useful for debugging
     * synchronization issues between game logic and GUI.</p>
     */
    public void verifyPanelStates() {
        Platform.runLater(() -> {
            System.out.println("=== PANEL STATE VERIFICATION ===");
            debugBoardState();
        });
    }

    /**
     * Forces a complete refresh of the game view.
     *
     * <p>Useful for debugging visual issues or synchronizing
     * the display after state changes. Executes on JavaFX
     * Application Thread.</p>
     */
    public void forceRefreshGameView() {
        Platform.runLater(() -> {
            System.out.println("=== FORCING GAME VIEW REFRESH ===");
            viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
            viewGuiController.refreshBrick(board.getViewData());
            viewGuiController.refreshNextPiece(board.getNextBrickViewData());
            debugBoardState();
        });
    }

    // ==================== PROPERTY GETTERS ====================

    /**
     * @return The pause state property for binding to UI controls
     */
    public BooleanProperty isPauseProperty() { return isPause; }

    /**
     * @return The game over state property for binding to UI controls
     */
    public BooleanProperty isGameOverProperty() { return isGameOver; }

    /**
     * @return The game won (victory) state property for binding to UI controls
     */
    public BooleanProperty isGameWonProperty() { return isGameWon; }

    /**
     * @return The current level property for binding to UI controls
     */
    public IntegerProperty levelProperty() { return level; }

    /**
     * @return The lines cleared property for binding to UI controls
     */
    public IntegerProperty linesProperty() { return lines; }

    /**
     * @return The current score property for binding to UI controls
     */
    public IntegerProperty scoreProperty() { return scoreValue; }

    /**
     * Checks if line clear animation is currently playing.
     *
     * @return {@code true} if line clear animation is active, {@code false} otherwise
     */
    public boolean isAnimatingLineClear() {
        return isAnimatingLineClear;
    }

    /**
     * Checks if boss mode is currently active.
     *
     * @return {@code true} if boss mode is active (Level 3), {@code false} otherwise
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Gets the total number of lines cleared in the current game.
     *
     * @return Total lines cleared across all levels
     */
    public int getTotalLinesCleared() {
        return linesClearedTotal;
    }

    /**
     * Gets the current fall speed in milliseconds based on the current level.
     *
     * @return The current fall speed in milliseconds
     */
    public int getCurrentFallSpeed() {
        int currentLevel = level.get();
        switch (currentLevel) {
            case 1: return BASE_FALL_SPEED_LEVEL_1;
            case 2: return BASE_FALL_SPEED_LEVEL_2;
            case 3: return BASE_FALL_SPEED_LEVEL_3;
            default: return BASE_FALL_SPEED_LEVEL_3;
        }
    }

    /**
     * Gets the number of lines cleared during boss mode.
     *
     * @return Lines cleared in boss mode (0 to {@link #bossLinesToDefeat})
     */
    public int getBossLinesCleared() {
        return bossLinesCleared;
    }

    /**
     * Gets the number of lines needed to defeat the boss.
     *
     * @return Lines required to win the game in boss mode
     */
    public int getBossLinesToDefeat() {
        return bossLinesToDefeat;
    }

    /**
     * Calculates the boss defeat progress as a percentage.
     *
     * @return Boss progress percentage (0-100), where 100 indicates victory
     */
    public int getBossProgressPercentage() {
        if (bossLinesToDefeat == 0) return 0;
        return Math.min(100, (bossLinesCleared * 100) / bossLinesToDefeat);
    }
}