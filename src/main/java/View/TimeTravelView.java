package View;

import Model.Game;
import Model.Piece;
import Model.PieceCharacter;
import Model.PlayerColor;
import Model.Timeline;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The Time Travel screen (bonus, FR-TT-02 and FR-TT-03 proposed): the board of a finished
 * game at any step, what happened in that step, and a bar with the key moments of the whole
 * game. Where a person had a choice, the screen offers "What if?": click another piece, or
 * answer or choose again, and the game goes on from there.
 * <p>
 * The view only shows what the controller gives it; which steps are key moments and where a
 * choice was made are decided in the Model ({@link Timeline}).
 * <p>
 * Keys: Left and Right go one step, Page Up and Page Down jump to the previous and next key
 * moment, Home and End go to the start and the end, Space plays and pauses, C goes to the
 * next choice and Escape goes back to the results.
 */
public class TimeTravelView extends ThemedPanel {

    private static final long serialVersionUID = 1L;
    private static final int SIDE_WIDTH = 330;
    /** The width of the wrapped texts on the side card, inside its frame. */
    private static final int TEXT_WIDTH = 205;

    private final BoardView board = new BoardView();
    private final TimelineBar bar = new TimelineBar();
    private final JLabel stepLabel = new ThemedLabel(" ", ThemedLabel.Role.STRONG, 16, false,
            SwingConstants.RIGHT);
    private final JLabel subtitleLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, false,
            SwingConstants.LEFT);
    private final JLabel playerLabel = new JLabel(" ");
    private final JLabel storyLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 16, true,
            SwingConstants.LEFT);
    private final JLabel momentLabel = new ThemedLabel(" ", ThemedLabel.Role.STATUS, 15, true,
            SwingConstants.LEFT);
    private final JLabel decisionLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, true,
            SwingConstants.LEFT);
    private final JButton whatIfButton = new ThemedButton("What if?", true, 16);

    private final JButton firstButton = navigation("|<", "Back to the start (Home)");
    private final JButton previousMomentButton = navigation("<<", "The key moment before (Page Up)");
    private final JButton previousButton = navigation("<", "One step back (Left arrow)");
    private final JButton playButton = new ThemedButton("Play", true, 16);
    private final JButton nextButton = navigation(">", "One step forward (Right arrow)");
    private final JButton nextMomentButton = navigation(">>", "The next key moment (Page Down)");
    private final JButton lastButton = navigation(">|", "The end of the game (End)");
    private final JButton nextChoiceButton = new ThemedButton("Next choice", false, 15);
    private final JButton backButton = new ThemedButton("Back to Results", false, 15);

    private transient Consumer<Piece> whatIfPieceListener = piece -> { };

    public TimeTravelView() {
        super(new BorderLayout(14, 8), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));
        add(createTop(), BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(createSide(), BorderLayout.EAST);
        add(createBottom(), BorderLayout.SOUTH);
        board.setPieceClickListener(piece -> whatIfPieceListener.accept(piece));
        playButton.setPreferredSize(new Dimension(96, 40));
        playButton.setToolTipText("Play the game like a film (Space)");
        nextChoiceButton.setToolTipText("The next step where a person had a choice (C)");
        whatIfButton.setVisible(false);
        installKeys();
    }

    private static JButton navigation(String text, String tip) {
        JButton button = new ThemedButton(text, false, 16);
        button.setPreferredSize(new Dimension(58, 40));
        button.setToolTipText(tip);
        return button;
    }

    private JPanel createTop() {
        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(new ThemedLabel("Time Travel", ThemedLabel.Role.TITLE, 30, false, SwingConstants.LEFT));
        titles.add(subtitleLabel);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titles, BorderLayout.WEST);
        top.add(stepLabel, BorderLayout.EAST);
        return top;
    }

    private JPanel createSide() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        playerLabel.setOpaque(true);
        playerLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        for (JComponent component : new JComponent[] {playerLabel, storyLabel, momentLabel,
                decisionLabel, whatIfButton}) {
            component.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        content.add(new ThemedLabel("What happened", ThemedLabel.Role.STRONG, 17, true, SwingConstants.LEFT));
        content.add(Box.createVerticalStrut(8));
        content.add(playerLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(storyLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(momentLabel);
        content.add(Box.createVerticalStrut(16));
        content.add(decisionLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(whatIfButton);
        content.add(Box.createVerticalGlue());
        content.add(new Legend());

        ThemedPanel card = new ThemedPanel(new BorderLayout(), Kind.CARD);
        card.setPreferredSize(new Dimension(SIDE_WIDTH, 420));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel createBottom() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.setOpaque(false);
        buttons.add(backButton);
        buttons.add(Box.createHorizontalStrut(18));
        for (JButton button : new JButton[] {firstButton, previousMomentButton, previousButton,
                playButton, nextButton, nextMomentButton, lastButton}) {
            buttons.add(button);
        }
        buttons.add(Box.createHorizontalStrut(18));
        buttons.add(nextChoiceButton);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(bar, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.CENTER);
        return bottom;
    }

    /** The keys of the screen; they work while it is shown. */
    private void installKeys() {
        key(KeyEvent.VK_LEFT, previousButton);
        key(KeyEvent.VK_RIGHT, nextButton);
        key(KeyEvent.VK_PAGE_UP, previousMomentButton);
        key(KeyEvent.VK_PAGE_DOWN, nextMomentButton);
        key(KeyEvent.VK_HOME, firstButton);
        key(KeyEvent.VK_END, lastButton);
        key(KeyEvent.VK_SPACE, playButton);
        key(KeyEvent.VK_C, nextChoiceButton);
        key(KeyEvent.VK_ESCAPE, backButton);
    }

    private void key(int code, JButton button) {
        String name = "timeTravel." + code;
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(code, 0), name);
        getActionMap().put(name, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && button.isEnabled()) {
                    button.doClick(0);
                }
            }
        });
    }

    /**
     * Shows a new game to travel through.
     *
     * @param subtitle   one line under the title, e.g. who won
     * @param moments    the moment of every step, step 1 first
     * @param decisions  the steps where a person had a choice
     * @param characters what the pieces look like (bought in the token shop)
     */
    public void showTimeline(String subtitle, List<Timeline.Moment> moments, Set<Integer> decisions,
                             Map<PlayerColor, PieceCharacter> characters) {
        subtitleLabel.setText(subtitle);
        bar.show(moments, decisions);
        board.setCharacters(characters);
        setPlaying(false);
    }

    /**
     * Shows the board at one step and what happened in it.
     *
     * @param game   the game at that step (only drawn, never played)
     * @param step   the step, 0 to size
     * @param size   the number of steps
     * @param player who acted in this step, or null at step 0
     * @param color  that player's colour, or null at step 0
     * @param story  what happened, in words
     * @param moment the key moment of the step, or NONE
     */
    public void showStep(Game game, int step, int size, String player, PlayerColor color,
                         String story, Timeline.Moment moment) {
        board.showGame(game);
        bar.setPosition(step);
        stepLabel.setText("Step " + step + " of " + size);
        Theme theme = ThemeManager.get().current();
        if (player == null) {
            playerLabel.setText("Before the first roll");
            playerLabel.setBackground(new Color(0, 0, 0, 0));
            playerLabel.setForeground(theme.panelText());
        } else {
            playerLabel.setText(player + " (" + color.getDisplayName() + ")");
            playerLabel.setBackground(theme.playerLight(color));
            playerLabel.setForeground(theme.panelText());
            playerLabel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 6, 0, 0, theme.playerColor(color)),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        }
        playerLabel.setFont(theme.bodyFont(java.awt.Font.BOLD, 17));
        storyLabel.setText(html(story));
        momentLabel.setText(moment.isKey() ? "Key moment: " + momentName(moment) : " ");
        momentLabel.setForeground(TimelineBar.colorOf(moment));
        boolean atStart = step == 0;
        boolean atEnd = step == size;
        firstButton.setEnabled(!atStart);
        previousButton.setEnabled(!atStart);
        previousMomentButton.setEnabled(!atStart);
        nextButton.setEnabled(!atEnd);
        nextMomentButton.setEnabled(!atEnd);
        lastButton.setEnabled(!atEnd);
        showNoDecision();
        revalidate();
        repaint();
    }

    /** No choice can be made again at the step shown. */
    public void showNoDecision() {
        decisionLabel.setText(" ");
        whatIfButton.setVisible(false);
        board.setHighlighted(List.of());
    }

    /**
     * A person had a choice at the step shown: say what they did, and offer a What-if.
     *
     * @param text        what the player did and what can be tried
     * @param otherPieces the pieces that can be clicked to try them instead (may be empty)
     * @param button      the text of the What-if button, or null if a piece must be clicked
     */
    public void showDecision(String text, List<Piece> otherPieces, String button) {
        decisionLabel.setText(html(text));
        board.setHighlighted(otherPieces);
        whatIfButton.setVisible(button != null);
        if (button != null) {
            whatIfButton.setText(button);
        }
        revalidate();
    }

    /** @param playing true while the game plays like a film: the button then says Pause */
    public void setPlaying(boolean playing) {
        playButton.setText(playing ? "Pause" : "Play");
    }

    /** @param enabled false when there is no further choice to jump to */
    public void setNextChoiceEnabled(boolean enabled) {
        nextChoiceButton.setEnabled(enabled);
    }

    private static String momentName(Timeline.Moment moment) {
        return switch (moment) {
            case CAPTURE -> "a capture";
            case RIGHT_ANSWER -> "a right answer";
            case WRONG_ANSWER -> "a wrong answer";
            case SURPRISE -> "a Surprise event";
            case FINISH -> "a player finished";
            default -> "";
        };
    }

    private static String html(String text) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><body style='width: " + TEXT_WIDTH + "px'>" + safe + "</body></html>";
    }

    // ---- listeners, for the controller -------------------------------------------------

    /** @param listener gets the step clicked or dragged to on the bar */
    public void setStepListener(IntConsumer listener) {
        bar.setStepListener(listener);
    }

    /** @param listener gets a highlighted piece that was clicked, to play it instead */
    public void setWhatIfPieceListener(Consumer<Piece> listener) {
        whatIfPieceListener = listener;
    }

    public void addWhatIfListener(ActionListener listener) {
        whatIfButton.addActionListener(listener);
    }

    public void addFirstListener(ActionListener listener) {
        firstButton.addActionListener(listener);
    }

    public void addPreviousMomentListener(ActionListener listener) {
        previousMomentButton.addActionListener(listener);
    }

    public void addPreviousListener(ActionListener listener) {
        previousButton.addActionListener(listener);
    }

    public void addPlayListener(ActionListener listener) {
        playButton.addActionListener(listener);
    }

    public void addNextListener(ActionListener listener) {
        nextButton.addActionListener(listener);
    }

    public void addNextMomentListener(ActionListener listener) {
        nextMomentButton.addActionListener(listener);
    }

    public void addLastListener(ActionListener listener) {
        lastButton.addActionListener(listener);
    }

    public void addNextChoiceListener(ActionListener listener) {
        nextChoiceButton.addActionListener(listener);
    }

    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    // ---- for tests ------------------------------------------------------------------------

    /** @return the step the bar shows */
    public int getShownStep() {
        return bar.getPosition();
    }

    /** @return the text of what happened, without the HTML around it */
    public String getStoryText() {
        return plain(storyLabel.getText());
    }

    /** @return the text of the choice that can be tried again, or a blank */
    public String getDecisionText() {
        return plain(decisionLabel.getText());
    }

    /** @return the text under the title */
    public String getSubtitle() {
        return subtitleLabel.getText();
    }

    /** @return the text of the What-if button, or null when it is hidden */
    public String getWhatIfButtonText() {
        return whatIfButton.isVisible() ? whatIfButton.getText() : null;
    }

    /** @return the pieces that glow and can be clicked for a What-if */
    public List<Piece> getHighlightedPieces() {
        return board.highlighted;
    }

    /** @return the text of the play button: Play or Pause */
    public String getPlayText() {
        return playButton.getText();
    }

    private static String plain(String html) {
        return html.replaceAll("<[^>]*>", "").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&amp;", "&").trim();
    }

    BoardView boardView() {
        return board;
    }

    /** What the colours of the bar mean. */
    private static final class Legend extends JComponent {
        private static final long serialVersionUID = 1L;
        private static final Timeline.Moment[] SHOWN = {Timeline.Moment.CAPTURE,
                Timeline.Moment.RIGHT_ANSWER, Timeline.Moment.WRONG_ANSWER,
                Timeline.Moment.SURPRISE, Timeline.Moment.FINISH};

        Legend() {
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(SIDE_WIDTH - 40, 64));
            setMaximumSize(new Dimension(SIDE_WIDTH, 64));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme theme = ThemeManager.get().current();
            g.setFont(theme.bodyFont(java.awt.Font.PLAIN, 13));
            int lineHeight = 20;
            for (int i = 0; i < SHOWN.length; i++) {
                int x = (i % 2) * 150;
                int y = (i / 2) * lineHeight;
                g.setColor(TimelineBar.colorOf(SHOWN[i]));
                g.fillRoundRect(x, y + 4, 4, 12, 2, 2);
                g.setColor(theme.panelText());
                String name = momentName(SHOWN[i]).substring(2); // without "a "
                g.drawString(Character.toUpperCase(name.charAt(0)) + name.substring(1), x + 10, y + 15);
            }
            int y = 2 * lineHeight;   // the last row has one moment and the dot of a choice
            g.fillOval(150 + 1, y + 7, 5, 5);
            g.drawString("A choice", 150 + 10, y + 15);
            g.dispose();
        }
    }
}
