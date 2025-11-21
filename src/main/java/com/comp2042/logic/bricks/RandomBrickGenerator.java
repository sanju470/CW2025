package com.comp2042.logic.bricks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates random Tetris bricks with a lookahead queue.
 */
public class RandomBrickGenerator implements BrickGenerator {

    private final List<Class<? extends Brick>> brickTypes;
    private final Deque<Brick> nextBricks = new ArrayDeque<>();
    private final int startX = 3; // Typical spawn X position
    private final int startY = 0; // Typical spawn Y position

    public RandomBrickGenerator() {
        brickTypes = new ArrayList<>();
        brickTypes.add(IBrick.class);
        brickTypes.add(JBrick.class);
        brickTypes.add(LBrick.class);
        brickTypes.add(OBrick.class);  // fixed here
        brickTypes.add(SBrick.class);
        brickTypes.add(TBrick.class);
        brickTypes.add(ZBrick.class);

        // Initialize lookahead queue with 2 bricks
        nextBricks.add(createRandomBrick());
        nextBricks.add(createRandomBrick());
    }

    /**
     * Returns a new instance of a random brick.
     */
    private Brick createRandomBrick() {
        try {
            int index = ThreadLocalRandom.current().nextInt(brickTypes.size());
            return brickTypes.get(index).getDeclaredConstructor(int.class, int.class)
                    .newInstance(startX, startY);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create random brick", e);
        }
    }

    @Override
    public Brick getBrick() {
        if (nextBricks.size() <= 1) {
            nextBricks.add(createRandomBrick());
        }
        return nextBricks.poll();
    }

    @Override
    public Brick getNextBrick() {
        return nextBricks.peek();
    }
}
