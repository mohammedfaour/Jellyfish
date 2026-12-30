package View.board3d;

import java.awt.Color;

/**
 * What a die on the 3D table is made of (bonus, FR-UI-12 proposed): the paint of its body and of
 * its pips, and the two plain colours it has while it still rolls and is drawn the fast way.
 */
public final class DieLook {

    /** The cream die that the table always had. */
    public static final DieLook CLASSIC = new DieLook(new ToyPaint(0.86, 0.82, 0.74).shiny(0.22, 0.05),
            new ToyPaint(0.015, 0.012, 0.01).shiny(0.5, 0.03), new Color(238, 232, 218), new Color(25, 20, 18));
    /** The Boost and UltraBoost die: gold metal in every design, so the two dice are never mixed up. */
    public static final DieLook GOLD = new DieLook(new ToyPaint(0.95, 0.66, 0.22).shiny(0.28, 0.04),
            new ToyPaint(0.12, 0.03, 0.02).shiny(0.5, 0.03), new Color(245, 185, 80), new Color(70, 25, 10)).metal();
    public static final DieLook NIGHT = new DieLook(new ToyPaint(0.016, 0.017, 0.026).shiny(0.2, 0.05),
            new ToyPaint(0.9, 0.9, 0.88).shiny(0.5, 0.03), new Color(34, 34, 40), new Color(240, 240, 236));
    public static final DieLook RUBY = new DieLook(new ToyPaint(0.55, 0.012, 0.035).shiny(0.14, 0.06),
            new ToyPaint(0.9, 0.88, 0.85).shiny(0.5, 0.03), new Color(218, 32, 48), new Color(250, 244, 240));
    public static final DieLook EMERALD = new DieLook(new ToyPaint(0.006, 0.15, 0.066).shiny(0.14, 0.06),
            new ToyPaint(0.88, 0.9, 0.86).shiny(0.5, 0.03), new Color(20, 124, 72), new Color(242, 250, 244));
    public static final DieLook MARBLE = new DieLook(new ToyPaint(0.84, 0.85, 0.87).shiny(0.16, 0.05),
            new ToyPaint(0.02, 0.022, 0.03).shiny(0.5, 0.03), new Color(230, 227, 222), new Color(32, 34, 42))
            .veined(new ToyPaint(0.31, 0.33, 0.38));

    private final ToyPaint body;
    private final ToyPaint pips;
    private final Color rolling;
    private final Color rollingPips;
    private ToyPaint veins;
    private boolean metal;

    private DieLook(ToyPaint body, ToyPaint pips, Color rolling, Color rollingPips) {
        this.body = body;
        this.pips = pips;
        this.rolling = rolling;
        this.rollingPips = rollingPips;
    }

    private DieLook metal() {
        metal = true;
        return this;
    }

    private DieLook veined(ToyPaint colour) {
        veins = colour;
        return this;
    }

    /** @return the colour of the body while the die rolls, in full light */
    public Color rolling() {
        return rolling;
    }

    /** @return the colour of the pips while the die rolls */
    public Color rollingPips() {
        return rollingPips;
    }

    /**
     * How strong a marble vein is at a place in the stone: 0 beside it, 1 in its middle.
     * One die is 2 wide in every direction.
     */
    public static double vein(double x, double y, double z) {
        double bend = 2.6 * Shader.fbm(1.3 * x + 7, 1.3 * y + 3, 1.3 * z + 5);
        double thick = 1 - Math.abs(Math.sin(1.1 * x + 1.7 * y + 0.9 * z + 2 * bend));
        double thin = 1 - Math.abs(Math.sin(2.3 * x - 1.9 * y + 2.1 * z + 3 * bend + 1));
        return Math.max(Shader.smooth(0.72, 1, thick), 0.6 * Shader.smooth(0.8, 1, thin));
    }

    /** Gives the body this look. The place is in the die's own axes, so the veins turn with it. */
    void coatBody(Shader.Surface s, double x, double y, double z) {
        ToyPaint paint = veins == null ? body : body.mixedWith(veins, vein(x, y, z));
        paint.coat(s);
        s.metal = metal;
    }

    void coatPip(Shader.Surface s) {
        pips.coat(s);
    }
}
