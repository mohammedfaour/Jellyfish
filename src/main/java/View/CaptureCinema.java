package View;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Shows the film of a capture over the whole Time Travel screen (bonus, FR-TT-04 proposed):
 * the screen goes dark, the clip plays, and then the glass flies home on the real board. A
 * click or any key skips it.
 * <p>
 * The time comes from a clock, not from counting pictures, so the film keeps its speed on a
 * slow computer: it then only shows fewer pictures. During the flight the screen below is a
 * still picture, taken once, because drawing the whole board again for every picture is slow.
 */
final class CaptureCinema extends JComponent {

    private static final long serialVersionUID = 1L;
    /** How long the screen takes to go dark, in seconds. */
    static final double DARKEN = 0.30;
    /** How long the last picture of the clip takes to fade away over the board. */
    static final double FADE = 0.40;
    private static final int TICK_MS = 15;
    private static final String HINT = "Click or press a key to skip";

    private final transient LongSupplier clock;
    private final Timer timer = new Timer(TICK_MS, e -> tick());
    private transient CaptureClip clip;
    private transient GlassFlight flight;
    private transient Runnable atClip = () -> { };
    private transient Consumer<Boolean> done = skipped -> { };
    /** What had the keyboard before the film; it gets it back. */
    private transient Component focusBefore;
    /** The screen below without the captured piece, while the glass flies over it. */
    private transient BufferedImage still;
    private boolean takingStill;
    private int shownPicture;
    private long start;
    private double seconds;
    private boolean playing;
    private boolean clipStarted;

    CaptureCinema() {
        this(System::nanoTime);
    }

    /** @param clock gives the time in nanoseconds (tests use their own) */
    CaptureCinema(LongSupplier clock) {
        this.clock = clock;
        setVisible(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {       // also keeps clicks away from the buttons below
            @Override
            public void mousePressed(MouseEvent e) {
                stop();
            }
        });
        setFocusTraversalKeysEnabled(false);        // Tab skips the film too
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                e.consume();
                if (seconds > DARKEN) {             // not the key that started it, still held down
                    stop();
                }
            }
        });
    }

    /**
     * Plays the film.
     *
     * @param clip   the clip, or null to show only the flight on the board
     * @param flight the glass that flies home
     * @param atClip called when the clip begins (the sound starts there); not called without a clip
     * @param done   called once at the end, with true if the film was skipped
     */
    void play(CaptureClip clip, GlassFlight flight, Runnable atClip, Consumer<Boolean> done) {
        stop();
        this.clip = clip;
        this.flight = flight;
        this.atClip = atClip;
        this.done = done;
        start = clock.getAsLong();
        seconds = 0;
        clipStarted = false;
        shownPicture = -1;
        playing = true;
        setVisible(true);
        if (clip == null) {
            takeStill();
        }
        focusBefore = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        requestFocusInWindow();
        timer.start();
        repaint();
    }

    /** @return true while the film is shown */
    boolean isPlaying() {
        return playing;
    }

    /** Skips the rest of the film, if it is shown. */
    void stop() {
        end(true);
    }

    private void end(boolean skipped) {
        if (!playing) {
            return;
        }
        playing = false;
        timer.stop();
        if (focusBefore != null) {
            focusBefore.requestFocusInWindow();
            focusBefore = null;
        }
        setVisible(false);
        clip = null;
        flight = null;
        still = null;
        done.accept(skipped);
    }

    /** One tick of the clock: shows the next picture, or ends the film. */
    void tick() {
        if (!playing) {
            return;
        }
        seconds = (clock.getAsLong() - start) / 1e9;
        if (seconds >= length()) {
            end(false);
            return;
        }
        if (clip != null && !clipStarted && seconds >= DARKEN) {
            clipStarted = true;
            atClip.run();
            takeStill();
        }
        if (clip != null && seconds >= DARKEN && seconds < flightStart()) {
            int picture = (int) ((seconds - DARKEN) * CaptureClip.FPS);
            if (picture == shownPicture) {
                return;                             // the clip has no new picture yet
            }
            shownPicture = picture;
        }
        repaint();
    }

    /** Takes the still picture, as sharp as the screen (Windows may enlarge everything). */
    private void takeStill() {
        if (getParent() == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        GraphicsConfiguration screen = getGraphicsConfiguration();
        double scale = screen == null ? 1 : screen.getDefaultTransform().getScaleX();
        int width = (int) Math.ceil(getWidth() * scale);
        int height = (int) Math.ceil(getHeight() * scale);
        BufferedImage picture = screen == null
                ? new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
                : screen.createCompatibleImage(width, height);
        Graphics2D g = picture.createGraphics();
        g.scale(scale, scale);
        takingStill = true;
        try {
            getParent().print(g);                   // print: without Swing's own picture buffer
        } finally {
            takingStill = false;
            g.dispose();
        }
        still = picture;
    }

    /** A film cannot go on when its screen is closed. */
    @Override
    public void removeNotify() {
        stop();
        super.removeNotify();
    }

    /** @return when the flight on the board begins, in seconds */
    double flightStart() {
        return clip == null ? 0 : DARKEN + clip.seconds();
    }

    /** @return the length of the whole film, in seconds */
    double length() {
        return flightStart() + GlassFlight.SECONDS;
    }

    /** While the clip or the still picture covers all, the board below is not drawn. */
    @Override
    public boolean isOpaque() {
        return playing && !takingStill && (clip == null || seconds >= DARKEN)
                && (seconds < flightStart() || still != null);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!playing || takingStill) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double flying = seconds - flightStart();
        if (clip != null && seconds < DARKEN) {
            g.setColor(new Color(0, 0, 0, (int) (255 * GlassFlight.smooth(seconds / DARKEN))));
            g.fillRect(0, 0, getWidth(), getHeight());
        } else if (flying < 0) {
            paintClip(g, seconds - DARKEN);
        } else {
            if (still != null) {
                g.drawImage(still, 0, 0, getWidth(), getHeight(), null);
            }
            g.setColor(new Color(0, 0, 0, (int) (255 * GlassFlight.dimmed(flying))));
            g.fillRect(0, 0, getWidth(), getHeight());
            flight.paint(g, flying);
            if (clip != null && flying < FADE) {
                Composite full = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        (float) (1 - GlassFlight.smooth(flying / FADE))));
                paintClip(g, clip.seconds());
                g.setComposite(full);
            }
        }
        g.dispose();
    }

    /** The picture as large as it fits, with black around it like in the cinema. */
    private void paintClip(Graphics2D g, double at) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        BufferedImage picture = clip.pictureAt(at);
        if (picture == null) {
            return;
        }
        double scale = Math.min(getWidth() / (double) picture.getWidth(), getHeight() / (double) picture.getHeight());
        int width = (int) Math.round(picture.getWidth() * scale);
        int height = (int) Math.round(picture.getHeight() * scale);
        int top = (getHeight() - height) / 2;
        g.drawImage(picture, (getWidth() - width) / 2, top, width, height, null);
        g.setFont(ThemeManager.get().current().bodyFont(java.awt.Font.PLAIN, 14));
        FontMetrics metrics = g.getFontMetrics();
        if (getHeight() - top - height > metrics.getHeight() + 12) {
            g.setColor(new Color(150, 150, 150));
            g.drawString(HINT, (getWidth() - metrics.stringWidth(HINT)) / 2, getHeight() - 14);
        }
    }
}
