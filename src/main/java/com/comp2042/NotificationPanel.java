package com.comp2042;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.effect.Glow;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public class NotificationPanel extends BorderPane {

    private final Label messageLabel;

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
