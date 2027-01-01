package View;

import Model.Game;
import Model.GameListener;
import Model.MoveResult;
import Model.Piece;
import Model.PieceCharacter;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionEffectResult;
import Model.RollResult;
import Model.SurpriseEvent;
import Model.SurpriseResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.event.HierarchyEvent;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The game screen: the board in the middle and a side panel (FR-UI-03) with the
 * current player, the last dice value, a message about what to do next, the game
 * time and the legend (FR-UI-07).
 * <p>
 * <b>Observer pattern.</b> The game screen observes the {@link Game}: {@link #watch(Game)}
 * registers the side panel (this class) and the board ({@link BoardView}) as
 * {@link GameListener}s. After every roll and move the game tells them, and each one
 * updates itself from the game. The controller only passes the user's actions to the
 * game and never updates the screen itself.
 * <p>
 * The screen, the side panel, the dice and the buttons are drawn by the theme in use
 * (FR-UI-09).
 */
public class GameView extends ThemedPanel implements GameListener {

    private static final long serialVersionUID = 1L;

    private final Board3DView boardView = new Board3DView();
    /** Switches between the 3D table and the flat board (bonus). */
    private final JButton viewButton = new ThemedButton(" ", false, 13);
    private final JLabel difficultyLabel = new ThemedLabel(" ", ThemedLabel.Role.STRONG, 16, true,
            SwingConstants.LEFT);
    private final JLabel currentPlayerLabel = new JLabel(" ") {
        private static final long serialVersionUID = 1L;

        @Override
        public javax.swing.JToolTip createToolTip() {
            return ThemedToolTips.create(this);
        }
    };
    private final DieView diceLabel = new DieView(false);
    /** The Boost or UltraBoost die on Medium and Hard (FR-G-06); hidden on Easy. */
    private final DieView multiplierLabel = new DieView(true);
    private final JLabel diceCaption = new ThemedLabel(" ", ThemedLabel.Role.BODY, 13, true,
            SwingConstants.LEFT);
    /** Surprise event 6 was drawn: the next roll shows the UltraBoost die (FR-S-08). */
    private boolean specialRollNext;
    /** True for the players that the computer plays (bonus). */
    private transient Predicate<Player> computerCheck = player -> false;
    private final JLabel messageLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 14, true,
            SwingConstants.LEFT);
    private final JLabel timerLabel = new ThemedLabel("00:00", ThemedLabel.Role.BODY, 16, true,
            SwingConstants.LEFT);
    private final JButton rollButton = new ThemedButton("Roll Dice", true, 17);
    private final JButton menuButton = new ThemedButton("Back to Menu", false, 14);
    /** Asks the Smart Move Advisor for a hint (bonus, Exercise 7); on while a person chooses a piece. */
    private final JButton hintButton = new ThemedButton("Hint", false, 14);
    private static final String HINT_TIP = "A suggestion for your move, and why. It never moves for you. Key: H.";

    public GameView() {
        super(new BorderLayout(10, 0), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(boardView, BorderLayout.CENTER);
        sidePanel = createSidePanel();
        add(sidePanel, BorderLayout.EAST);
        // the 3D table fills the screen and draws its own controls; the flat board keeps the panel
        boardView.hud.setSource(new Hud3D.Source() {
            @Override
            public String message() {
                return messageLabel.getText();
            }

            @Override
            public String time() {
                return timerLabel.getText().replace("Time:", "").trim();
            }

            @Override
            public boolean canRoll() {
                return rollButton.isEnabled();
            }

            @Override
            public boolean isComputer(Player player) {
                return GameView.this.isComputer(player);
            }

            @Override
            public void roll() {
                rollButton.doClick();
            }

            @Override
            public void backToMenu() {
                menuButton.doClick();
            }

            @Override
            public void flatBoard() {
                boardView.setThreeD(false);
            }
        });
        boardView.setCanRoll(rollButton::isEnabled);
        setUpKeys();
        boardView.setViewListener(this::showViewChoice);
        showViewChoice();
    }

    /**
     * The keyboard as a second way to play (bonus, FR-UI-13 proposed). The screen itself keeps the
     * keyboard, not one of its buttons: otherwise Space would press the button that was used
     * last, for example Back to Menu, and not roll the dice.
     */
    private void setUpKeys() {
        GameKeys.install(this, this::rollWithKey, this::moveWithKey, this::hintWithKey);
        for (JButton button : new JButton[] {rollButton, hintButton, viewButton, menuButton}) {
            button.setRequestFocusEnabled(false);   // the mouse presses it without giving it the keyboard
        }
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                requestFocusInWindow();
            }
        });
    }

    private void rollWithKey() {
        setUsingKeys(true);
        if (!boardView.endCelebration() && rollButton.isEnabled()) {
            rollButton.doClick();
        }
    }

    private void hintWithKey() {
        if (!boardView.endCelebration() && hintButton.isEnabled()) {
            hintButton.doClick();
        }
    }

    private void moveWithKey(int number) {
        setUsingKeys(true);
        Piece piece = personChooses && !boardView.endCelebration() ? boardView.highlightedPiece(number) : null;
        if (piece != null) {
            pieceListener.accept(piece);
        }
    }

    /** The numbers on the pieces help a player who uses the keys; they are not shown to others. */
    private void setUsingKeys(boolean using) {
        usingKeys = using;
        boardView.setNumbersShown(usingKeys && personChooses);
    }

    private JPanel sidePanel;
    /** True after a key was used, until a piece is clicked with the mouse. */
    private boolean usingKeys;
    /** True while a person must choose which piece to move. */
    private boolean personChooses;
    private transient Consumer<Piece> pieceListener = piece -> { };

    private JPanel createSidePanel() {
        // The side panel is a card drawn by the theme (FR-UI-09). Its top and its buttons always
        // have their full height; the legend between them takes the room that is left.
        ThemedPanel side = new ThemedPanel(new BorderLayout(0, 8), Kind.CARD);
        side.setBorder(BorderFactory.createEmptyBorder(19, 18, 16, 18));
        side.setPreferredSize(new Dimension(310, 0));
        JPanel top = column();
        JPanel buttons = column();

        currentPlayerLabel.setOpaque(true);
        currentPlayerLabel.setMaximumSize(new Dimension(274, 40));
        messageLabel.setPreferredSize(new Dimension(274, 58));
        messageLabel.setMaximumSize(new Dimension(274, 58));
        messageLabel.setVerticalAlignment(SwingConstants.TOP);
        hintButton.setPreferredSize(new Dimension(78, 46));
        hintButton.setEnabled(false);
        JPanel rollRow = new JPanel(new BorderLayout(8, 0));   // Roll Dice, and Hint beside it
        rollRow.setOpaque(false);
        rollRow.add(rollButton, BorderLayout.CENTER);
        rollRow.add(hintButton, BorderLayout.EAST);
        rollRow.setPreferredSize(new Dimension(274, 46));
        rollRow.setMaximumSize(new Dimension(274, 46));

        // Explanations shown when the mouse rests on a part of the panel (FR-UI-10, proposed).
        difficultyLabel.setToolTipText("The level of this game. It decides the board and the dice.");
        currentPlayerLabel.setToolTipText("The player whose turn it is now, in their colour.");
        diceLabel.setToolTipText("The regular die. Its last value is shown after every roll.");
        multiplierLabel.setToolTipText("<html>The second die on Medium and Hard (Boost or UltraBoost)."
                + "<br>Together with the regular die it decides how far a piece moves.</html>");
        rollButton.setToolTipText("Roll the dice. It works when it is your turn to roll. Key: Space.");
        hintButton.setToolTipText(HINT_TIP);
        messageLabel.setToolTipText("What just happened and what to do next.");
        timerLabel.setToolTipText("How long this game has been running.");
        menuButton.setToolTipText("Leave this game and go back to the main menu. The game is not saved.");

        JPanel gameRow = new JPanel(new BorderLayout());
        gameRow.setOpaque(false);
        gameRow.add(difficultyLabel, BorderLayout.CENTER);
        gameRow.add(timerLabel, BorderLayout.EAST);
        addLeft(top, gameRow);
        top.add(Box.createVerticalStrut(6));
        addLeft(top, new ThemedLabel("Current turn:", ThemedLabel.Role.BODY, 15, true, SwingConstants.LEFT));
        addLeft(top, currentPlayerLabel);
        top.add(Box.createVerticalStrut(8));
        JPanel diceRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        diceRow.setOpaque(false);
        diceRow.add(diceLabel);
        diceRow.add(Box.createHorizontalStrut(10));
        diceRow.add(multiplierLabel);
        diceRow.add(Box.createHorizontalStrut(10));
        diceRow.add(diceCaption);
        diceRow.setMaximumSize(new Dimension(274, 74));
        addLeft(top, diceRow);
        top.add(Box.createVerticalStrut(6));
        addLeft(top, rollRow);
        top.add(Box.createVerticalStrut(6));
        addLeft(top, messageLabel);
        viewButton.setToolTipText("Show the board as a 3D table that turns to each player, or flat from above.");
        viewButton.addActionListener(e -> {
            boardView.setThreeD(!boardView.isThreeD());
            showViewChoice();
        });
        showViewChoice();
        SoundToggles toggles = new SoundToggles(); // music and sounds on or off (FR-UI-11, proposed)
        toggles.setPreferredSize(new Dimension(274, 36));
        addLeft(buttons, toggles);
        buttons.add(Box.createVerticalStrut(6));
        JPanel leaveRow = new JPanel(new GridLayout(1, 2, 8, 0));
        leaveRow.setOpaque(false);
        leaveRow.add(viewButton);
        leaveRow.add(menuButton);
        leaveRow.setPreferredSize(new Dimension(274, 38));
        leaveRow.setMaximumSize(new Dimension(274, 38));
        addLeft(buttons, leaveRow);

        JScrollPane legend = new JScrollPane(new LegendPanel(), ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        legend.setBorder(null);
        legend.setOpaque(false);
        legend.getViewport().setOpaque(false);
        side.add(top, BorderLayout.NORTH);
        side.add(legend, BorderLayout.CENTER);
        side.add(buttons, BorderLayout.SOUTH);
        return side;
    }

    private static JPanel column() {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        return column;
    }

    /** @return the text of the 3D / flat control: the view on the screen now, on both views */
    static String viewText(boolean threeD) {
        return threeD ? "View: 3D table" : "View: flat board";
    }

    private void showViewChoice() {
        viewButton.setText(viewText(boardView.isThreeD()));
        if (sidePanel != null) {
            boolean full = boardView.isThreeD();
            sidePanel.setVisible(!full);
            setBorder(BorderFactory.createEmptyBorder(full ? 0 : 10, full ? 0 : 10, full ? 0 : 10, full ? 0 : 10));
            revalidate();
            repaint();
        }
    }

    /** @return the board (for tests) */
    Board3DView getBoardView() {
        return boardView;
    }

    /** @return the panel beside the flat board (for tests) */
    JPanel getSidePanel() {
        return sidePanel;
    }

    /** Presses the 3D / flat button (for tests). */
    void pressViewButton() {
        viewButton.doClick();
    }

    private static void addLeft(JPanel panel, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
    }

    /** @param characters what the pieces of a colour look like (bonus, FR-T-03); a pawn if not named */
    public void setCharacters(Map<PlayerColor, PieceCharacter> characters) {
        boardView.setCharacters(characters);
    }

    /**
     * Shows a new game and starts observing it: the side panel and the board register
     * with the game as listeners.
     */
    public void watch(Game game) {
        boardView.showGame(game);
        difficultyLabel.setText("Difficulty: " + game.getBoard().getDifficulty());
        diceLabel.setValue(0);
        multiplierLabel.setValue(0);
        specialRollNext = false;
        showDiceCaption(game, false);
        timerLabel.setText("Time: 00:00");
        updateRollButton(game);
        showCurrentPlayer(game.getCurrentPlayer());
        showMessage("Roll the dice. You need a 6 to bring a piece out.");
        game.addListener(this);
        game.addListener(boardView);
    }

    /** Stops observing the game, e.g. when the players leave it. */
    public void stopWatching(Game game) {
        game.removeListener(this);
        game.removeListener(boardView);
    }

    /** Observer: show the roll, whose turn it is, and what to do next. */
    @Override
    public void diceRolled(Game game, RollResult roll) {
        showDiceCaption(game, specialRollNext);
        specialRollNext = false;
        diceLabel.roll(roll.value(), 6); // the dice roll for a moment (bonus)
        String name = roll.player().getName();
        String rolled = String.valueOf(roll.value());
        if (roll.hasMultiplier()) {
            int maxFace = game.getDice().getMultiplierDie().map(Model.Dice::getMaxValue).orElse(6);
            multiplierLabel.roll(roll.multiplierValue(), Math.max(maxFace, roll.multiplierValue()));
            rolled += " and " + roll.multiplierValue();
        }
        switch (roll.outcome()) {
            case CHOOSE_PIECE:
                showMessage(name + " rolled " + rolled + stepsText(game, roll)
                        + (isComputer(roll.player()) ? ". The computer chooses a piece."
                                : usingKeys ? ". Press the number of a piece, or click it."
                                : ". Click a highlighted piece."));
                break;
            case ROLL_AGAIN:
                // After a special roll (FR-S-08) the extra roll comes from the earlier 6.
                showMessage(roll.value() == 6
                        ? name + " rolled a 6 but no piece can move. Roll again."
                        : name + " rolled " + rolled + " - no piece can move. Roll again.");
                break;
            case TURN_FORFEITED:
                showMessage(name + " rolled three 6s in a row and loses the turn. "
                        + nextTurnText(game));
                break;
            case TURN_PASSED:
            default:
                showMessage(name + " rolled " + rolled + " - no piece can move. "
                        + nextTurnText(game));
                break;
        }
        // While a piece must be chosen, the only allowed action is a click on the board.
        updateRollButton(game);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /** Observer: describe the move and show whose turn it is now. */
    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        StringBuilder message = new StringBuilder(mover.getName() + " moved.");
        if (result.capturedAny()) {
            message.append(" Captured ").append(result.captured().size()).append(" piece(s)!");
        }
        if (game.getRanking().isRanked(mover)) {
            message.append(" ").append(mover.getName()).append(" finished in place ")
                   .append(game.getRanking().getRank(mover)).append("!");
        } else if (result.finished()) {
            message.append(" A piece reached home!");
        }
        if (game.getPhase() == Game.Phase.WAITING_FOR_ANSWER) {
            // FR-Q-03: the question window opens now; the turn text follows the answer.
            message.append(" Question square - ").append(mover.getName())
                   .append(" must answer a question.");
        } else if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
            // FR-S-04: the choice window opens now; the outcome follows the choice.
            message.append(" Surprise square - ").append(mover.getName())
                   .append(" must choose an opponent's piece to push back.");
        } else if (!game.isOver()) {
            if (game.getCurrentPlayer() == mover) {
                message.append(" Rolled a 6 - roll again.");
            } else {
                message.append(" ").append(nextTurnText(game));
            }
        }
        showMessage(message.toString());
        updateRollButton(game);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /**
     * Observer: say which Surprise event happened and what it did, and whose turn it is now
     * (FR-S-09, QUAL-07). The board view draws the moved pieces.
     */
    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        StringBuilder message = new StringBuilder(SurpriseDialog.describe(game, result));
        if (result.event() == SurpriseEvent.SPECIAL_ROLL) {
            specialRollNext = true;
        } else if (!game.isOver()) {
            message.append(" ").append(game.getCurrentPlayer() == result.player()
                    ? result.player().getName() + " rolls again."
                    : nextTurnText(game));
        }
        showMessage(message.toString());
        updateRollButton(game);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /**
     * Shows which dice are rolled: the regular die and, on Medium and Hard, the Boost or
     * UltraBoost die (FR-G-06); for the special roll of Surprise event 6, the UltraBoost die
     * on every level (FR-S-08).
     */
    private void showDiceCaption(Game game, boolean specialRoll) {
        boolean multiplier = specialRoll || game.getDice().hasMultiplierDie();
        multiplierLabel.setVisible(multiplier);
        if (specialRoll) {
            diceCaption.setText("<html>Special roll:<br>regular die<br>and UltraBoost</html>");
        } else {
            diceCaption.setText(multiplier
                    ? "<html>Regular die<br>and " + game.getDice().getMultiplierDie().get().getName() + "</html>"
                    : "Regular die");
        }
    }

    /** Observer: say what the answered question did to the piece (FR-Q-06..09, QUAL-07). */
    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        String answer = result.correct() ? "Correct answer" : "Wrong answer";
        String move;
        switch (result.limit()) {
            case STOPPED_AT_START:
                move = "the piece went back to its Start square";
                break;
            case STOPPED_BEFORE_BLOCK:
                move = "the piece stopped before a Double Block";
                break;
            case OVERSHOOT_NO_MOVE:
                move = "the piece cannot pass the finish, so it stays";
                break;
            case NONE:
            default:
                int steps = result.stepsMoved();
                move = steps == 0 ? "the piece stays"
                        : "the piece moves " + (steps > 0 ? "forward " : "back ")
                          + Math.abs(steps) + (Math.abs(steps) == 1 ? " step" : " steps");
                break;
        }
        StringBuilder message = new StringBuilder(answer + ": " + move + ".");
        if (result.capturedAny()) {
            message.append(" Captured ").append(result.captured().size()).append(" piece(s)!");
        }
        if (result.finished()) {
            message.append(" A piece reached home!");
        }
        if (!game.isOver()) {
            message.append(" ").append(nextTurnText(game));
        }
        showMessage(message.toString());
        updateRollButton(game);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /**
     * On Medium and Hard: the number of steps the Model gives for this roll (FR-G-11), e.g.
     * " (8 steps)". Empty on Easy, where the die value is the number of steps.
     * <p>
     * The steps are counted for a legal piece that is already on the board. A piece in its
     * castle has no step count: it enters with the regular 6 (FR-G-12), and asking the Model
     * for its steps throws. When only castle pieces can move, the text is empty.
     */
    static String stepsText(Game game, RollResult roll) {
        if (!roll.hasMultiplier()) {
            return "";
        }
        for (Piece piece : roll.legalMoves()) {
            if (!piece.isInCastle()) {
                int steps = game.stepsFor(piece);
                return " (" + steps + (steps == 1 ? " step" : " steps") + ")";
            }
        }
        return "";
    }

    /**
     * Celebrates the winner over the 3D table (fireworks, the places), then runs
     * {@code then}; on the flat board it runs at once.
     *
     * @param then what to do after the celebration (open the results screen)
     */
    /** @return how long the board takes to move this piece (milliseconds), for the sounds */
    public int landingMillis(Model.MoveResult result) {
        return boardView.landingMillis(result);
    }

    public void celebrateThen(Runnable then) {
        boardView.celebrateWin(then);
    }

    /** Observer: no more rolls once the game is over. */
    @Override
    public void gameOver(Game game) {
        rollButton.setEnabled(false);
        hintButton.setEnabled(false);
        showMessage(game.getWinner().getName() + " won the game!");
    }

    /** @return e.g. "Now it is Amjad's turn." */
    private String nextTurnText(Game game) {
        return "Now it is " + game.getCurrentPlayer().getName() + "'s turn"
                + (isComputer(game.getCurrentPlayer()) ? " (computer)." : ".");
    }

    /**
     * Tells the screen which players the computer plays (bonus): their turns need no
     * clicks, so Roll Dice stays off and the messages say what the computer does.
     *
     * @param check true for a player that the computer plays; null means nobody
     */
    public void setComputerPlayers(Predicate<Player> check) {
        this.computerCheck = check == null ? player -> false : check;
        boardView.setFollowedPlayers(player -> !computerCheck.test(player));   // the camera turns to people
    }

    private boolean isComputer(Player player) {
        return player != null && computerCheck.test(player);
    }

    /** Roll Dice is on only when a person must roll now. */
    private void updateRollButton(Game game) {
        boolean person = !isComputer(game.getCurrentPlayer());
        boolean hadKeyboard = rollButton.isFocusOwner();
        rollButton.setEnabled(game.getPhase() == Game.Phase.WAITING_FOR_ROLL && person);
        if (hadKeyboard && !rollButton.isEnabled()) {
            requestFocusInWindow();     // or Swing gives the keyboard to the next button, Music
        }
        personChooses = game.getPhase() == Game.Phase.WAITING_FOR_MOVE && person;
        hintButton.setEnabled(personChooses);
        hintButton.setToolTipText(HINT_TIP);
        boardView.setNumbersShown(usingKeys && personChooses);
    }

    /** @return true if Roll Dice can be pressed now (for tests) */
    public boolean isRollEnabled() {
        return rollButton.isEnabled();
    }

    /**
     * A What-if game from the Time Travel screen goes on in the middle of a turn (bonus,
     * FR-TT-03 proposed): shows the dice of the roll the player chooses for, and a message.
     *
     * @param game    the What-if game, already watched
     * @param message what happens now
     */
    public void showWhatIf(Game game, String message) {
        Model.DiceRoll roll = game.getLastDiceRoll();
        if (roll != null) {
            diceLabel.setValue(roll.regular());
            multiplierLabel.setValue(roll.hasMultiplier() ? roll.multiplier() : 0);
        }
        showMessage(message);
    }

    /** Shows a short message under the dice, e.g. what the player should do now. */
    private void showMessage(String message) {
        // HTML lets a long message wrap onto a second line; escape names like "<Bob>".
        String text = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        messageLabel.setText("<html>" + text + "</html>");
    }

    /** Shows whose turn it is, in the player's colour as the theme draws it. */
    private void showCurrentPlayer(Player player) {
        Theme theme = ThemeManager.get().current();
        currentPlayerLabel.setText(player.getName() + " (" + player.getColor().getDisplayName()
                + (isComputer(player) ? ", computer)" : ")"));
        currentPlayerLabel.setFont(theme.bodyFont(Font.BOLD, 20));
        currentPlayerLabel.setForeground(theme.panelText());
        currentPlayerLabel.setBackground(theme.playerLight(player.getColor()));
        currentPlayerLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, theme.playerColor(player.getColor())),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
    }

    /** Shows the game time, e.g. 75 seconds as "01:15". */
    public void showTime(int seconds) {
        timerLabel.setText(String.format("Time: %02d:%02d", seconds / 60, seconds % 60));
    }

    /** @param listener called when "Roll Dice" is pressed */
    public void addRollListener(ActionListener listener) {
        rollButton.addActionListener(listener);
    }

    /** @param listener called with the piece when a highlighted piece is clicked */
    public void setPieceClickListener(Consumer<Piece> listener) {
        pieceListener = listener;
        boardView.setPieceClickListener(piece -> {
            setUsingKeys(false);
            listener.accept(piece);
        });
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }

    /** @param listener called when "Hint" is pressed or H is used (Smart Move Advisor, bonus) */
    public void addHintListener(ActionListener listener) {
        hintButton.addActionListener(listener);
    }

    /**
     * Shows a hint of the Smart Move Advisor (bonus, Exercise 7): the recommended piece gets a
     * blue ring on the flat board and on the 3D table, the pieces that may move show their
     * numbers, and the message line says why. Hint's tooltip lists every part of the points.
     * The next roll or move takes the hint away.
     *
     * @param piece   the recommended piece, one of those that may move
     * @param message the short explanation, e.g. "Hint: move piece 2 - it captures Omar's piece."
     * @param details every part of the points, one line each
     */
    public void showHint(Piece piece, String message, List<String> details) {
        boardView.setAdvised(piece);
        showMessage(message);
        StringBuilder tip = new StringBuilder("<html><b>Why this move</b>");
        for (String line : details) {
            tip.append("<br>").append(line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
        }
        hintButton.setToolTipText(tip.append("</html>").toString());
    }

    /** @return true if Hint can be pressed now (for tests) */
    public boolean isHintEnabled() {
        return hintButton.isEnabled();
    }

    /** @return the text of the message line, without its HTML (for tests) */
    String getMessageText() {
        return messageLabel.getText().replaceAll("<[^>]*>", "").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    /** @return the tooltip of Hint (for tests) */
    String getHintToolTip() {
        return hintButton.getToolTipText();
    }
}
