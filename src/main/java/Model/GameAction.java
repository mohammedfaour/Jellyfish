package Model;

/**
 * One thing a player did in a game: rolled, moved a piece, answered a question, or chose
 * the opponent piece of Surprise event 2. Together with the seed of the game
 * ({@link GameStart}) the list of actions is enough to play the same game again, step by
 * step (bonus, Time Travel, FR-TT-01 proposed).
 * <p>
 * <b>Command pattern.</b> Each action is a small command object: {@link #applyTo(Game)}
 * performs it on a game. A piece is named by its colour and number, not by the
 * {@link Piece} object, so the action can be applied to a new copy of the game.
 *
 * @param kind   what the player did
 * @param color  the colour of the piece moved or chosen; {@code null} for a roll or an answer
 * @param number the number of the piece (0 to 3), or the option chosen (0 to 3) for an
 *               answer; 0 for a roll
 * @param level  the level of a question effect applied by hand; {@code null} otherwise
 * @param correct for {@link Kind#EFFECT} only: whether the answer was correct
 */
public record GameAction(Kind kind, PlayerColor color, int number, QuestionLevel level,
                         boolean correct) {

    /** The four kinds of input a game takes, plus a question effect applied by hand. */
    public enum Kind {
        /** {@link Game#roll()} */
        ROLL,
        /** {@link Game#move(Piece)} */
        MOVE,
        /** {@link Game#answerQuestion(int)} */
        ANSWER,
        /** {@link Game#chooseSurpriseTarget(Piece)} */
        TARGET,
        /** {@link Game#applyQuestionEffect(Piece, QuestionLevel, boolean)} */
        EFFECT
    }

    public GameAction {
        if (kind == null) {
            throw new IllegalArgumentException("kind must not be null");
        }
        boolean namesPiece = kind == Kind.MOVE || kind == Kind.TARGET || kind == Kind.EFFECT;
        if (namesPiece != (color != null)) {
            throw new IllegalArgumentException(kind + " must " + (namesPiece ? "" : "not ")
                    + "name a piece colour");
        }
        if ((kind == Kind.EFFECT) != (level != null)) {
            throw new IllegalArgumentException("only " + Kind.EFFECT + " has a question level");
        }
        if (kind == Kind.ROLL && number != 0) {
            throw new IllegalArgumentException("a roll has no number: " + number);
        }
        if (kind != Kind.ROLL && (number < 0 || number >= Player.PIECES_PER_PLAYER)) {
            throw new IllegalArgumentException("number must be 0 to "
                    + (Player.PIECES_PER_PLAYER - 1) + ": " + number);
        }
        if (kind != Kind.EFFECT && correct) {
            throw new IllegalArgumentException("only " + Kind.EFFECT + " is correct or wrong");
        }
    }

    /** @return the action "roll the dice" */
    public static GameAction roll() {
        return new GameAction(Kind.ROLL, null, 0, null, false);
    }

    /** @return the action "move this piece" */
    public static GameAction move(Piece piece) {
        return new GameAction(Kind.MOVE, colorOf(piece), piece.getNumber(), null, false);
    }

    /** @return the action "answer with this option" (0 to 3) */
    public static GameAction answer(int chosenIndex) {
        return new GameAction(Kind.ANSWER, null, chosenIndex, null, false);
    }

    /** @return the action "choose this opponent piece for Surprise event 2" */
    public static GameAction target(Piece piece) {
        return new GameAction(Kind.TARGET, colorOf(piece), piece.getNumber(), null, false);
    }

    /** @return the action "apply the effect of a question to this piece" */
    public static GameAction effect(Piece piece, QuestionLevel level, boolean correct) {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        return new GameAction(Kind.EFFECT, colorOf(piece), piece.getNumber(), level, correct);
    }

    private static PlayerColor colorOf(Piece piece) {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        return piece.getColor();
    }

    /**
     * Performs this action on a game, exactly as the player did it.
     *
     * @param game the game to act on; it must be in the phase this action needs
     * @throws IllegalStateException    if the game is not waiting for this kind of action
     * @throws IllegalArgumentException if the piece or option cannot be used now, or the
     *                                  colour does not play in this game
     */
    public void applyTo(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        switch (kind) {
            case ROLL -> game.roll();
            case MOVE -> game.move(pieceIn(game));
            case ANSWER -> game.answerQuestion(number);
            case TARGET -> game.chooseSurpriseTarget(pieceIn(game));
            case EFFECT -> game.applyQuestionEffect(pieceIn(game), level, correct);
            default -> throw new IllegalStateException("unknown action " + kind);
        }
    }

    /**
     * @param game a game
     * @return the piece this action names, in that game
     * @throws IllegalArgumentException if this action names no piece, or its colour does not
     *                                  play in the game
     */
    public Piece pieceIn(Game game) {
        if (color == null) {
            throw new IllegalArgumentException(kind + " names no piece");
        }
        for (Player player : game.getPlayers()) {
            if (player.getColor() == color) {
                return player.getPieces().get(number);
            }
        }
        throw new IllegalArgumentException(color.getDisplayName() + " does not play in this game");
    }

    @Override
    public String toString() {
        return switch (kind) {
            case ROLL -> "roll";
            case ANSWER -> "answer " + (char) ('A' + number);
            case EFFECT -> "effect " + level + (correct ? " correct" : " wrong") + " on "
                    + color.getDisplayName() + " " + (number + 1);
            default -> kind.name().toLowerCase() + " " + color.getDisplayName() + " " + (number + 1);
        };
    }
}
