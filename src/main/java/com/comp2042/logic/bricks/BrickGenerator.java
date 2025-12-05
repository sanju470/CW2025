package com.comp2042.logic.bricks;

/**
 * Interface for generating Tetris bricks (tetrominoes).
 * Provides methods to get the current brick and preview the next brick.
 * Implementations control the brick generation sequence and randomness.
 */
public interface BrickGenerator {

    /**
     * Gets the current active brick for gameplay.
     *
     * @return The current Brick instance to be controlled by the player
     */
    Brick getBrick();

    /**
     * Gets the next brick that will appear after the current brick is placed.
     * Used for the "next piece" preview display.
     *
     * @return The next Brick instance that will enter play
     */
    Brick getNextBrick();
}