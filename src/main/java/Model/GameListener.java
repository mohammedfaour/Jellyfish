package Model;

/**
 * Observer of a {@link Game} (Observer design pattern, Practice 5).
 * <p>
 * The game is the <b>subject</b>: it keeps a list of listeners and tells each of them
 * when something happens. Listeners, such as the views of the game screen, register
 * with {@link Game#addListener(GameListener)} and update themselves from the game they
 * receive. The game does not know what the listeners are or how they show the change,
 * so new screens can follow the game without any change to the Model.
 * <p>
 * All methods have empty default bodies, so a listener overrides only the events it
 * needs.
 */
public interface GameListener {

    /**
     * Called after the current player rolled.
     *
     * @param game the game that changed
     * @param roll the value, the pieces that may move, and what happens next
     */
    default void diceRolled(Game game, RollResult roll) {
    }

    /**
     * Called after a piece moved, including captures and a piece reaching the finish.
     *
     * @param game   the game that changed
     * @param mover  the player who moved
     * @param result what happened in the move
     */
    default void pieceMoved(Game game, Player mover, MoveResult result) {
    }

    /**
     * Called when a player has answered a question, before its effect moves the piece
     * (FR-Q-05), so a listener knows the answer even if the effect ends the game.
     *
     * @param game        the game in which the question was asked
     * @param asked       the question, with the player who answered it
     * @param chosenIndex the option the player chose, 0 to 3
     */
    default void questionAnswered(Game game, AskedQuestion asked, int chosenIndex) {
    }

    /**
     * Called after an answered question moved a piece forward or back, or left it where it
     * was (FR-Q-06..09). The board and side panel can show the result (FR-UI-04, QUAL-07).
     *
     * @param game   the game that changed
     * @param result what the question effect did
     */
    default void questionEffectApplied(Game game, QuestionEffectResult result) {
    }

    /**
     * Called after a Surprise event was applied (FR-S-09: report the event and its outcome).
     * For event 2 it is called after the player chose the opponent piece. The board, the
     * pieces and whose turn it is already show the result of the event.
     *
     * @param game   the game that changed
     * @param result the event and what it did
     */
    default void surpriseEventApplied(Game game, SurpriseResult result) {
    }

    /**
     * Called once, when the ranking is complete and the game is over (FR-M-13).
     *
     * @param game the finished game
     */
    default void gameOver(Game game) {
    }
}
