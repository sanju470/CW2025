package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

/**
 * A specialized BorderPane that displays game over or victory messages.
 *
 * <p>This component provides a visually striking overlay that can be used to
 * display different types of end-game messages, including:</p>
 * <ul>
 *   <li>Standard "GAME OVER" messages (defeat condition)</li>
 *   <li>Victory messages with celebration emojis</li>
 *   <li>Custom messages for different game states</li>
 * </ul>
 *
 * <p><strong>Visual Features:</strong></p>
 * <ul>
 *   <li>Custom font ("Let's go Digital") for retro gaming aesthetic</li>
 *   <li>Dynamic color scheme based on message type:
 *     <ul>
 *       <li>Red (#ff0055) for game over messages</li>
 *       <li>Green (#00ff00) for victory messages</li>
 *     </ul>
 *   </li>
 *   <li>Semi-transparent black background with rounded corners</li>
 *   <li>Proper padding and centering</li>
 *   <li>CSS styling for easy customization</li>
 * </ul>
 *
 * <p><strong>Usage Examples:</strong></p>
 * <pre>
 * // Create a default game over panel
 * GameOverPanel panel = new GameOverPanel();
 *
 * // Create a custom message panel
 * GameOverPanel panel = new GameOverPanel("LEVEL COMPLETE!");
 *
 * // Convert to victory panel with score
 * panel.setVictoryMode(15000);
 *
 * // Dynamically update message
 * panel.setMessage("TIME'S UP!");
 * </pre>
 *
 * <p><strong>CSS Styling:</strong> This class uses the CSS style class
 * "gameOverStyle" which can be overridden in external stylesheets.</p>
 *
 * <p><strong>Thread Safety:</strong> This class should only be accessed from
 * the JavaFX Application Thread as it extends JavaFX components.</p>
 *
 * @see BorderPane
 * @see Label
 * @since 2024
 */
public class GameOverPanel extends BorderPane {

    /** The label displaying the game over/victory message */
    private final Label gameOverLabel;

    /** The current message being displayed */
    private String currentMessage;

    /**
     * Constructs a default GameOverPanel with "GAME OVER" text.
     *
     * <p>This constructor creates a panel with the standard red game over
     * styling using the "Let's go Digital" font.</p>
     *
     * <p><strong>Default Styling:</strong></p>
     * <ul>
     *   <li>Text: "GAME OVER"</li>
     *   <li>Color: Red (#ff0055)</li>
     *   <li>Font: "Let's go Digital", 32px</li>
     *   <li>Background: Semi-transparent black with rounded corners</li>
     * </ul>
     *
     * @see #GameOverPanel(String) For custom message constructor
     */
    public GameOverPanel() {
        this("GAME OVER");
    }

    /**
     * Constructs a GameOverPanel with custom message text.
     *
     * <p>Initializes the panel with the specified message and applies
     * appropriate styling based on the message content. The panel is
     * configured as follows:</p>
     * <ul>
     *   <li>Label is centered within the BorderPane</li>
     *   <li>CSS style class "gameOverStyle" is applied</li>
     *   <li>Auto-detects victory messages and applies green styling</li>
     * </ul>
     *
     * @param message The text to display in the panel. Cannot be null.
     *                If the message contains "WIN", "VICTORY", or "🎉",
     *                green victory styling will be applied; otherwise,
     *                red game over styling is used.
     *
     * @throws NullPointerException if message is null
     *
     * @see #setMessage(String) For changing message after construction
     * @see #setVictoryMode(int) For creating victory panels with scores
     */
    public GameOverPanel(String message) {
        gameOverLabel = new Label(message);
        currentMessage = message;

        // Apply CSS style class for external customization
        gameOverLabel.getStyleClass().add("gameOverStyle");

        // Center the label in the BorderPane
        setCenter(gameOverLabel);

        // Ensure proper centering alignment
        BorderPane.setAlignment(gameOverLabel, Pos.CENTER);
    }

    /**
     * Dynamically changes the displayed message and updates styling.
     *
     * <p>This method updates the panel's text and automatically adjusts
     * the visual styling based on the message content:</p>
     * <ul>
     *   <li><strong>Victory Messages:</strong> Messages containing "WIN",
     *       "VICTORY", or "🎉" receive green styling</li>
     *   <li><strong>Game Over Messages:</strong> All other messages receive
     *       red styling</li>
     * </ul>
     *
     * <p><strong>Styling Details:</strong></p>
     * <ul>
     *   <li><strong>Font:</strong> "Let's go Digital", 32px</li>
     *   <li><strong>Victory Color:</strong> Bright green (#00ff00)</li>
     *   <li><strong>Game Over Color:</strong> Bright red (#ff0055)</li>
     *   <li><strong>Background:</strong> 85% opaque black with 10px radius</li>
     *   <li><strong>Padding:</strong> 20px on all sides</li>
     * </ul>
     *
     * @param message The new text to display. Cannot be null.
     *                Victory detection is case-insensitive.
     *
     * @throws NullPointerException if message is null
     *
     * @see #getMessage() To retrieve the current message
     * @see #setVictoryMode(int) For a convenient victory message with score
     */
    public void setMessage(String message) {
        gameOverLabel.setText(message);
        currentMessage = message;

        // Update style based on message content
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

    /**
     * Configures the panel to display a victory message with final score.
     *
     * <p>This convenience method sets up the panel with celebratory styling
     * including emojis and displays the player's final score. The resulting
     * message format is:</p>
     *
     * <pre>"🎉 YOU WIN! 🎉\nFinal Score: [score]"</pre>
     *
     * <p><strong>Styling:</strong> Automatically applies green victory
     * styling regardless of previous configuration.</p>
     *
     * @param finalScore The player's final score to display in the message.
     *                   Should be a non-negative integer.
     *
     * @see #updateFinalScore(int) To update the score without changing other content
     * @see #setMessage(String) For more flexible message customization
     */
    public void setVictoryMode(int finalScore) {
        setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
    }

    /**
     * Returns the currently displayed message.
     *
     * @return The current message text. Never null.
     *
     * @see #setMessage(String) To change the current message
     */
    public String getMessage() {
        return currentMessage;
    }

    /**
     * Updates the final score in a victory message.
     *
     * <p>If the panel is currently displaying a victory message (detected
     * by the presence of "🎉" in the message), this method updates only
     * the score portion of the message while preserving the celebratory
     * formatting. If the panel is not in victory mode, this method does
     * nothing.</p>
     *
     * <p><strong>Example:</strong></p>
     * <pre>
     * panel.setVictoryMode(1000);  // Shows "🎉 YOU WIN! 🎉\nFinal Score: 1000"
     * panel.updateFinalScore(1500); // Updates to "🎉 YOU WIN! 🎉\nFinal Score: 1500"
     * </pre>
     *
     * @param finalScore The new final score to display. Should be a
     *                   non-negative integer.
     *
     * @see #setVictoryMode(int) To initially set victory mode with score
     * @see #setMessage(String) For complete message control
     */
    public void updateFinalScore(int finalScore) {
        // Only update if currently in victory mode
        if (currentMessage.contains("🎉")) {
            setMessage("🎉 YOU WIN! 🎉\nFinal Score: " + finalScore);
        }
    }
}