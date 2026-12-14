package View;

import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * Main menu screen (FR-UI-01): New Game, Game History, Question Manager and Exit.
 * The menu is a card in the middle of the screen, drawn by the theme in use (FR-UI-09).
 * <p>
 * The view only displays the buttons. What each button does is decided by the
 * controller, which registers a listener through the {@code add...Listener} methods.
 */
public class MainMenuView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    private final JButton newGameButton = createButton("New Game", true);
    private final JButton historyButton = createButton("Game History", false);
    private final JButton questionsButton = createButton("Question Manager", false);
    private final JButton exitButton = createButton("Exit", false);

    public MainMenuView() {
        super(new GridBagLayout(), Kind.SCREEN); // GridBagLayout keeps the card centred

        ThemedPanel card = new ThemedPanel(new GridLayout(0, 1, 0, 12), Kind.CARD);

        ThemedLabel title = new ThemedLabel("Jellyfish Ludo", ThemedLabel.Role.TITLE, 40, true,
                SwingConstants.CENTER);
        ThemedLabel subtitle = new ThemedLabel("Educational Ludo for Software Engineering and QA",
                ThemedLabel.Role.BODY, 16, true, SwingConstants.CENTER);
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        card.add(title);
        card.add(subtitle);
        card.add(newGameButton);
        card.add(historyButton);
        card.add(questionsButton);
        card.add(exitButton);
        add(card);
    }

    private static JButton createButton(String text, boolean primary) {
        ThemedButton button = new ThemedButton(text, primary, 18);
        button.setPreferredSize(new Dimension(320, 54));
        return button;
    }

    /** @param listener called when "New Game" is pressed */
    public void addNewGameListener(ActionListener listener) {
        newGameButton.addActionListener(listener);
    }

    /** @param listener called when "Game History" is pressed */
    public void addHistoryListener(ActionListener listener) {
        historyButton.addActionListener(listener);
    }

    /** @param listener called when "Question Manager" is pressed */
    public void addQuestionsListener(ActionListener listener) {
        questionsButton.addActionListener(listener);
    }

    /** @param listener called when "Exit" is pressed */
    public void addExitListener(ActionListener listener) {
        exitButton.addActionListener(listener);
    }
}
