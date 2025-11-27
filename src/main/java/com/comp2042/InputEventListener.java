package com.comp2042;

/**
 * Interface to handle game input events and manage game flow.
 * All user input should be forwarded to the implementing GameController,
 * which will handle movement, rotation, and piece locking safely.
 */
public interface InputEventListener {

    /**
     * Called when the DOWN key is pressed or when auto-drop triggers.
     * Should move the current piece down if possible or lock it if it cannot move.
     *
     * @param event MoveEvent containing the source of the event
     * @return DownData containing the updated view data, cleared rows, and board matrix
     */
    DownData onDownEvent(MoveEvent event);

    /**
     * Called when the LEFT key is pressed.
     * Should move the current piece left if the move is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after the move
     */
    ViewData onLeftEvent(MoveEvent event);

    /**
     * Called when the RIGHT key is pressed.
     * Should move the current piece right if the move is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after the move
     */
    ViewData onRightEvent(MoveEvent event);

    /**
     * Called when the ROTATE key is pressed.
     * Should rotate the current piece if the rotation is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after rotation
     */
    ViewData onRotateEvent(MoveEvent event);

    /**
     * Called to start a new game.
     * Should reset the board and spawn the first piece.
     */
    void createNewGame();

    /**
     * Called to spawn the next piece after the current one locks.
     * The implementing class should ensure the piece is valid and updates the view.
     *
     * @return ViewData of the new piece
     */
    ViewData spawnNextPiece();
}
