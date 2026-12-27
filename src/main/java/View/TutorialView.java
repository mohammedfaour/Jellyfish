package View;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * "How to play" (bonus): a few pictures of the game, each with a short explanation. It is
 * shown the first time the game is opened and from the main menu at any time. Back and Next
 * move between the pictures; Skip, or Next on the last picture, closes it.
 * <p>
 * The view only shows the pictures and reports the buttons; the controller decides what
 * happens when the tutorial is closed and remembers that it was seen.
 */
public class TutorialView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /**
     * One picture of the tutorial.
     *
     * @param title the heading
     * @param text  the explanation
     * @param image the picture, a file in {@code /images/tutorial/}
     */
    public record Slide(String title, String text, String image) {
    }

    /** The pictures of the tutorial, in order. */
    public static final List<Slide> SLIDES = List.of(
            new Slide("Welcome to Jellyfish Ludo",
                    "2 to 4 players race their four pieces around the board and into the centre. "
                    + "The first player who brings all four pieces home wins - and on the way you "
                    + "answer questions about Software Engineering.",
                    "1-goal.jpg"),
            new Slide("Roll the dice",
                    "When it is your turn, click Roll Dice. You need a 6 to bring a piece out of "
                    + "your castle onto your Start square (#). After a 6 you roll again, but three "
                    + "6s in a row lose the turn.",
                    "2-roll.jpg"),
            new Slide("Move a piece",
                    "The pieces that may move get a gold ring: click one to move it. Pieces move "
                    + "around the board, then turn at your arrow into your own coloured home path. "
                    + "To finish, the roll must bring the piece exactly to the centre.",
                    "3-move.jpg"),
            new Slide("Capture and stay safe",
                    "Land on a lone opponent piece to send it back to its castle. Start squares (#), "
                    + "Protection squares (with a star) and Surprise squares are safe. Two of your pieces on "
                    + "one square make a Double Block that opponents cannot pass.",
                    "4-safe.jpg"),
            new Slide("Question squares",
                    "On Medium and Hard, a piece that lands on a ? square asks you a question. A right "
                    + "answer moves it forward 1, 2 or 3 steps (easy, medium, hard), a wrong answer "
                    + "moves it back. After you answer, read why the correct answer is right.",
                    "5-question.jpg"),
            new Slide("Surprises and bigger boards",
                    "A ! square starts one of six surprise events, good or bad. Medium adds the Boost "
                    + "die and Hard the UltraBoost die: a piece then moves the regular die times "
                    + "(the other die minus 1) steps.",
                    "6-dice.jpg"),
            new Slide("Make it yours",
                    "Choose a theme for every game, play against the computer (easy or smart), and "
                    + "rest the mouse on anything on the board to see what it does. You can open "
                    + "How to Play again from the main menu at any time.",
                    "7-yours.jpg"));

    private final JLabel stepLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 14, true,
            SwingConstants.LEFT);
    private final JLabel titleLabel = new ThemedLabel(" ", ThemedLabel.Role.TITLE, 28, true,
            SwingConstants.LEFT);
    private final JLabel pictureLabel = new JLabel("", SwingConstants.CENTER);
    private final JTextArea textArea = new JTextArea(4, 44);
    private final JButton skipButton = new ThemedButton("Skip", false, 16);
    private final JButton backButton = new ThemedButton("Back", false, 16);
    private final JButton nextButton = new ThemedButton("Next", true, 16);
    private int index;
    private final List<ActionListener> finishListeners = new java.util.ArrayList<>();

    public TutorialView() {
        super(new GridBagLayout(), Kind.SCREEN); // keeps the card centred in the window

        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 14), Kind.CARD);
        card.setBorder(BorderFactory.createEmptyBorder(22, 30, 26, 30));

        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setOpaque(false);
        header.add(stepLabel, BorderLayout.NORTH);
        header.add(titleLabel, BorderLayout.CENTER);

        pictureLabel.setPreferredSize(new Dimension(640, 370));

        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setEditable(false);
        textArea.setFocusable(false);
        textArea.setOpaque(false);

        JPanel middle = new JPanel(new BorderLayout(0, 12));
        middle.setOpaque(false);
        middle.add(pictureLabel, BorderLayout.CENTER);
        middle.add(textArea, BorderLayout.SOUTH);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(skipButton);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        right.add(backButton);
        right.add(nextButton);
        for (JButton button : new JButton[] {skipButton, backButton, nextButton}) {
            button.setPreferredSize(new Dimension(150, 48));
        }
        buttons.add(left, BorderLayout.WEST);
        buttons.add(right, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);
        card.add(middle, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        add(card);

        backButton.addActionListener(e -> showSlide(index - 1));
        nextButton.addActionListener(e -> {
            if (isLastSlide()) {
                for (ActionListener listener : List.copyOf(finishListeners)) {
                    listener.actionPerformed(e);
                }
            } else {
                showSlide(index + 1);
            }
        });
        ThemeManager.get().addListener(theme -> showSlide(index)); // fonts and colours of the theme
        showSlide(0);
    }

    /**
     * Shows one picture with its explanation.
     *
     * @param newIndex 0 to {@code SLIDES.size() - 1}; other values are kept inside that range
     */
    public void showSlide(int newIndex) {
        index = Math.max(0, Math.min(SLIDES.size() - 1, newIndex));
        Slide slide = SLIDES.get(index);
        stepLabel.setText("How to play  -  " + (index + 1) + " of " + SLIDES.size());
        titleLabel.setText(slide.title());
        textArea.setText(slide.text());
        Theme theme = ThemeManager.get().current();
        textArea.setFont(theme.bodyFont(Font.PLAIN, 17));
        textArea.setForeground(theme.panelText());
        BufferedImage picture = ThemeImages.get("tutorial/" + slide.image()).orElse(null);
        pictureLabel.setIcon(picture == null ? null : new ImageIcon(picture));
        pictureLabel.setText(picture == null ? slide.title() : "");
        backButton.setEnabled(index > 0);
        nextButton.setText(isLastSlide() ? "Let's play!" : "Next");
        revalidate();
        repaint();
    }

    /** @return the number of the picture shown (0 is the first) */
    public int getSlideIndex() {
        return index;
    }

    /** @return true if the last picture is shown */
    public boolean isLastSlide() {
        return index == SLIDES.size() - 1;
    }

    /** @return the text of the Next button: "Next", or "Let's play!" on the last picture */
    public String getNextText() {
        return nextButton.getText();
    }

    /** @return true if Back can be pressed (not on the first picture) */
    public boolean isBackEnabled() {
        return backButton.isEnabled();
    }

    /** Presses Next, as the player would (for tests and the keyboard). */
    public void pressNext() {
        nextButton.doClick();
    }

    /** Presses Skip, as the player would. */
    public void pressSkip() {
        skipButton.doClick();
    }

    /** @param listener called when Skip is pressed */
    public void addSkipListener(ActionListener listener) {
        skipButton.addActionListener(listener);
    }

    /** @param listener called when Next is pressed on the last picture ("Let's play!") */
    public void addFinishListener(ActionListener listener) {
        finishListeners.add(listener);
    }
}
