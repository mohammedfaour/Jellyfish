package Model;

/**
 * Fixed square numbers of the Medium and Hard rings (SRS FR-B-02, FR-B-03, FR-B-05), agreed
 * with the screen layout files {@code /boards/medium.txt} and {@code hard.txt}.
 * <ul>
 *   <li>Easy ring: indexes 0-51 ({@link EasyBoardBuilder}).</li>
 *   <li>Medium ring: 64 squares, indexes 52-115. 52 is the bottom-left corner (Red's corner)
 *       and the ring goes clockwise.</li>
 *   <li>Hard ring: 72 squares, indexes 116-187. 116 is its bottom-left corner, also
 *       clockwise.</li>
 * </ul>
 * Colours are numbered in {@link PlayerColor} order (Red 0, Green 1, Yellow 2, Blue 3),
 * which is the clockwise order of the castles, so each colour's squares are Red's squares
 * turned by a quarter of the ring.
 * <p>
 * A piece goes almost a full lap on each ring and then steps one ring inwards, onto the
 * square just before its own corner (or, on the Easy ring, just before its Easy Start
 * square). Each Arrow square is the outer neighbour of the square it leads to, so on the
 * screen the piece moves straight inwards.
 */
final class RingLayout {

    static final int EASY_RING = EasyBoardBuilder.ROUTE_LENGTH;   // 52
    static final int MEDIUM_RING = 64;
    static final int HARD_RING = 72;

    static final int MEDIUM_RING_FIRST = EASY_RING;                // 52
    static final int HARD_RING_FIRST = EASY_RING + MEDIUM_RING;    // 116

    /** Red's inward Arrow square on the Medium ring, counted from the ring's first square. */
    private static final int RED_MEDIUM_ARROW_OFFSET = 57;         // index 109
    /** Red's inward Arrow square on the Hard ring, counted from the ring's first square. */
    private static final int RED_HARD_ARROW_OFFSET = 70;           // index 186

    private RingLayout() {
    }

    /** @return the colour's number, 0-3, in clockwise order */
    static int quarter(PlayerColor color) {
        return color.ordinal();
    }

    // ---- Easy ring ---------------------------------------------------------------------

    /** @return the colour's Arrow square into its home path: Red 50, Green 11, Yellow 24, Blue 37 */
    static int homeArrow(PlayerColor color) {
        return Math.floorMod(quarter(color) * (EASY_RING / 4) - 2, EASY_RING);
    }

    /** @return where the colour enters the Easy ring: Red 51, Green 12, Yellow 25, Blue 38 */
    static int easyRingEntry(PlayerColor color) {
        return Math.floorMod(quarter(color) * (EASY_RING / 4) - 1, EASY_RING);
    }

    // ---- Medium ring (52-115) ----------------------------------------------------------

    /** @return the colour's corner of the Medium ring: Red 52, Green 68, Yellow 84, Blue 100 */
    static int mediumRingCorner(PlayerColor color) {
        return MEDIUM_RING_FIRST + quarter(color) * (MEDIUM_RING / 4);
    }

    /** @return the colour's Arrow square from the Medium ring inwards: Red 109, Green 61, Yellow 77, Blue 93 */
    static int mediumRingArrow(PlayerColor color) {
        return MEDIUM_RING_FIRST
                + (RED_MEDIUM_ARROW_OFFSET + quarter(color) * (MEDIUM_RING / 4)) % MEDIUM_RING;
    }

    /** @return where the colour enters the Medium ring: Red 115, Green 67, Yellow 83, Blue 99 */
    static int mediumRingEntry(PlayerColor color) {
        return MEDIUM_RING_FIRST
                + Math.floorMod(quarter(color) * (MEDIUM_RING / 4) - 1, MEDIUM_RING);
    }

    // ---- Hard ring (116-187) -----------------------------------------------------------

    /** @return the colour's corner of the Hard ring: Red 116, Green 134, Yellow 152, Blue 170 */
    static int hardRingCorner(PlayerColor color) {
        return HARD_RING_FIRST + quarter(color) * (HARD_RING / 4);
    }

    /** @return the colour's Arrow square from the Hard ring inwards: Red 186, Green 132, Yellow 150, Blue 168 */
    static int hardRingArrow(PlayerColor color) {
        return HARD_RING_FIRST
                + (RED_HARD_ARROW_OFFSET + quarter(color) * (HARD_RING / 4)) % HARD_RING;
    }
}
