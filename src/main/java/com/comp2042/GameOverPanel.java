package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

/**
 * Custom JavaFX panel for displaying game over and victory messages.
 * Supports different styling for game over (loss) and victory (win) states.
 * Can be used as an overlay on top of the game board.
 */
public class GameOverPanel extends BorderPane {

    private final Label gameOverLabel;
    private String currentMessage;

    /**
     * Constructs a GameOverPanel with default "GAME OVER" message.
     */
    public GameOverPanel() {
        this("GAME OVER");
    }

    /**
     * Constructs a GameOverPanel with a custom message.
     *
     * @param message The initial message to display (e.g., "GAME OVER" or "YOU WIN!")
     */
    public GameOverPanel(String message) {
        gameOverLabel = new Label(message);
        currentMessage = message;

        // Apply CSS styling class for consistent theming
        gameOverLabel.getStyleClass().add("gameOverStyle");

        // Center the label in the panel
        setCenter(gameOverLabel);

        // Ensure label is centered within the BorderPane
        BorderPane.setAlignment(gameOverLabel, Pos.CENTER);
    }

    /**
     * Updates the displayed message with appropriate styling.
     * Automatically detects victory messages and applies special styling.
     *
     * @param message The new message to display
     */
    public void setMessage(String message) {
        gameOverLabel.setText(message);
        currentMessage = message;

        // Apply different styling for victory vs game over messages
        if (message.contains("WIN") || message.contains("VICTORY") || message.contains("🎉")) {
            // Victory styling: green text with celebration emoji
            gameOverLabel.setStyle("-fx-font-family: 'Let's go Digital'; " +
                    "-fx-font-size: 32px; " +
                    "-fx-text-fill: #00ff00; " +
                    "-fx-background-color: rgba(0,0,0,0.85); " +
                    "-fx-background-radius: 10; " +
                    "-fx-padding: 20;");
        } else {
            // Game over styling: red text
            gameOverLabel.setStyle("-fx-font-family: 'Let's go Digital'; " +
                    "-fx-font-size: 32px; " +
                    "-fx-text-fill: #ff0055; " +
                    "-fx-background-color: rgba(0,0,0,0.85); " +
                    "-fx-background-radius: 10; " +
                    "-fx-padding: 20;");
        }
    }

    /**
     * Sets the panel to victory mode with final score display.
     *
     * @param finalScore The player's final score to display
     */
    public void setVictoryMode(int finalScore) {
        setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
    }

    /**
     * Gets the current displayed message.
     *
     * @return The current message text
     */
    public String getMessage() {
        return currentMessage;
    }

    /**
     * Updates the final score in an existing victory message.
     * Only updates if the current message is a victory message.
     *
     * @param finalScore The new final score to display
     */
    public void updateFinalScore(int finalScore) {
        if (currentMessage.contains("🎉")) {
            setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
        }
    }
}