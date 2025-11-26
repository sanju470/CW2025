package com.comp2042;

/**
 * Interface to handle game input events and create a new game.
 */
public interface InputEventListener {

    /**
     * Called when the DOWN key is pressed or the auto-drop triggers.
     */
    DownData onDownEvent(MoveEvent event);

    /**
     * Called when the LEFT key is pressed.
     */
    ViewData onLeftEvent(MoveEvent event);

    /**
     * Called when the RIGHT key is pressed.
     */
    ViewData onRightEvent(MoveEvent event);

    /**
     * Called when the ROTATE key is pressed.
     */
    ViewData onRotateEvent(MoveEvent event);

    /**
     * Called to start a new game.
     */
    void createNewGame();

    /**
     * Called to spawn the next piece after the current one locks.
     * Returns the ViewData of the new piece.
     */
    ViewData spawnNextPiece();


}
