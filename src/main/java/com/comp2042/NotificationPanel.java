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

public class NotificationPanel extends BorderPane {

    private final Label messageLabel;

    // Particle effects constants
    private static final int PARTICLES_PER_CELL = 3;
    private static final int MAX_PARTICLES_ON_SCREEN = 80;
    private final Deque<Node> particleQueue = new ArrayDeque<>();

    /**
     * Constructor to display a message
     * @param text Message text to show
     */
    public NotificationPanel(String text) {
        this(text, Color.WHITE);
    }

    /**
     * Constructor with custom color
     * @param text Message text to show
     * @param color Text color
     */
    public NotificationPanel(String text, Color color) {
        setMinHeight(50);
        setMinWidth(150);

        messageLabel = new Label(text);
        messageLabel.getStyleClass().add("bonusStyle"); // Optional CSS class
        messageLabel.setTextFill(color);

        // Optional glow effect
        messageLabel.setEffect(new Glow(0.6));

        setCenter(messageLabel);
    }

    /**
     * Animate the panel (fade + slide) and remove from parent list after animation
     * @param parentList The ObservableList of Nodes this panel is added to (e.g., a Pane's children)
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

    // ============================
    // Particle Effects Logic
    // ============================

    /**
     * CRITICAL FIX: Spawn particle effects when brick locks - uses VISUAL coordinates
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
     * Animate individual particle with fade and movement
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
     * CRITICAL FIX: Animate line clear with scale and fade effects - uses VISUAL coordinates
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

    /**
     * Create a power-up activation animation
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

    /**
     * Clear all active particles
     */
    public void clearAllParticles(Pane gamePanel) {
        for (Node particle : particleQueue) {
            gamePanel.getChildren().remove(particle);
        }
        particleQueue.clear();
    }

    /**
     * Update the message dynamically
     * @param text New message
     */
    public void setMessage(String text) {
        messageLabel.setText(text);
    }

    /**
     * Update message color dynamically
     * @param color New text color
     */
    public void setMessageColor(Color color) {
        messageLabel.setTextFill(color);
    }
}