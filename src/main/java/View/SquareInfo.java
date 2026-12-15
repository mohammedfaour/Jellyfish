package View;

import Model.PlayerColor;
import Model.QuestionLevel;

/**
 * Everything a theme needs to draw one square (FR-UI-09).
 *
 * @param kind   what kind of square it is
 * @param owner  the colour the square belongs to (Start, Arrow, Home), otherwise null
 * @param level  the level of a Question square, otherwise null
 * @param symbol the symbol to draw on the square, or an empty string for none
 */
public record SquareInfo(SquareKind kind, PlayerColor owner, QuestionLevel level, String symbol) {

    public SquareInfo {
        if (kind == null) {
            throw new IllegalArgumentException("a square needs a kind");
        }
        symbol = symbol == null ? "" : symbol;
    }
}
