package com.comp2042.logic.bricks;

/**
 * Interface for generating Tetris bricks.
 * Provides current and next brick for lookahead.
 */
public interface BrickGenerator {

    /**
     * Returns the next brick in the sequence and removes it from the queue.
     * @return Brick instance
     */
    Brick getBrick();

    /**
     * Returns the next brick without removing it from the queue.
     * Useful for previewing the upcoming brick.
     * @return Brick instance
     */
    Brick getNextBrick();
}
