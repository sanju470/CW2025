package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

public class GameOverPanel extends BorderPane {

    private final Label gameOverLabel;
    private String currentMessage;

    /** Default constructor with "GAME OVER" text */
    public GameOverPanel() {
        this("GAME OVER");
    }

    /** Constructor with custom text */
    public GameOverPanel(String message) {
        gameOverLabel = new Label(message);
        currentMessage = message;

        // Apply CSS style class
        gameOverLabel.getStyleClass().add("gameOverStyle");

        // Center the label in the BorderPane
        setCenter(gameOverLabel);

        // Optional: ensure label alignment
        BorderPane.setAlignment(gameOverLabel, Pos.CENTER);
    }

    /** Allows changing the message dynamically */
    public void setMessage(String message) {
        gameOverLabel.setText(message);
        currentMessage = message;

        // Update style based on message
        if (message.contains("WIN") || message.contains("VICTORY") || message.contains("🎉")) {
            gameOverLabel.setStyle("-fx-font-family: 'Let's go Digital'; " +
                    "-fx-font-size: 32px; " +
                    "-fx-text-fill: #00ff00; " +
                    "-fx-background-color: rgba(0,0,0,0.85); " +
                    "-fx-background-radius: 10; " +
                    "-fx-padding: 20;");
        } else {
            gameOverLabel.setStyle("-fx-font-family: 'Let's go Digital'; " +
                    "-fx-font-size: 32px; " +
                    "-fx-text-fill: #ff0055; " +
                    "-fx-background-color: rgba(0,0,0,0.85); " +
                    "-fx-background-radius: 10; " +
                    "-fx-padding: 20;");
        }
    }

    /** Set as victory panel */
    public void setVictoryMode(int finalScore) {
        setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
    }

    /** Optional getter */
    public String getMessage() {
        return currentMessage;
    }

    /** Update final score for victory mode */
    public void updateFinalScore(int finalScore) {
        if (currentMessage.contains("🎉")) {
            setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
        }
    }
}