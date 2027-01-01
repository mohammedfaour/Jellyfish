package View;

import Model.WinnerSummary;
import Model.WinnerSummary.Medal;
import Model.WinnerSummary.Place;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Winner screen, the final-result screen of a game (FR-UI-05).
 * <p>
 * It shows a trophy and the winner's name in the winner's colour, then the place of every
 * player with a medal for the first three (the last player, who did not finish, gets none:
 * FR-M-13), the player's colour and how many pieces reached home, then the difficulty, the
 * game time and the Game History number of the saved game (FR-H-02). Buttons lead to a new
 * game or the main menu.
 * <p>
 * The view only shows the {@link WinnerSummary} the controller gives it; the medals and the
 * time format are decided in the Model.
 */
public class ResultsView extends ThemedPanel {

    private static final long serialVersionUID = 1L;
    private static final Color GOLD = new Color(232, 185, 35);
    private static final Color SILVER = new Color(185, 190, 198);
    private static final Color BRONZE = new Color(205, 127, 50);
    private static final Color TEXT = new Color(40, 40, 40);
    private static final int MEDAL_SIZE = 30;

    /** Opens the wrong questions; hidden when there are none (bonus, FR-Q-10 proposed). */
    private final JButton reviewButton = new ThemedButton("Review Mistakes", false, 17);
    /** Opens the token shop (bonus, FR-T-02 proposed). */
    private final JButton shopButton = new ThemedButton("Token Shop", false, 17);
    /** Opens the Advanced Match Report of this game (bonus, Exercise 7); in the card, under the time. */
    private final JButton matchReportButton = new ThemedButton("Match Report", false, 16);
    private final JLabel trophy = new JLabel(new TrophyIcon(84));
    private final JLabel winnerLabel = new JLabel(" ", SwingConstants.CENTER);
    private final ThemedPanel card = new ThemedPanel(new BorderLayout(), Kind.CARD);
    private final JPanel standingsPanel = new JPanel(new GridLayout(0, 1, 0, 8));
    private final JLabel difficultyLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 17, true,
            SwingConstants.CENTER);
    private final JLabel durationLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 17, true,
            SwingConstants.CENTER);
    private final JLabel savedLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, true,
            SwingConstants.CENTER);
    /** Opens the Time Travel screen of the game (bonus, FR-TT-02 proposed). */
    private final JButton timeTravelButton = new ThemedButton("Time Travel: watch it again", false, 16);
    private final JButton newGameButton = new ThemedButton("New Game", true, 17);
    private final JButton menuButton = new ThemedButton("Main Menu", false, 17);
    /** Fireworks over the results for the winner (bonus), and when they started. */
    private Fireworks fireworks;
    private long fireworksStart;
    private final javax.swing.Timer fireworksTimer = new javax.swing.Timer(16, e -> {
        if (fireworks == null || fireworksSeconds() > fireworks.length()) {
            ((javax.swing.Timer) e.getSource()).stop();
            fireworks = null;
        } else if (!isShowing()) {
            ((javax.swing.Timer) e.getSource()).stop();     // nothing to draw off the screen
        }
        repaint();
    });

    public ResultsView() {
        super(new BorderLayout(), Kind.SCREEN); // drawn by the theme in use (FR-UI-09)
        setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));

        add(new ThemedLabel("Game Over", ThemedLabel.Role.TITLE, 40, false, SwingConstants.CENTER),
                BorderLayout.NORTH);

        // Centre the results card in the middle of the screen.
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        card.add(createContent(), BorderLayout.CENTER);
        centre.add(card);
        add(centre, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {menuButton, reviewButton, shopButton, newGameButton}) {
            button.setPreferredSize(new Dimension(190, 50));
            buttons.add(button);
        }
        add(buttons, BorderLayout.SOUTH);
        setReviewVisible(false);
    }

    private JPanel createContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        winnerLabel.setOpaque(true);
        standingsPanel.setOpaque(false);
        standingsPanel.setBorder(BorderFactory.createEmptyBorder(18, 0, 16, 0));

        timeTravelButton.setToolTipText("Watch the game again step by step, and try another choice (What if?)");
        // Time Travel and the Match Report (bonuses) share one row, so the card stays low enough
        matchReportButton.setToolTipText("What every player did in this game");
        matchReportButton.setPreferredSize(new Dimension(170, timeTravelButton.getPreferredSize().height));
        matchReportButton.setVisible(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);
        actions.add(timeTravelButton);
        actions.add(matchReportButton);
        for (JComponent component : new JComponent[] {trophy, winnerLabel, standingsPanel,
                difficultyLabel, durationLabel, savedLabel, actions}) {
            component.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(component);
        }
        content.add(Box.createVerticalStrut(10), content.getComponentCount() - 1);
        content.add(Box.createVerticalStrut(8), 1); // a little space under the trophy
        return content;
    }

    /**
     * Shows the results of a finished game.
     *
     * @param summary the winner, the places, the difficulty, the time and the saved game
     */
    public void showResults(WinnerSummary summary) {
        Theme theme = ThemeManager.get().current();
        Place winner = summary.getWinner();
        winnerLabel.setText(summary.getHeadline());
        winnerLabel.setFont(theme.titleFont(30));
        winnerLabel.setForeground(theme.panelText());
        winnerLabel.setBackground(theme.playerLight(winner.color()));
        winnerLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.playerColor(winner.color()), 3),
                BorderFactory.createEmptyBorder(8, 28, 8, 28)));

        standingsPanel.removeAll();
        for (Place place : summary.getPlaces()) {
            standingsPanel.add(createPlaceRow(place, theme));
        }
        difficultyLabel.setText("Difficulty: " + summary.getDifficultyText());
        durationLabel.setText("Game time: " + summary.getDurationText());
        String saved = summary.getSavedText();
        savedLabel.setText(saved.isEmpty() ? " " : saved);
        Color mine = theme.playerColor(winner.color());
        fireworks = new Fireworks(4.5, 2.6, new Color[] {mine, mine.brighter(), GOLD, new Color(255, 250, 235)},
                System.nanoTime());
        fireworksStart = System.nanoTime();
        fireworksTimer.restart();
        revalidate();
        repaint();
    }

    private double fireworksSeconds() {
        return (System.nanoTime() - fireworksStart) / 1e9;
    }

    /** @return true while fireworks are going on over the results (tests) */
    boolean hasFireworks() {
        return fireworks != null;
    }

    /** Draws the screen, then the fireworks over it. */
    @Override
    public void paint(Graphics g) {
        super.paint(g);
        Fireworks f = fireworks;
        if (f != null) {
            f.paint((Graphics2D) g, getWidth(), getHeight(), fireworksSeconds());
        }
    }

    /** One line: medal, place, a square in the player's colour, the name and pieces home. */
    private static JPanel createPlaceRow(Place place, Theme theme) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        row.setOpaque(false);

        JLabel medal = new JLabel(new MedalIcon(place.medal(), place.rank()));
        medal.setPreferredSize(new Dimension(MEDAL_SIZE, MEDAL_SIZE));

        JLabel rank = new JLabel(ordinal(place.rank()));
        rank.setFont(theme.bodyFont(Font.BOLD, 20));
        rank.setForeground(theme.panelText());
        rank.setPreferredSize(new Dimension(50, 28));

        JLabel colour = new JLabel();
        colour.setOpaque(true);
        colour.setBackground(theme.playerColor(place.color()));
        colour.setBorder(BorderFactory.createLineBorder(theme.panelText()));
        colour.setPreferredSize(new Dimension(24, 24));

        JLabel name = new JLabel(place.name() + " (" + place.color().getDisplayName() + ")");
        name.setFont(theme.bodyFont(place.rank() == 1 ? Font.BOLD : Font.PLAIN, 20));
        name.setForeground(theme.panelText());
        name.setPreferredSize(new Dimension(250, 28));

        JLabel home = new JLabel(place.piecesHome() + "/4 pieces home");
        home.setFont(theme.bodyFont(Font.PLAIN, 15));
        home.setForeground(theme.panelText());
        home.setPreferredSize(new Dimension(130, 28));

        row.add(medal);
        row.add(rank);
        row.add(colour);
        row.add(name);
        row.add(home);
        return row;
    }

    /**
     * Adds to every line the tokens that the player got for this game and has now (bonus,
     * FR-T-01 proposed). To be called after {@link #showResults}.
     *
     * @param earned   the tokens for every place, first place first; 0 for a computer player
     * @param balances how many tokens these players have now
     */
    public void showTokens(List<Integer> earned, List<Integer> balances) {
        Theme theme = ThemeManager.get().current();
        for (int i = 0; i < earned.size(); i++) {
            JLabel tokens = new JLabel();
            tokens.setPreferredSize(new Dimension(170, 28)); // also when it is empty: the lines stay aligned
            if (earned.get(i) > 0) {
                tokens.setIcon(new TokenIcon(22));
                tokens.setText("+" + earned.get(i) + "  (now " + balances.get(i) + ")");
                tokens.setToolTipText("Tokens for the shop");
            }
            tokens.setFont(theme.bodyFont(Font.BOLD, 15));
            tokens.setForeground(theme.panelText());
            ((JPanel) standingsPanel.getComponent(i)).add(tokens);
        }
        revalidate();
        repaint();
    }

    /** @return 1st, 2nd, 3rd or 4th */
    private static String ordinal(int rank) {
        switch (rank) {
            case 1:
                return "1st";
            case 2:
                return "2nd";
            case 3:
                return "3rd";
            default:
                return rank + "th";
        }
    }

    /** @param visible true if there are wrong questions to review */
    public void setReviewVisible(boolean visible) {
        reviewButton.setVisible(visible);
    }

    /** @return true if "Review Mistakes" is on the screen */
    public boolean isReviewVisible() {
        return reviewButton.isVisible();
    }

    /** @param listener called when "Review Mistakes" is pressed */
    public void addReviewListener(ActionListener listener) {
        reviewButton.addActionListener(listener);
    }

    /** @param visible true if the game has a Match Report to show (bonus, Exercise 7) */
    public void setMatchReportVisible(boolean visible) {
        matchReportButton.setVisible(visible);
    }

    /** @return true if "Match Report" is on the screen */
    public boolean isMatchReportVisible() {
        return matchReportButton.isVisible();
    }

    /** @param listener called when "Match Report" is pressed */
    public void addMatchReportListener(ActionListener listener) {
        matchReportButton.addActionListener(listener);
    }

    /** @param listener called when "Token Shop" is pressed */
    public void addTimeTravelListener(ActionListener listener) {
        timeTravelButton.addActionListener(listener);
    }

    /** @param visible false when the game cannot be watched again */
    public void setTimeTravelVisible(boolean visible) {
        timeTravelButton.setVisible(visible);
    }

    /** @return true if the Time Travel button is shown (tests) */
    public boolean isTimeTravelVisible() {
        return timeTravelButton.isVisible();
    }

    public void addShopListener(ActionListener listener) {
        shopButton.addActionListener(listener);
    }

    /** @param listener called when "New Game" is pressed */
    public void addNewGameListener(ActionListener listener) {
        newGameButton.addActionListener(listener);
    }

    /** @param listener called when "Main Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }

    /** A gold cup, painted so it looks the same on every computer (no image file, no emoji). */
    private static final class TrophyIcon implements Icon {
        private final int size;

        TrophyIcon(int size) {
            this.size = size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            double s = size;
            Color edge = GOLD.darker();

            // Handles on both sides of the cup.
            g2.setStroke(new BasicStroke((float) (s * 0.07)));
            g2.setColor(edge);
            g2.draw(new Arc2D.Double(s * 0.06, s * 0.14, s * 0.32, s * 0.30, 90, 180, Arc2D.OPEN));
            g2.draw(new Arc2D.Double(s * 0.62, s * 0.14, s * 0.32, s * 0.30, 270, 180, Arc2D.OPEN));

            // The cup.
            Path2D cup = new Path2D.Double();
            cup.moveTo(s * 0.22, s * 0.10);
            cup.lineTo(s * 0.78, s * 0.10);
            cup.curveTo(s * 0.78, s * 0.48, s * 0.64, s * 0.60, s * 0.50, s * 0.60);
            cup.curveTo(s * 0.36, s * 0.60, s * 0.22, s * 0.48, s * 0.22, s * 0.10);
            cup.closePath();
            g2.setColor(GOLD);
            g2.fill(cup);
            g2.setStroke(new BasicStroke((float) (s * 0.025)));
            g2.setColor(edge);
            g2.draw(cup);

            // Stem and base.
            RoundRectangle2D stem = new RoundRectangle2D.Double(s * 0.45, s * 0.58, s * 0.10,
                    s * 0.18, s * 0.03, s * 0.03);
            RoundRectangle2D base = new RoundRectangle2D.Double(s * 0.28, s * 0.76, s * 0.44,
                    s * 0.12, s * 0.05, s * 0.05);
            g2.setColor(GOLD);
            g2.fill(stem);
            g2.fill(base);
            g2.setColor(edge);
            g2.draw(stem);
            g2.draw(base);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    /** A round medal with the place number; empty space for {@link Medal#NONE}. */
    private static final class MedalIcon implements Icon {
        private final Medal medal;
        private final int rank;

        MedalIcon(Medal medal, int rank) {
            this.medal = medal;
            this.rank = rank;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Color colour = switch (medal) {
                case GOLD -> GOLD;
                case SILVER -> SILVER;
                case BRONZE -> BRONZE;
                case NONE -> null;
            };
            if (colour == null) {
                return; // the last player: no medal, only the space, so the rows stay aligned
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int d = MEDAL_SIZE - 2;
            g2.setColor(colour);
            g2.fillOval(x + 1, y + 1, d, d);
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(colour.darker());
            g2.drawOval(x + 1, y + 1, d, d);

            g2.setFont(new Font("Arial", Font.BOLD, 15));
            FontMetrics metrics = g2.getFontMetrics();
            String text = String.valueOf(rank);
            g2.setColor(TEXT);
            g2.drawString(text, x + 1 + (d - metrics.stringWidth(text)) / 2,
                    y + 1 + (d - metrics.getHeight()) / 2 + metrics.getAscent());
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return MEDAL_SIZE;
        }

        @Override
        public int getIconHeight() {
            return MEDAL_SIZE;
        }
    }
}
