package View;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

/**
 * Main menu screen (FR-UI-01): New Game, Game History, Question Manager, Theme (FR-UI-09)
 * and Exit.
 * <p>
 * The view only displays the buttons. What each button does is decided by the
 * controller, which registers a listener through the {@code add...Listener} methods.
 */
public class MainMenuView extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(245, 247, 250);

    private final JButton newGameButton = createButton("New Game");
    private final JButton historyButton = createButton("Game History");
    private final JButton questionsButton = createButton("Question Manager");
    private final JButton themeButton = createButton("Theme");
    private final JButton exitButton = createButton("Exit");

    public MainMenuView() {
        setLayout(new GridBagLayout()); // keeps the menu centred in the window
        setBackground(BACKGROUND);

        JPanel content = new JPanel(new GridLayout(0, 1, 0, 12));
        content.setOpaque(false);

        JLabel title = new JLabel("Ludo - Jellyfish", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 36));

        JLabel subtitle = new JLabel("Educational Ludo for Software Engineering and QA",
                SwingConstants.CENTER);
        subtitle.setFont(new Font("Arial", Font.PLAIN, 16));
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        content.add(title);
        content.add(subtitle);
        content.add(newGameButton);
        content.add(historyButton);
        content.add(questionsButton);
        content.add(themeButton);
        content.add(exitButton);
        add(content);
    }

    private static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 18));
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(280, 48));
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

    /** @param listener called when "Theme" is pressed (FR-UI-09) */
    public void addThemeListener(ActionListener listener) {
        themeButton.addActionListener(listener);
    }

    /** @param listener called when "Exit" is pressed */
    public void addExitListener(ActionListener listener) {
        exitButton.addActionListener(listener);
    }
}
