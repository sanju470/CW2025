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
 * Visual notification panel with particle effects and animations.
 * Used for displaying game events like scores, power-ups, and brick locks.
 * Includes particle system for visual feedback during gameplay events.
 */
public class NotificationPanel extends BorderPane {

    private final Label messageLabel;

    /** Number of particles spawned per filled brick cell */
    private static final int PARTICLES_PER_CELL = 3;
    /** Maximum number of particles allowed on screen to prevent performance issues */
    private static final int MAX_PARTICLES_ON_SCREEN = 80;
    /** Queue for managing active particles (FIFO for automatic cleanup) */
    private final Deque<Node> particleQueue = new ArrayDeque<>();

    /**
     * Creates a NotificationPanel with default white text.
     *
     * @param text The message to display
     */
    public NotificationPanel(String text) {
        this(text, Color.WHITE);
    }

    /**
     * Creates a NotificationPanel with custom text color.
     *
     * @param text The message to display
     * @param color The text color for the message
     */
    public NotificationPanel(String text, Color color) {
        setMinHeight(50);
        setMinWidth(150);

        messageLabel = new Label(text);
        messageLabel.getStyleClass().add("bonusStyle");
        messageLabel.setTextFill(color);

        // Add glow effect for better visibility
        messageLabel.setEffect(new Glow(0.6));

        setCenter(messageLabel);
    }

    /**
     * Shows the notification with a fade and slide animation, then removes itself.
     * Typically used for displaying score bonuses or temporary messages.
     *
     * @param parentList The ObservableList containing this panel (for removal)
     */
    public void showScore(ObservableList<Node> parentList) {
        // Fade out animation
        FadeTransition fade = new FadeTransition(Duration.millis(2000), this);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        // Slide up animation
        TranslateTransition slide = new TranslateTransition(Duration.millis(2500), this);
        slide.setByY(-40);

        // Combine animations
        ParallelTransition parallelTransition = new ParallelTransition(fade, slide);

        // Remove from parent when animation completes
        parallelTransition.setOnFinished(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                parentList.remove(NotificationPanel.this);
            }
        });

        parallelTransition.play();
    }

    /**
     * Spawns particle effects when a brick locks into place.
     * Creates small colored particles that fade and move randomly.
     *
     * @param gamePanel The game panel where particles should be added
     * @param brick The brick ViewData containing shape and position
     * @param cellSize The size of each grid cell in pixels
     */
    public void spawnLockParticles(Pane gamePanel, ViewData brick, double cellSize) {
        if (brick == null || gamePanel == null) return;

        int[][] shape = brick.getShape();
        int x = brick.getX(), y = brick.getY();

        System.out.println("DEBUG: Spawning particles at VISUAL coordinates (" + x + ", " + y + ")");

        // Iterate through each cell of the brick shape
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int visualRow = y + r;
                    int visualCol = x + c;

                    // Validate coordinates are within visible board
                    if (visualRow < 0 || visualRow >= SimpleBoard.DEFAULT_ROWS ||
                            visualCol < 0 || visualCol >= SimpleBoard.DEFAULT_COLS) {
                        continue;
                    }

                    Color color = ViewData.getFillColor(shape[r][c]);

                    // Spawn multiple particles per filled cell
                    for (int i = 0; i < PARTICLES_PER_CELL; i++) {
                        // Manage particle count to prevent performance issues
                        while (particleQueue.size() >= MAX_PARTICLES_ON_SCREEN) {
                            Node old = particleQueue.pollFirst();
                            if (old != null) gamePanel.getChildren().remove(old);
                        }

                        // Create particle at random position within the cell
                        Rectangle particle = new Rectangle(cellSize / 4.0, cellSize / 4.0, color);
                        particle.setTranslateX(visualCol * cellSize + Math.random() * cellSize);
                        particle.setTranslateY(visualRow * cellSize + Math.random() * cellSize);
                        particleQueue.addLast(particle);
                        gamePanel.getChildren().add(particle);

                        // Animate the particle
                        animateParticle(particle, gamePanel);
                    }
                }
            }
        }
    }

    /**
     * Animates an individual particle with random movement and fade out.
     *
     * @param particle The rectangle representing the particle
     * @param gamePanel The game panel containing the particle
     */
    private void animateParticle(Rectangle particle, Pane gamePanel) {
        // Random movement in any direction
        TranslateTransition tt = new TranslateTransition(Duration.millis(220), particle);
        tt.setByX((Math.random() - 0.5) * 20);
        tt.setByY((Math.random() - 0.5) * 20);

        // Fade out
        FadeTransition ft = new FadeTransition(Duration.millis(220), particle);
        ft.setFromValue(1);
        ft.setToValue(0);

        // Combine animations
        ParallelTransition pt = new ParallelTransition(tt, ft);
        pt.setOnFinished(_evt -> {
            // Clean up after animation completes
            particleQueue.remove(particle);
            gamePanel.getChildren().remove(particle);
        });
        pt.play();
    }

    /**
     * Animates the clearing of a single row with scale and fade effects.
     * Each cell in the row shrinks and fades out simultaneously.
     *
     * @param gamePanel The game panel (unused in current implementation)
     * @param row The row index to animate (in visual coordinates)
     * @param boardMatrix The board state matrix (unused in current implementation)
     * @param displayMatrix 2D array of Rectangle objects representing the display
     */
    public void animateLineClear(Pane gamePanel, int row, int[][] boardMatrix,
                                 Rectangle[][] displayMatrix) {
        if (displayMatrix == null || displayMatrix.length == 0 || boardMatrix == null) return;

        int visualRow = row;

        if (visualRow < 0 || visualRow >= displayMatrix.length) {
            System.out.println("DEBUG: Invalid visual row for animation: " + visualRow);
            return;
        }

        System.out.println("DEBUG: Animating line clear at VISUAL row: " + visualRow);

        List<Transition> transitions = new java.util.ArrayList<>();

        // Animate each cell in the row
        for (int c = 0; c < displayMatrix[0].length; c++) {
            Rectangle rect = displayMatrix[visualRow][c];
            if (rect == null) continue;

            // Only animate non-transparent cells
            if (rect.getFill() != Color.TRANSPARENT) {
                // Shrink to almost nothing
                ScaleTransition st = new ScaleTransition(Duration.millis(200), rect);
                st.setToX(0.01);
                st.setToY(0.01);

                // Fade out
                FadeTransition ft = new FadeTransition(Duration.millis(200), rect);
                ft.setToValue(0);

                // Combine animations
                ParallelTransition pt = new ParallelTransition(st, ft);
                transitions.add(pt);
            }
        }

        // Play all animations simultaneously
        if (!transitions.isEmpty()) {
            ParallelTransition rowClear = new ParallelTransition();
            rowClear.getChildren().addAll(transitions);
            rowClear.play();
        }
    }

    /**
     * Creates a dramatic power-up activation animation.
     * Displays a glowing label that scales up and fades out.
     *
     * @param gamePanel The panel where animation should play
     * @param powerUpType The name of the power-up to display
     */
    public void createPowerUpAnimation(Pane gamePanel, String powerUpType) {
        // Create power-up label
        Label powerUpLabel = new Label(powerUpType + " ACTIVATED!");
        powerUpLabel.setTextFill(Color.GOLD);
        powerUpLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        powerUpLabel.setEffect(new Glow(0.8));

        // Center the label on screen
        powerUpLabel.setLayoutX(gamePanel.getWidth() / 2 - 100);
        powerUpLabel.setLayoutY(gamePanel.getHeight() / 2);

        gamePanel.getChildren().add(powerUpLabel);

        // Scale up and down
        ScaleTransition scale = new ScaleTransition(Duration.millis(1000), powerUpLabel);
        scale.setFromX(0.1);
        scale.setFromY(0.1);
        scale.setToX(1.5);
        scale.setToY(1.5);
        scale.setAutoReverse(true);
        scale.setCycleCount(2);

        // Fade out
        FadeTransition fade = new FadeTransition(Duration.millis(2000), powerUpLabel);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        // Play animations simultaneously
        ParallelTransition animation = new ParallelTransition(scale, fade);
        animation.setOnFinished(_evt -> gamePanel.getChildren().remove(powerUpLabel));
        animation.play();
    }

    /**
     * Clears all active particles from the screen.
     *
     * @param gamePanel The panel containing the particles
     */
    public void clearAllParticles(Pane gamePanel) {
        for (Node particle : particleQueue) {
            gamePanel.getChildren().remove(particle);
        }
        particleQueue.clear();
    }

    /**
     * Updates the notification message text.
     *
     * @param text The new message text
     */
    public void setMessage(String text) {
        messageLabel.setText(text);
    }

    /**
     * Updates the notification message color.
     *
     * @param color The new text color
     */
    public void setMessageColor(Color color) {
        messageLabel.setTextFill(color);
    }
}