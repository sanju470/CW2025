package com.comp2042;

public enum EventType {
    DOWN,
    LEFT,
    RIGHT,
    ROTATE,
    ROTATE_LEFT,
    ROTATE_RIGHT,
    LINE_CLEARED,      // New: When a line is cleared
    TETRIS_CLEARED,    // New: When 4 lines are cleared (Tetris)
    SCORE_UPDATED,     // New: When score changes
    LEVEL_UP          // New: When player levels up
}