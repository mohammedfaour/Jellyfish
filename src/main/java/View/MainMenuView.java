package View;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Main menu screen (FR-UI-01): New Game, How to Play (bonus), Game History, Player
 * Statistics (bonus), Token Shop (bonus), Question Manager and Exit.
 * The menu is a card in the middle of the screen, drawn by the theme in use (FR-UI-09).
 * <p>
 * The view only displays the buttons. What each button does is decided by the
 * controller, which registers a listener through the {@code add...Listener} methods.
 */
public class MainMenuView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    private final JButton newGameButton = createButton("New Game", true);
    private final JButton tutorialButton = createButton("How to Play", false);
    private final JButton historyButton = createButton("Game History", false);
    private final JButton statisticsButton = createButton("Player Statistics", false);
    private final JButton shopButton = createButton("Token Shop", false);
    private final JButton questionsButton = createButton("Question Manager", false);
    private final JButton exitButton = createButton("Exit", false);

    public MainMenuView() {
        super(new GridBagLayout(), Kind.SCREEN); // GridBagLayout keeps the card centred

        // One column in which every row keeps its own height, so all the buttons fit the window.
        ThemedPanel card = new ThemedPanel(new GridBagLayout(), Kind.CARD);

        ThemedLabel title = new ThemedLabel("Jellyfish Ludo", ThemedLabel.Role.TITLE, 40, true,
                SwingConstants.CENTER);
        ThemedLabel subtitle = new ThemedLabel("Educational Ludo for Software Engineering and QA",
                ThemedLabel.Role.BODY, 16, true, SwingConstants.CENTER);
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        addRow(card, title);
        addRow(card, subtitle);
        newGameButton.setToolTipText("Choose a theme, the players and the level, then play.");
        tutorialButton.setToolTipText("A short picture guide to the rules of the game.");
        historyButton.setToolTipText("See the results of the finished games.");
        statisticsButton.setToolTipText("The podium, the wins and the badges of every player.");
        shopButton.setToolTipText("Change the tokens of finished games for new pieces.");
        questionsButton.setToolTipText("Add, edit and delete questions (the administrator password is needed).");
        exitButton.setToolTipText("Close the game.");
        addRow(card, newGameButton);
        addRow(card, tutorialButton);
        addRow(card, historyButton);
        addRow(card, sideBySide(statisticsButton, shopButton));
        addRow(card, questionsButton);
        addRow(card, exitButton);
        addRow(card, new SoundToggles()); // music and sounds on or off (FR-UI-11, proposed)
        // The music's licence (CC-BY 3.0) asks for its author to be named.
        addRow(card, new ThemedLabel("Music: \"Pleasant Creek\" by Matthew Pablo (CC-BY 3.0)",
                ThemedLabel.Role.BODY, 12, true, SwingConstants.CENTER));
        add(card);
    }

    private static void addRow(ThemedPanel card, Component row) {
        GridBagConstraints place = new GridBagConstraints();
        place.gridx = 0;
        place.fill = GridBagConstraints.HORIZONTAL;
        place.insets = new Insets(5, 0, 5, 0);
        card.add(row, place);
    }

    /** Two buttons in one row: there is no room in the window for one more row. */
    private static JPanel sideBySide(JButton wide, JButton narrow) {
        wide.setPreferredSize(new Dimension(190, 54));
        narrow.setPreferredSize(new Dimension(140, 54));
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(wide, BorderLayout.CENTER);
        row.add(narrow, BorderLayout.EAST);
        return row;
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

    /** @param listener called when "How to Play" is pressed */
    public void addTutorialListener(ActionListener listener) {
        tutorialButton.addActionListener(listener);
    }

    /** @param listener called when "Game History" is pressed */
    public void addHistoryListener(ActionListener listener) {
        historyButton.addActionListener(listener);
    }

    /** @param listener called when "Player Statistics" is pressed */
    public void addStatisticsListener(ActionListener listener) {
        statisticsButton.addActionListener(listener);
    }

    /** @param listener called when "Token Shop" is pressed */
    public void addShopListener(ActionListener listener) {
        shopButton.addActionListener(listener);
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
