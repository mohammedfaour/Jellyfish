package View;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.function.Supplier;

/** One die on the game screen, drawn by the theme in use (FR-UI-09). */
public class DieView extends JComponent {

    private static final long serialVersionUID = 1L;

    private final boolean multiplier;
    /** The design of the regular die (bonus, FR-UI-12 proposed). */
    private transient Supplier<DiceDesign> dice = () -> DiceChoice.get().current();
    private int value;
    /** The face drawn now: the value, or a random face while the die rolls (bonus). */
    private int shownFace;
    private int framesLeft;
    private int maxFace = 6;
    private final java.util.Random faces = new java.util.Random();
    private final javax.swing.Timer rollTimer = new javax.swing.Timer(50, e -> nextFace());

    /** @param multiplier true for the Boost or UltraBoost die (shows a number, not dots) */
    public DieView(boolean multiplier) {
        this.multiplier = multiplier;
        Dimension size = new Dimension(70, 74);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    /** @param dice gives the design to draw the regular die in; else it is the chosen one (tests) */
    void setDice(Supplier<DiceDesign> dice) {
        this.dice = dice;
    }

    /** @param value the value to show, or 0 to show that nothing was rolled yet */
    public void setValue(int value) {
        rollTimer.stop();
        this.value = value;
        this.shownFace = value;
        setToolTipText(value <= 0 ? "Not rolled yet" : "The die shows " + value);
        repaint();
    }

    /**
     * Shows the die rolling for a moment (random faces) and then stopping on the value
     * (bonus). {@link #getValue()} gives the value at once.
     *
     * @param value   the rolled value
     * @param maxFace the highest face of this die (3 for the Boost die, otherwise 6)
     */
    public void roll(int value, int maxFace) {
        setValue(value);
        this.maxFace = Math.max(1, maxFace);
        framesLeft = 7;
        shownFace = 1 + faces.nextInt(this.maxFace);
        rollTimer.start();
    }

    private void nextFace() {
        if (--framesLeft <= 0) {
            rollTimer.stop();
            shownFace = value;
        } else {
            shownFace = 1 + faces.nextInt(maxFace);
        }
        repaint();
    }

    /** @return true while the die is still rolling (for tests) */
    boolean isRolling() {
        return rollTimer.isRunning();
    }

    /** @return the value shown, or 0 before the first roll */
    public int getValue() {
        return value;
    }

    /** Tooltips in the theme's colours and font (FR-UI-10, proposed). */
    @Override
    public javax.swing.JToolTip createToolTip() {
        return ThemedToolTips.create(this);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Theme theme = ThemeManager.get().current();
        Rectangle place = new Rectangle(0, 0, getWidth(), getHeight());
        if (multiplier) {
            theme.paintDie(g, place, shownFace, true);
        } else {
            dice.get().paint(g, place, shownFace, theme);
        }
        g.dispose();
    }
}
