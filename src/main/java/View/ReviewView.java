package View;

import Model.Mistake;
import Model.MistakeFile;
import Model.MistakeReview;
import Model.Question;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * "Review Your Mistakes" (bonus, FR-Q-10 proposed): the questions a player answered wrong,
 * one after the other. The old wrong answer is marked, and the player tries again; then the
 * right answer and its explanation are shown.
 * <p>
 * The view only shows the {@link MistakeReview} the controller gives it and tells the
 * controller what was pressed. The screen is drawn by the theme in use (FR-UI-09).
 */
public class ReviewView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    private static final String QUESTION = "QUESTION";
    private static final String MESSAGE = "MESSAGE";

    private final JComboBox<String> playerBox = ThemedInputs.style(new JComboBox<>());
    private final JLabel progressLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, false, SwingConstants.RIGHT);
    private final LevelStrip strip = new LevelStrip();
    private final WrappedText questionText = new WrappedText(Font.BOLD, 18, false);
    private final List<AnswerButton> answers = new ArrayList<>();
    private final WrappedText resultText = new WrappedText(Font.BOLD, 16, false);
    private final WrappedText whyText = new WrappedText(Font.PLAIN, 15, true);
    private final CupPanel cup = new CupPanel();
    private final JLabel messageLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 18, true, SwingConstants.CENTER);
    private final CardLayout cards = new CardLayout();
    private final JPanel centre = new JPanel(cards);
    private final JPanel questionPanel = new QuestionPanel();
    private final JButton backButton = new ThemedButton("Back", false, 17);
    private final JButton showButton = new ThemedButton("Show Answer", false, 17);
    private final JButton nextButton = new ThemedButton("Next", true, 17);

    /** True while the controller fills the list of players: that is not a choice. */
    private boolean filling;
    private transient IntConsumer answerListener = option -> { };

    public ReviewView() {
        super(new BorderLayout(0, 10), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(16, 30, 12, 30));
        add(createTop(), BorderLayout.NORTH);
        centre.setOpaque(false);
        centre.add(createQuestionCard(), QUESTION);
        centre.add(createMessageCard(), MESSAGE);
        add(centre, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {backButton, showButton, nextButton}) {
            button.setPreferredSize(new Dimension(190, 46));
            buttons.add(button);
        }
        add(buttons, BorderLayout.SOUTH);
        showMessage("No mistakes to review.", false);
    }

    private JPanel createTop() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        left.setOpaque(false);
        playerBox.setToolTipText("Whose mistakes to review");
        left.add(playerBox);
        // Both sides are equally wide, so the title is in the middle of the screen.
        left.setPreferredSize(new Dimension(230, 46));
        progressLabel.setPreferredSize(new Dimension(230, 46));
        progressLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(left, BorderLayout.WEST);
        top.add(new ThemedLabel("Review Your Mistakes", ThemedLabel.Role.TITLE, 32, false, SwingConstants.CENTER),
                BorderLayout.CENTER);
        top.add(progressLabel, BorderLayout.EAST);
        return top;
    }

    private JPanel createQuestionCard() {
        questionPanel.setOpaque(false);
        questionPanel.add(strip);
        questionPanel.add(questionText);
        for (int i = 0; i < Question.OPTION_COUNT; i++) {
            int index = i;
            AnswerButton button = new AnswerButton(i);
            button.addActionListener(e -> answerListener.accept(index));
            answers.add(button);
            questionPanel.add(button);
        }
        ChoiceKeys.letters(questionPanel, answers);     // A to D, as in the question window
        questionPanel.add(resultText);
        questionPanel.add(whyText);
        ThemedPanel card = new ThemedPanel(new BorderLayout(), Kind.CARD);
        // Less than other cards: the longest question needs the room for its explanation.
        card.setBorder(BorderFactory.createEmptyBorder(20, 34, 22, 34));
        card.add(questionPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createMessageCard() {
        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 10), Kind.CARD);
        cup.setPreferredSize(new Dimension(200, 260));
        card.add(cup, BorderLayout.NORTH);
        card.add(messageLabel, BorderLayout.CENTER);
        return card;
    }

    /**
     * Fills the list of players.
     *
     * @param names   the players with mistakes, the one to show first
     */
    public void setPlayers(List<String> names) {
        filling = true;
        playerBox.removeAllItems();
        names.forEach(playerBox::addItem);
        playerBox.setVisible(!names.isEmpty());
        ThemedInputs.apply(playerBox, ThemeManager.get().current()); // as wide as the longest name
        filling = false;
    }

    /** Shows the question the review is at, or that every mistake is fixed. */
    public void showReview(MistakeReview review) {
        if (review.isDone()) {
            showMessage("All fixed! There are no mistakes left here.", true);
            if (review.getTotal() > 0) {
                progressLabel.setText(review.getTotal() + " of " + review.getTotal() + " fixed");
            }
            return;
        }
        Mistake mistake = review.current();
        Question question = mistake.question();
        MistakeReview.State state = review.getState();
        boolean choosing = state == MistakeReview.State.CHOOSING;
        progressLabel.setText(review.getFixed() + " of " + review.getTotal() + " fixed");
        strip.show(mistake);
        questionText.setText(question.getText());
        for (int i = 0; i < answers.size(); i++) {
            boolean right = !choosing && i == question.getCorrectIndex();
            boolean old = i == mistake.chosenIndex();
            boolean wrongNow = i == review.getChosen() && !question.isCorrect(i);
            answers.get(i).show(question.getOptions().get(i),
                    right ? AnswerButton.Mark.RIGHT : old || wrongNow ? AnswerButton.Mark.WRONG : AnswerButton.Mark.NONE,
                    right ? "Right answer" : wrongNow ? "Your answer now" : old ? "Your answer in the game" : "",
                    review.canChoose(i));
        }
        resultText.setText(switch (state) {
            case CHOOSING -> "Try again: which answer is right?";
            case FIXED -> "Right! You fixed this mistake.";
            case WRONG_AGAIN -> "Not yet. The right answer is " + letterOf(question) + ". This question will come back.";
            case SHOWN -> "The right answer is " + letterOf(question) + ". This question will come back.";
        });
        whyText.setText(choosing || !question.hasExplanation() ? "" : "Why: " + question.getExplanation());
        showButton.setVisible(true);
        nextButton.setVisible(true);
        showButton.setEnabled(choosing);
        nextButton.setText(choosing ? "Skip" : "Next");
        cards.show(centre, QUESTION);
        questionPanel.doLayout();
        repaint();
    }

    private static String letterOf(Question question) {
        return MistakeFile.letter(question.getCorrectIndex());
    }

    /**
     * Shows a message instead of a question.
     *
     * @param withCup true for the cup of a player who fixed every mistake
     */
    public void showMessage(String message, boolean withCup) {
        // HTML, so that a long message continues on the next line.
        messageLabel.setText("<html><div style='text-align:center'>" + message + "</div></html>");
        messageLabel.setVerticalAlignment(withCup ? SwingConstants.TOP : SwingConstants.CENTER);
        cup.setVisible(withCup);
        progressLabel.setText(" ");
        showButton.setVisible(false);
        nextButton.setVisible(false);
        cards.show(centre, MESSAGE);
    }

    /** @param listener called with the option the player chose, 0 to 3 */
    public void setAnswerListener(IntConsumer listener) {
        answerListener = listener;
    }

    /** @param listener called with the player chosen in the list */
    public void addPlayerListener(Consumer<String> listener) {
        playerBox.addActionListener(e -> {
            if (!filling && playerBox.getSelectedItem() != null) {
                listener.accept((String) playerBox.getSelectedItem());
            }
        });
    }

    /** @param listener called when "Show Answer" is pressed */
    public void addShowListener(ActionListener listener) {
        showButton.addActionListener(listener);
    }

    /** @param listener called when "Next" or "Skip" is pressed */
    public void addNextListener(ActionListener listener) {
        nextButton.addActionListener(listener);
    }

    /** @param listener called when "Back" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    // ------------------------------------------------------------------ for the tests

    AnswerButton getAnswer(int index) {
        return answers.get(index);
    }

    /** @return the room left under the question in the present size; less than 0 if it is cut off */
    int spareHeight() {
        return questionPanel.getHeight() - ((QuestionPanel) questionPanel).heightFor(questionPanel.getWidth());
    }

    /** @return the line under the options, e.g. "Right! You fixed this mistake." */
    public String getResultText() {
        return resultText.getText();
    }

    /** @return the explanation shown now, or an empty text */
    public String getWhyText() {
        return whyText.getText();
    }

    /** @return the question shown now */
    public String getQuestionText() {
        return questionText.getText();
    }

    /** @return the message shown instead of a question */
    public String getMessage() {
        return messageLabel.getText();
    }

    /** @return e.g. "1 of 3 fixed" */
    public String getProgress() {
        return progressLabel.getText();
    }

    /** @return the names in the list of players */
    public List<String> getPlayers() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < playerBox.getItemCount(); i++) {
            names.add(playerBox.getItemAt(i));
        }
        return names;
    }

    /** Chooses a player in the list. */
    public void choosePlayer(String name) {
        playerBox.setSelectedItem(name);
    }

    /** Presses an option, 0 to 3. */
    public void pressAnswer(int index) {
        answers.get(index).doClick(0);
    }

    /** Presses "Show Answer". */
    public void pressShow() {
        showButton.doClick(0);
    }

    /** Presses "Next" or "Skip". */
    public void pressNext() {
        nextButton.doClick(0);
    }

    /** Presses "Back". */
    public void pressBack() {
        backButton.doClick(0);
    }

    // ------------------------------------------------------------------ parts of the screen

    /** Puts its parts under each other, each as high as its text needs in this width. */
    private static final class QuestionPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        QuestionPanel() {
            super(null);
        }

        private static int heightOf(Component part, int width) {
            if (part instanceof WrappedText text) {
                return text.heightFor(width);
            }
            return part instanceof AnswerButton answer ? answer.heightFor(width) : part.getPreferredSize().height;
        }

        /** The options stand close together; there is more room around them. */
        private int gapBefore(int index) {
            if (index == 0) {
                return 0;
            }
            return getComponent(index) instanceof AnswerButton && getComponent(index - 1) instanceof AnswerButton
                    ? 6 : 11;
        }

        int heightFor(int width) {
            int height = 0;
            for (int i = 0; i < getComponentCount(); i++) {
                height += gapBefore(i) + heightOf(getComponent(i), width);
            }
            return height;
        }

        @Override
        public void doLayout() {
            int y = 0;
            for (int i = 0; i < getComponentCount(); i++) {
                int height = heightOf(getComponent(i), getWidth());
                y += gapBefore(i);
                getComponent(i).setBounds(0, y, getWidth(), height);
                y += height;
            }
        }
    }

    /** The coloured line above a question: the player and the level (as in the question window). */
    private static final class LevelStrip extends JComponent {
        private static final long serialVersionUID = 1L;
        private transient Mistake mistake;

        LevelStrip() {
            setPreferredSize(new Dimension(100, 34));
        }

        void show(Mistake mistake) {
            this.mistake = mistake;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (mistake == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Theme theme = ThemeManager.get().current();
            g.setColor(theme.questionColor(mistake.question().getLevel()));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g.setColor(QuestionDialog.readableOn(g.getColor()));
            FontMetrics metrics = g.getFontMetrics(theme.titleFont(19));
            g.setFont(metrics.getFont());
            g.drawString(mistake.playerName() + " - " + mistake.question().getLevel().getDisplayName() + " question",
                    14, (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    /** The cup for a player who fixed every mistake. */
    private static final class CupPanel extends JComponent {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(190, getHeight() - 20);
            PodiumPanel.paintCup(g, (getWidth() - size) / 2.0, getHeight() - size, size);
            g.dispose();
        }
    }
}
