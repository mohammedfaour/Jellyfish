package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Explains the board symbols to the players (FR-UI-07): what each special square
 * looks like and what it does.
 */
public class LegendPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public LegendPanel() {
        setLayout(new GridLayout(0, 1, 0, 4));
        setOpaque(false);
        setBorder(BorderFactory.createTitledBorder("Legend"));

        // Red is used as the example colour; every colour has the same squares.
        add(entry(BoardColors.strong(PlayerColor.RED), "#", "Start - pieces enter here (safe)"));
        add(entry(BoardColors.PROTECTION, "\u2605", "Protection - piece can't be captured"));
        add(entry(BoardColors.light(PlayerColor.RED), "\u2191", "Arrow - turn into your home path"));
        add(entry(BoardColors.light(PlayerColor.RED), "", "Home path - only your colour (safe)"));
        add(entry(BoardColors.light(PlayerColor.RED), "\u2302", "Finish - the piece is done"));
        add(entry(BoardColors.question(QuestionLevel.EASY), "?", "Easy question - 1 step"));
        add(entry(BoardColors.question(QuestionLevel.MEDIUM), "?", "Medium question - 2 steps"));
        add(entry(BoardColors.question(QuestionLevel.HARD), "?", "Hard question - 3 steps"));
        add(entry(BoardColors.SURPRISE, "!", "Surprise (safe)"));
        add(entry(Color.WHITE, "\u25A3", "Double Block - can't be passed"));
    }

    private static JPanel entry(Color background, String symbol, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);

        JLabel square = new JLabel(symbol, JLabel.CENTER);
        square.setOpaque(true);
        square.setBackground(background);
        square.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        square.setBorder(BorderFactory.createLineBorder(BoardColors.GRID_LINE));
        square.setPreferredSize(new Dimension(24, 24));

        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 13));

        row.add(square);
        row.add(label);
        return row;
    }
}
