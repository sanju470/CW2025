package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

public class GameOverPanel extends BorderPane {

    private final Label gameOverLabel;

    /** Default constructor with "GAME OVER" text */
    public GameOverPanel() {
        this("GAME OVER");
    }

    /** Constructor with custom text */
    public GameOverPanel(String message) {
        gameOverLabel = new Label(message);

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
    }

    /** Optional getter */
    public String getMessage() {
        return gameOverLabel.getText();
    }
}
