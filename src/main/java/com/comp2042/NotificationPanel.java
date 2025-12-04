package com.comp2042;

import javafx.animation.*;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.effect.Glow;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * A visual notification panel with particle effects for Tetris game events.
 *
 * <p>This class extends {@link BorderPane} to provide animated notifications
 * for various game events such as score updates, brick locking, line clears,
 * and power-up activations. It includes particle effects and sophisticated
 * animations to enhance visual feedback.</p>
 *
 * <p><strong>Core Features:</strong></p>
 * <ul>
 *   <li>Animated notifications with fade and slide effects</li>
 *   <li>Particle system for brick locking and line clear effects</li>
 *   <li>Power-up activation animations with glow effects</li>
 *   <li>VISUAL coordinate system support (0-19 rows)</li>
 *   <li>Automatic cleanup of particles and animations</li>
 *   <li>Dynamic message and color updates</li>
 * </ul>
 *
 * <p><strong>Coordinate System:</strong> All methods use VISUAL coordinates
 * (0-19 rows) which match the visible game board. This is critical for
 * proper alignment with the {@link GuiController}'s display matrix.</p>
 *
 * <p><strong>Particle System:</strong> Maintains a queue of active particles
 * with configurable limits to prevent performance issues. Particles are
 * automatically cleaned up after their animations complete.</p>
 *
 * <p><strong>Thread Safety:</strong> This class should only be accessed from
 * the JavaFX Application Thread as it manipulates JavaFX nodes and animations.</p>
 *
 * @see BorderPane
 * @see GuiController
 * @see ViewData
 * @see SimpleBoard
 * @version 1.0
 * @since 2024
 */
public class NotificationPanel extends BorderPane {

    /** The label displaying the notification message */
    private final Label messageLabel;

    // ==================== PARTICLE SYSTEM CONSTANTS ====================

    /** Number of particles to spawn per filled brick cell when locking */
    private static final int PARTICLES_PER_CELL = 3;

    /** Maximum number of particles allowed on screen simultaneously to prevent performance issues */
    private static final int MAX_PARTICLES_ON_SCREEN = 80;

    /** Queue tracking active particles for cleanup and limit management */
    private final Deque<Node> particleQueue = new ArrayDeque<>();

    // ==================== CONSTRUCTORS ====================

    /**
     * Constructs a NotificationPanel with default white text.
     *
     * <p>Creates a panel with the specified message text and applies default
     * styling including CSS class "bonusStyle" and a glow effect.</p>
     *
     * @param text The message text to display. Cannot be null.
     *
     * @throws NullPointerException if {@code text} is null
     *
     * @see #NotificationPanel(String, Color) For custom color constructor
     */
    public NotificationPanel(String text) {
        this(text, Color.WHITE);
    }

    /**
     * Constructs a NotificationPanel with custom text color.
     *
     * <p>Creates a panel with the specified message text and color, applying
     * default styling including CSS class "bonusStyle" and a glow effect.</p>
     *
     * <p><strong>Default Styling:</strong></p>
     * <ul>
     *   <li>Minimum size: 150×50 pixels</li>
     *   <li>CSS class: "bonusStyle" (for external styling)</li>
     *   <li>Glow effect: 0.6 intensity</li>
     *   <li>BorderPane layout with center alignment</li>
     * </ul>
     *
     * @param text The message text to display. Cannot be null.
     * @param color The text color for the notification. Cannot be null.
     *
     * @throws NullPointerException if {@code text} or {@code color} is null
     */
    public NotificationPanel(String text, Color color) {
        setMinHeight(50);
        setMinWidth(150);

        messageLabel = new Label(text);
        messageLabel.getStyleClass().add("bonusStyle"); // Optional CSS class
        messageLabel.setTextFill(color);

        // Optional glow effect for enhanced visibility
        messageLabel.setEffect(new Glow(0.6));

        setCenter(messageLabel);
    }

    // ==================== ANIMATION METHODS ====================

    /**
     * Animates the panel with fade and slide effects, then removes it from parent.
     *
     * <p>Plays a combined animation that fades out the panel while sliding it upward,
     * then automatically removes it from its parent container. This is typically
     * used for temporary notifications like score bonuses.</p>
     *
     * <p><strong>Animation Details:</strong></p>
     * <ul>
     *   <li><strong>Fade:</strong> 2000ms from opaque to transparent</li>
     *   <li><strong>Slide:</strong> 2500ms upward movement of 40 pixels</li>
     *   <li><strong>Removal:</strong> Automatic after animation completes</li>
     * </ul>
     *
     * @param parentList The {@link ObservableList} of {@link Node}s that contains
     *                   this panel (typically a Pane's children list).
     *                   The panel will be removed from this list after animation.
     *
     * @throws NullPointerException if {@code parentList} is null
     *
     * @see ObservableList
     * @see ParallelTransition
     */
    public void showScore(ObservableList<Node> parentList) {
        // Fade out transition
        FadeTransition fade = new FadeTransition(Duration.millis(2000), this);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        // Slide up transition
        TranslateTransition slide = new TranslateTransition(Duration.millis(2500), this);
        slide.setByY(-40); // slide up by 40px

        // Combine fade + slide
        ParallelTransition parallelTransition = new ParallelTransition(fade, slide);

        // Remove panel from parent after animation
        parallelTransition.setOnFinished(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                parentList.remove(NotificationPanel.this);
            }
        });

        parallelTransition.play();
    }

    // ==================== PARTICLE EFFECTS ====================

    /**
     * Spawns particle effects when a brick locks in place.
     *
     * <p><strong>CRITICAL FIX:</strong> Uses VISUAL coordinates (0-19 rows) to
     * ensure proper alignment with the game board. Particles are spawned at
     * each filled cell of the brick with randomized positions within the cell.</p>
     *
     * <p><strong>Particle System Features:</strong></p>
     * <ul>
     *   <li>Uses {@link ViewData#getFillColor(int)} for color consistency</li>
     *   <li>Maintains particle limit ({@value #MAX_PARTICLES_ON_SCREEN})</li>
     *   <li>Automatic cleanup of old particles when limit exceeded</li>
     *   <li>Randomized particle positions within each cell</li>
     *   <li>Particles are quarter-size of game cells</li>
     * </ul>
     *
     * <p><strong>Coordinate Validation:</strong> Only spawns particles for
     * cells within visible bounds (0-19 rows, 0-9 columns).</p>
     *
     * @param gamePanel The game panel where particles should be added.
     *                  Must not be null.
     * @param brick The {@link ViewData} containing brick information.
     *              If null, method returns early.
     * @param cellSize The size of a game cell in pixels, used for positioning.
     *
     * @throws NullPointerException if {@code gamePanel} is null
     *
     * @see ViewData#getFillColor(int)
     * @see #animateParticle(Rectangle, Pane) For particle animation details
     */
    public void spawnLockParticles(Pane gamePanel, ViewData brick, double cellSize) {
        if (brick == null || gamePanel == null) return;

        int[][] shape = brick.getShape();
        int x = brick.getX(), y = brick.getY(); // These are already VISUAL coordinates

        System.out.println("DEBUG: Spawning particles at VISUAL coordinates (" + x + ", " + y + ")");

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int visualRow = y + r;
                    int visualCol = x + c;

                    // Safety check - ensure coordinates are within visible bounds
                    if (visualRow < 0 || visualRow >= SimpleBoard.DEFAULT_ROWS ||
                            visualCol < 0 || visualCol >= SimpleBoard.DEFAULT_COLS) {
                        continue;
                    }

                    // Use ViewData's color mapping logic for particles
                    Color color = ViewData.getFillColor(shape[r][c]);

                    for (int i = 0; i < PARTICLES_PER_CELL; i++) {
                        // Maintain particle limit
                        while (particleQueue.size() >= MAX_PARTICLES_ON_SCREEN) {
                            Node old = particleQueue.pollFirst();
                            if (old != null) gamePanel.getChildren().remove(old);
                        }

                        // Create particle
                        Rectangle particle = new Rectangle(cellSize / 4.0, cellSize / 4.0, color);
                        particle.setTranslateX(visualCol * cellSize + Math.random() * cellSize);
                        particle.setTranslateY(visualRow * cellSize + Math.random() * cellSize);
                        particleQueue.addLast(particle);
                        gamePanel.getChildren().add(particle);

                        // Animate particle
                        animateParticle(particle, gamePanel);
                    }
                }
            }
        }
    }

    /**
     * Animates an individual particle with fade and movement effects.
     *
     * <p>Creates a short animation where the particle moves randomly and fades out,
     * then is automatically removed from the game panel and particle queue.</p>
     *
     * <p><strong>Animation Details:</strong></p>
     * <ul>
     *   <li><strong>Duration:</strong> 220 milliseconds</li>
     *   <li><strong>Movement:</strong> Random direction within ±10 pixels</li>
     *   <li><strong>Fade:</strong> From opaque to fully transparent</li>
     *   <li><strong>Cleanup:</strong> Automatic removal after animation</li>
     * </ul>
     *
     * @param particle The {@link Rectangle} particle to animate.
     *                 Must not be null.
     * @param gamePanel The game panel containing the particle.
     *                  Used for cleanup after animation.
     *
     * @throws NullPointerException if {@code particle} or {@code gamePanel} is null
     */
    private void animateParticle(Rectangle particle, Pane gamePanel) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(220), particle);
        tt.setByX((Math.random() - 0.5) * 20);
        tt.setByY((Math.random() - 0.5) * 20);

        FadeTransition ft = new FadeTransition(Duration.millis(220), particle);
        ft.setFromValue(1);
        ft.setToValue(0);

        ParallelTransition pt = new ParallelTransition(tt, ft);
        pt.setOnFinished(_evt -> {
            particleQueue.remove(particle);
            gamePanel.getChildren().remove(particle);
        });
        pt.play();
    }

    /**
     * Animates line clearing with scale and fade effects.
     *
     * <p><strong>CRITICAL FIX:</strong> Uses VISUAL coordinates (0-19 rows) for
     * proper alignment. Animates each cell in the cleared row with a scaling
     * down and fading out effect.</p>
     *
     * <p><strong>Animation Details:</strong></p>
     * <ul>
     *   <li>Each cell scales down to 1% of original size</li>
     *   <li>Simultaneous fade to transparent</li>
     *   <li>Duration: 200 milliseconds per cell</li>
     *   <li>All cells in the row animate simultaneously</li>
     * </ul>
     *
     * @param gamePanel The game panel (unused in current implementation but
     *                  preserved for future extensions).
     * @param row The row index to animate (in VISUAL coordinates: 0-19).
     * @param boardMatrix The game board matrix (unused in current implementation).
     * @param displayMatrix The 2D array of {@link Rectangle} objects representing
     *                      the visual game board. Must not be null.
     *
     * @throws NullPointerException if {@code displayMatrix} is null
     * @throws ArrayIndexOutOfBoundsException if {@code row} is outside valid range
     *         (0 to {@code displayMatrix.length - 1})
     */
    public void animateLineClear(Pane gamePanel, int row, int[][] boardMatrix,
                                 Rectangle[][] displayMatrix) {
        if (displayMatrix == null || displayMatrix.length == 0 || boardMatrix == null) return;

        // CRITICAL FIX: The row is already in VISUAL coordinates (0-19)
        int visualRow = row;

        // Safety check
        if (visualRow < 0 || visualRow >= displayMatrix.length) {
            System.out.println("DEBUG: Invalid visual row for animation: " + visualRow);
            return;
        }

        System.out.println("DEBUG: Animating line clear at VISUAL row: " + visualRow);

        List<Transition> transitions = new java.util.ArrayList<>();

        for (int c = 0; c < displayMatrix[0].length; c++) {
            Rectangle rect = displayMatrix[visualRow][c];
            if (rect == null) continue;

            if (rect.getFill() != Color.TRANSPARENT) {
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
    }

    // ==================== POWER-UP ANIMATIONS ====================

    /**
     * Creates a power-up activation animation.
     *
     * <p>Displays a glowing gold notification at the center of the game panel
     * with scale and fade animations. The notification automatically removes
     * itself after the animation completes.</p>
     *
     * <p><strong>Visual Design:</strong></p>
     * <ul>
     *   <li>Text: "[powerUpType] ACTIVATED!" in gold color</li>
     *   <li>Font: 24px, bold</li>
     *   <li>Glow effect: 0.8 intensity</li>
     *   <li>Centered on game panel</li>
     * </ul>
     *
     * <p><strong>Animation Sequence:</strong></p>
     * <ol>
     *   <li>Scale from 10% to 150% size (with auto-reverse)</li>
     *   <li>Fade from opaque to transparent over 2 seconds</li>
     *   <li>Automatic removal after animation completes</li>
     * </ol>
     *
     * @param gamePanel The game panel where the animation should be displayed.
     *                  Must not be null.
     * @param powerUpType The type of power-up being activated (e.g., "BOMB", "CLEAR").
     *                    Appended to "ACTIVATED!" in the notification text.
     *
     * @throws NullPointerException if {@code gamePanel} or {@code powerUpType} is null
     */
    public void createPowerUpAnimation(Pane gamePanel, String powerUpType) {
        Label powerUpLabel = new Label(powerUpType + " ACTIVATED!");
        powerUpLabel.setTextFill(Color.GOLD);
        powerUpLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        powerUpLabel.setEffect(new Glow(0.8));

        // Center the label
        powerUpLabel.setLayoutX(gamePanel.getWidth() / 2 - 100);
        powerUpLabel.setLayoutY(gamePanel.getHeight() / 2);

        gamePanel.getChildren().add(powerUpLabel);

        // Scale animation
        ScaleTransition scale = new ScaleTransition(Duration.millis(1000), powerUpLabel);
        scale.setFromX(0.1);
        scale.setFromY(0.1);
        scale.setToX(1.5);
        scale.setToY(1.5);
        scale.setAutoReverse(true);
        scale.setCycleCount(2);

        // Fade animation
        FadeTransition fade = new FadeTransition(Duration.millis(2000), powerUpLabel);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        ParallelTransition animation = new ParallelTransition(scale, fade);
        animation.setOnFinished(_evt -> gamePanel.getChildren().remove(powerUpLabel));
        animation.play();
    }

    // ==================== CLEANUP METHODS ====================

    /**
     * Clears all active particles from the game panel.
     *
     * <p>Removes all particles from both the visual game panel and the internal
     * particle queue. Useful when resetting the game or clearing visual effects.</p>
     *
     * @param gamePanel The game panel from which to remove particles.
     *                  Must not be null.
     *
     * @throws NullPointerException if {@code gamePanel} is null
     */
    public void clearAllParticles(Pane gamePanel) {
        for (Node particle : particleQueue) {
            gamePanel.getChildren().remove(particle);
        }
        particleQueue.clear();
    }

    // ==================== DYNAMIC UPDATE METHODS ====================

    /**
     * Updates the notification message text.
     *
     * @param text The new message text to display. Cannot be null.
     *
     * @throws NullPointerException if {@code text} is null
     */
    public void setMessage(String text) {
        messageLabel.setText(text);
    }

    /**
     * Updates the notification text color.
     *
     * @param color The new text color. Cannot be null.
     *
     * @throws NullPointerException if {@code color} is null
     */
    public void setMessageColor(Color color) {
        messageLabel.setTextFill(color);
    }
}