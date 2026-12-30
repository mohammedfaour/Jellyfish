package View.board3d;

import Model.PieceCharacter;
import View.board3d.Figure.Box;
import View.board3d.Figure.Disc;
import View.board3d.Figure.Egg;
import View.board3d.Figure.Ring;
import View.board3d.Figure.Rod;

/**
 * The characters of the token shop as pieces of the 3D table (bonus, FR-T-03 proposed). Each
 * one is put together from simple solid shapes, like a wooden toy, on a round stand. The stand
 * and the clothes are in the player's colour, so the players still know their pieces (FR-UI-07).
 * <p>
 * A character that has finished gets a gold star on its head: the theme's hat, which a plain
 * piece gets, does not fit on ears and crowns.
 */
public final class CharacterScenes {

    private static final ToyPaint SKIN = new ToyPaint(0.80, 0.50, 0.33);
    private static final ToyPaint WHITE = new ToyPaint(0.82, 0.80, 0.75);
    private static final ToyPaint DARK = new ToyPaint(0.018, 0.018, 0.024);
    private static final ToyPaint BROWN = new ToyPaint(0.085, 0.045, 0.025);
    private static final ToyPaint STEEL = new ToyPaint(0.42, 0.46, 0.52).shiny(0.3, 0.2);
    private static final ToyPaint GOLD = new ToyPaint(0.95, 0.56, 0.07).shiny(0.2, 0.10);
    private static final ToyPaint PINK = new ToyPaint(0.80, 0.25, 0.30);
    private static final ToyPaint CYAN = new ToyPaint(0.12, 0.75, 0.95).shiny(0.1, 0.08);

    /** How far the star of a finished character reaches from its middle. */
    public static final double STAR_REACH = 0.024;

    private CharacterScenes() {
    }

    /**
     * @param character any character but the pawn, which is {@link PieceScenes.Piece}
     * @param colour    the player's colour (linear red, green, blue)
     * @param theta     the camera's angle in degrees, see {@link Camera3D}; the face turns there
     * @return the shape, around the middle of its base
     */
    public static Shader.Sdf of(PieceCharacter character, double[] colour, double theta) {
        ToyPaint own = new ToyPaint(colour[0], colour[1], colour[2]).shiny(0.2, 0.06);
        Figure f = new Figure(theta);
        f.add(new Disc(0, 0, 0.007, 0.054, 0.007, 0.003), own);
        switch (character) {
            case PAWN -> throw new IllegalArgumentException("the pawn is PieceScenes.Piece");
            case CAT -> cat(f, own);
            case NINJA -> ninja(f, own);
            case PIRATE -> pirate(f, own);
            case ROBOT -> robot(f, own);
            case KNIGHT -> knight(f, own);
            case WIZARD -> wizard(f, own);
            case KING -> king(f, own);
        }
        return f;
    }

    /** @return how high the middle of the star is, so that it stands on this character's head */
    public static double starHeight(PieceCharacter character) {
        return switch (character) {
            case PAWN -> throw new IllegalArgumentException("a pawn gets the theme's hat");
            case CAT, NINJA -> 0.170;
            case KNIGHT -> 0.174;
            case KING -> 0.188;
            case ROBOT -> 0.191;
            case PIRATE -> 0.195;
            case WIZARD -> 0.212;
        };
    }

    /** @return the gold star that stands on a character that has finished; the same for every colour */
    public static Shader.Sdf star(PieceCharacter character, double theta) {
        double middle = starHeight(character);
        Figure f = new Figure(theta);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5 + Math.PI / 2;
            f.add(new Rod(0, 0, middle, Math.cos(a) * 0.0225, 0, middle + Math.sin(a) * 0.0225, 0.0100, 0.0014), GOLD);
        }
        return f;
    }

    // ------------------------------------------------------------------ the characters
    // x is to the side, y towards the camera, z up; the numbers are in table units

    private static void robe(Figure f, ToyPaint paint) {
        f.add(new Rod(0, 0, 0.034, 0, 0, 0.082, 0.036, 0.021), paint);
    }

    private static void eyes(Figure f, double x, double y, double z, double r) {
        for (int side : new int[] {-1, 1}) {
            f.add(new Egg(side * x, y, z, r, r, r * 1.15), DARK);
        }
    }

    private static void cat(Figure f, ToyPaint own) {
        ToyPaint light = own.mixedWith(WHITE, 0.7);
        robe(f, own);
        f.add(new Egg(0, 0.020, 0.050, 0.019, 0.019, 0.024), light);
        f.add(new Egg(0, 0, 0.115, 0.037, 0.034, 0.033), own);
        f.add(new Egg(0, 0.024, 0.104, 0.017, 0.013, 0.010), light);
        f.add(new Egg(0, 0.0365, 0.1085, 0.0038, 0.003, 0.0028), PINK);
        for (int side : new int[] {-1, 1}) {
            f.add(new Rod(side * 0.021, 0, 0.138, side * 0.029, 0, 0.169, 0.0135, 0.002), own);
            f.add(new Rod(side * 0.0215, 0.007, 0.140, side * 0.0275, 0.004, 0.160, 0.0085, 0.001), PINK);
            f.add(new Egg(side * 0.0145, 0.0275, 0.121, 0.0085, 0.006, 0.0095), WHITE);
            f.add(new Egg(side * 0.0145, 0.0325, 0.121, 0.0036, 0.003, 0.0078), DARK);
            f.add(new Rod(side * 0.014, 0.034, 0.105, side * 0.044, 0.024, 0.110, 0.0011, 0.0009), DARK);
            f.add(new Rod(side * 0.014, 0.034, 0.102, side * 0.044, 0.024, 0.099, 0.0011, 0.0009), DARK);
        }
        f.add(new Rod(0.026, -0.010, 0.022, 0.050, -0.012, 0.032, 0.0065, 0.0065), own);
        f.add(new Rod(0.050, -0.012, 0.032, 0.053, -0.012, 0.058, 0.0065, 0.006), own);
        f.add(new Rod(0.053, -0.012, 0.058, 0.044, -0.012, 0.076, 0.006, 0.005), own);
    }

    private static void ninja(Figure f, ToyPaint own) {
        ToyPaint cloth = own.mixedWith(DARK, 0.78);
        robe(f, own);
        f.add(new Disc(0, 0, 0.054, 0.0335, 0.0042, 0.002), DARK);
        f.add(new Egg(0, 0, 0.116, 0.036, 0.035, 0.036), cloth);
        f.add(new Egg(0, 0.017, 0.115, 0.027, 0.0215, 0.0095), SKIN);
        for (int side : new int[] {-1, 1}) {
            f.add(new Egg(side * 0.0115, 0.0345, 0.116, 0.0062, 0.004, 0.0048), WHITE);
            f.add(new Egg(side * 0.0110, 0.0372, 0.116, 0.0030, 0.0025, 0.0038), DARK);
        }
        f.add(new Egg(0, 0, 0.1310, 0.0366, 0.0356, 0.0140), own);
        f.add(new Box(0, 0.0335, 0.1315, 0.0105, 0.0028, 0.0050, 0.0015), STEEL);
        f.add(new Rod(0.030, -0.012, 0.131, 0.056, -0.014, 0.143, 0.0055, 0.0032), own);
        f.add(new Rod(0.030, -0.012, 0.129, 0.055, -0.014, 0.120, 0.0055, 0.0032), own);
        f.add(new Rod(0.030, -0.030, 0.060, -0.032, -0.030, 0.140, 0.0045, 0.0045), DARK);
        f.add(new Rod(-0.032, -0.030, 0.140, -0.046, -0.030, 0.158, 0.0050, 0.0050), GOLD);
    }

    private static void pirate(Figure f, ToyPaint own) {
        robe(f, own.striped(WHITE, 0.0145));
        f.add(new Egg(0, 0, 0.113, 0.034, 0.033, 0.033), SKIN);
        f.add(new Egg(0, 0.006, 0.098, 0.0325, 0.031, 0.0195), BROWN);
        f.add(new Egg(0, 0.0355, 0.1015, 0.0075, 0.0025, 0.0020), WHITE);
        f.add(new Egg(-0.012, 0.0305, 0.120, 0.0040, 0.0035, 0.0048), DARK);
        f.add(new Egg(0.012, 0.0285, 0.120, 0.0088, 0.0058, 0.0080), DARK);
        f.add(new Rod(0.012, 0.0335, 0.120, -0.022, 0.0255, 0.130, 0.0013, 0.0013), DARK);
        f.add(new Egg(0, -0.002, 0.143, 0.056, 0.022, 0.020), DARK);
        f.add(new Egg(0, -0.002, 0.153, 0.030, 0.020, 0.024), DARK);
        for (int side : new int[] {-1, 1}) {
            f.add(new Rod(0, 0.0215, 0.137, side * 0.030, 0.0165, 0.136, 0.0034, 0.0034), own);
            f.add(new Rod(side * 0.030, 0.0165, 0.136, side * 0.056, 0, 0.143, 0.0034, 0.0030), own);
            f.add(new Egg(side * 0.0030, 0.0262, 0.1545, 0.0018, 0.0015, 0.0020), DARK);
        }
        f.add(new Egg(0, 0.0190, 0.1540, 0.0080, 0.0065, 0.0070), WHITE);
        f.add(new Box(0, 0.0200, 0.1470, 0.0042, 0.0045, 0.0030, 0.0012), WHITE);
    }

    private static void robot(Figure f, ToyPaint own) {
        f.add(new Box(0, 0, 0.049, 0.029, 0.022, 0.030, 0.008), own);
        f.add(new Box(0, 0.0210, 0.053, 0.0195, 0.0025, 0.0110, 0.002), DARK);
        f.add(new Egg(-0.0115, 0.0235, 0.053, 0.0042, 0.0025, 0.0042), new ToyPaint(0.90, 0.06, 0.04));
        f.add(new Egg(0, 0.0235, 0.053, 0.0042, 0.0025, 0.0042), new ToyPaint(0.95, 0.60, 0.05));
        f.add(new Egg(0.0115, 0.0235, 0.053, 0.0042, 0.0025, 0.0042), new ToyPaint(0.10, 0.75, 0.15));
        f.add(new Disc(0, 0, 0.082, 0.012, 0.006, 0.002), DARK);
        f.add(new Box(0, 0, 0.114, 0.035, 0.027, 0.028, 0.009), STEEL);
        f.add(new Box(0, 0.0260, 0.120, 0.0265, 0.0025, 0.0110, 0.002), DARK);
        f.add(new Box(0, 0.0265, 0.0995, 0.0120, 0.0015, 0.0018, 0.001), DARK);
        for (int side : new int[] {-1, 1}) {
            f.add(new Egg(side * 0.0125, 0.0270, 0.120, 0.0066, 0.0040, 0.0066), CYAN);
            f.add(new Egg(side * 0.0110, 0.0308, 0.1225, 0.0018, 0.0012, 0.0018), WHITE);
            f.add(new Rod(side * 0.036, 0, 0.064, side * 0.041, 0.004, 0.036, 0.0072, 0.0072), STEEL);
            f.add(new Egg(side * 0.0360, 0, 0.114, 0.0062, 0.0110, 0.0110), own);
        }
        f.add(new Rod(0, 0, 0.140, 0, 0, 0.160, 0.0022, 0.0022), DARK);
        f.add(new Egg(0, 0, 0.165, 0.0085, 0.0085, 0.0085), own);
    }

    private static void knight(Figure f, ToyPaint own) {
        robe(f, own);
        f.add(new Egg(0, 0.027, 0.056, 0.0205, 0.0090, 0.0250), WHITE.crossed(own, 0.060));
        f.add(new Egg(0, 0, 0.120, 0.0355, 0.0350, 0.0340), STEEL);
        f.add(new Disc(0, 0, 0.102, 0.0345, 0.0130, 0.004), STEEL);
        f.add(new Box(0, 0.0230, 0.1205, 0.0270, 0.0135, 0.0060, 0.002), DARK);
        for (int side : new int[] {-1, 1}) {
            f.add(new Egg(side * 0.0105, 0.0362, 0.1205, 0.0036, 0.0018, 0.0036), WHITE);
        }
        for (int i = -2; i <= 2; i++) {
            f.add(new Box(i * 0.0075, 0.0340 - Math.abs(i) * 0.0014, 0.1010, 0.0014, 0.0016, 0.0060, 0.0007), DARK);
        }
        f.add(new Rod(0, 0.0300, 0.1350, 0, 0.0050, 0.1545, 0.0028, 0.0032), STEEL);
        f.add(new Rod(0, -0.004, 0.152, 0.012, -0.006, 0.176, 0.0070, 0.0110), own);
        f.add(new Rod(0.012, -0.006, 0.176, 0.038, -0.010, 0.166, 0.0110, 0.0040), own);
    }

    private static void wizard(Figure f, ToyPaint own) {
        robe(f, own);
        f.add(new Egg(0, 0, 0.111, 0.032, 0.031, 0.031), SKIN);
        f.add(new Rod(0, 0.0160, 0.0980, 0, 0.0300, 0.0520, 0.0235, 0.0040), WHITE);
        for (int side : new int[] {-1, 1}) {
            f.add(new Rod(side * 0.003, 0.0360, 0.1060, side * 0.018, 0.0290, 0.1000, 0.0050, 0.0025), WHITE);
        }
        eyes(f, 0.0115, 0.0290, 0.1155, 0.0042);
        f.add(new Egg(0, 0.0340, 0.1115, 0.0050, 0.0050, 0.0045), new ToyPaint(0.80, 0.36, 0.24));
        f.add(new Disc(0, 0, 0.1350, 0.0425, 0.0030, 0.002), own);
        f.add(new Rod(0, 0, 0.1370, 0.003, -0.002, 0.1670, 0.0280, 0.0130), own);
        f.add(new Rod(0.003, -0.002, 0.1670, 0.015, -0.004, 0.1930, 0.0130, 0.0025), own);
        f.add(new Egg(-0.0090, 0.0225, 0.1500, 0.0048, 0.0028, 0.0048), GOLD);
        f.add(new Egg(0.0095, 0.0172, 0.1610, 0.0034, 0.0024, 0.0034), GOLD);
        f.add(new Rod(0.0480, 0.0060, 0.0120, 0.0480, 0.0060, 0.1050, 0.0032, 0.0032), BROWN);
        f.add(new Egg(0.0480, 0.0060, 0.1130, 0.0095, 0.0095, 0.0095), CYAN);
    }

    private static void king(Figure f, ToyPaint own) {
        robe(f, own);
        f.add(new Rod(0, 0.0325, 0.040, 0, 0.0245, 0.072, 0.0034, 0.0034), WHITE);
        f.add(new Ring(0, 0, 0.0820, 0.0230, 0.0095), WHITE);
        f.add(new Egg(0, 0, 0.115, 0.033, 0.032, 0.031), SKIN);
        f.add(new Egg(0, 0.0060, 0.1000, 0.0315, 0.0300, 0.0180), BROWN);
        f.add(new Egg(0, 0.0345, 0.1030, 0.0070, 0.0025, 0.0020), WHITE);
        eyes(f, 0.0115, 0.0300, 0.1200, 0.0040);
        f.add(new Egg(0, 0, 0.1500, 0.0265, 0.0265, 0.0200), own);
        f.add(new Ring(0, 0, 0.1385, 0.0300, 0.0045), GOLD);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + Math.PI / 2;
            double x = Math.cos(a), y = Math.sin(a);
            f.add(new Rod(x * 0.0300, y * 0.0300, 0.1400, x * 0.0345, y * 0.0345, 0.1610, 0.0062, 0.0022), GOLD);
        }
    }
}
