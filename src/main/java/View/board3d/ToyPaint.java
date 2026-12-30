package View.board3d;

/**
 * What a part of a {@link Figure} is painted with (bonus, FR-T-03 proposed): a colour (linear red,
 * green, blue), how shiny it is, and sometimes stripes or a cross in a second colour. A paint never
 * changes; each method gives a new one.
 */
final class ToyPaint {

    /** Half as wide as the arms of a cross. */
    private static final double CROSS = 0.0042;

    final double r, g, b;
    private double rough = 0.45;
    private double spec = 0.04;
    /** The colour of stripes across, or of a cross, on this one; or null. */
    private ToyPaint second;
    private double stripe;
    private double crossAt;

    ToyPaint(double r, double g, double b) {
        this.r = r;
        this.g = g;
        this.b = b;
    }

    private ToyPaint copy() {
        ToyPaint p = new ToyPaint(r, g, b);
        p.rough = rough;
        p.spec = spec;
        return p;
    }

    /**
     * @param rough 0 = a mirror, 1 = cloth
     * @param spec  how strong the reflections are
     */
    ToyPaint shiny(double rough, double spec) {
        ToyPaint p = copy();
        p.rough = rough;
        p.spec = spec;
        return p;
    }

    /** @param t how much of the other colour, 0 to 1 */
    ToyPaint mixedWith(ToyPaint o, double t) {
        ToyPaint p = new ToyPaint(Shader.lerp(r, o.r, t), Shader.lerp(g, o.g, t), Shader.lerp(b, o.b, t));
        p.rough = rough;
        p.spec = spec;
        return p;
    }

    /** @param height how high one stripe is */
    ToyPaint striped(ToyPaint o, double height) {
        ToyPaint p = copy();
        p.second = o;
        p.stripe = height;
        return p;
    }

    /** @param z how high the middle of the cross is */
    ToyPaint crossed(ToyPaint o, double z) {
        ToyPaint p = copy();
        p.second = o;
        p.crossAt = z;
        return p;
    }

    /** @return the paint at this place: this one, or the second one inside a stripe or the cross */
    ToyPaint at(double x, double z) {
        if (second == null) {
            return this;
        }
        boolean other = stripe > 0 ? Math.floorMod((int) Math.floor(z / stripe), 2) == 1
                : Math.abs(x) < CROSS || Math.abs(z - crossAt) < CROSS;
        return other ? second : this;
    }

    /** Gives a surface this colour and finish. */
    void coat(Shader.Surface s) {
        s.r = r;
        s.g = g;
        s.b = b;
        s.rough = rough;
        s.spec = spec;
        s.metal = false;
    }
}
