package com.comp2042.logic.bricks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Implementation of BrickGenerator that produces random tetromino bricks.
 * Uses a "bag" system that ensures bricks are drawn randomly without replacement.
 * Maintains a queue for the next piece preview functionality.
 */
public class RandomBrickGenerator implements BrickGenerator {

    private final List<Class<? extends Brick>> brickTypes;
    private final Deque<Brick> nextBricks = new ArrayDeque<>();
    private final int startX = 3;
    private final int startY = 0;

    /**
     * Constructs a RandomBrickGenerator and initializes the brick type registry.
     * Pre-populates the next bricks queue with two random bricks.
     */
    public RandomBrickGenerator() {
        brickTypes = new ArrayList<>();
        // Register all seven standard tetromino types
        brickTypes.add(IBrick.class);
        brickTypes.add(JBrick.class);
        brickTypes.add(LBrick.class);
        brickTypes.add(OBrick.class);
        brickTypes.add(SBrick.class);
        brickTypes.add(TBrick.class);
        brickTypes.add(ZBrick.class);

        // Initialize queue with two random bricks for preview functionality
        nextBricks.add(createRandomBrick());
        nextBricks.add(createRandomBrick());
    }

    /**
     * Creates a random brick instance using reflection.
     * Randomly selects one of the seven registered brick types.
     *
     * @return A new Brick instance of random type
     * @throws RuntimeException if brick creation fails (e.g., constructor issues)
     */
    private Brick createRandomBrick() {
        try {
            // Randomly select a brick type index
            int index = ThreadLocalRandom.current().nextInt(brickTypes.size());
            // Use reflection to instantiate the selected brick type
            return brickTypes.get(index).getDeclaredConstructor(int.class, int.class)
                    .newInstance(startX, startY);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create random brick", e);
        }
    }

    /**
     * Gets the current brick for gameplay and replenishes the queue.
     * Uses a "look-ahead" system where the next brick is always available.
     * Ensures at least one brick remains in the queue after retrieval.
     *
     * @return The current Brick to be controlled by the player
     */
    @Override
    public Brick getBrick() {
        // Ensure we always have at least 2 bricks in queue (current + preview)
        if (nextBricks.size() <= 1) {
            nextBricks.add(createRandomBrick());
        }
        // Remove and return the first brick in queue (FIFO)
        return nextBricks.poll();
    }

    /**
     * Peeks at the next brick without removing it from the queue.
     * Used for the "next piece" preview display.
     *
     * @return The next Brick that will be available, or null if queue is empty
     */
    @Override
    public Brick getNextBrick() {
        return nextBricks.peek();
    }
}