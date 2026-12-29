package View;

import Model.PieceCharacter;
import Model.PlayerColor;
import Model.TokenShop.Offer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * One character in the token shop (bonus, FR-T-02 proposed): its picture, its name, its price
 * and a button that buys it or puts it on the player's pieces. The character in use has a
 * frame in the theme's accent colour.
 */
class CharacterCard extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int BUTTON_HEIGHT = 40;
    private static final int COIN = 17;

    private final PieceCharacter character;
    private final PlayerColor colour;
    private final JButton button = new ThemedButton(" ", true, 15);
    private Offer offer = Offer.TOO_EXPENSIVE;

    /** @param colour the player's colour that the picture is shown in */
    CharacterCard(PieceCharacter character, PlayerColor colour) {
        super(new BorderLayout());
        this.character = character;
        this.colour = colour;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.setPreferredSize(new Dimension(120, BUTTON_HEIGHT));
        add(button, BorderLayout.SOUTH);
    }

    PieceCharacter getCharacter() {
        return character;
    }

    JButton getButton() {
        return button;
    }

    /**
     * @param offer   what the player can do with the character
     * @param missing how many tokens the player still needs
     */
    void show(Offer offer, int missing) {
        this.offer = offer;
        String name = character.getDisplayName();
        button.setText(switch (offer) {
            case IN_USE -> "In use";
            case OWNED -> "Use";
            case CAN_BUY -> "Buy";
            case TOO_EXPENSIVE -> missing + " more needed";
        });
        button.setEnabled(offer == Offer.OWNED || offer == Offer.CAN_BUY);
        button.getAccessibleContext().setAccessibleName(name + ": " + button.getText());
        button.setToolTipText(switch (offer) {
            case IN_USE -> "Your pieces look like this now";
            case OWNED -> "Put the " + name + " on your pieces";
            case CAN_BUY -> "Buy the " + name + " for " + character.getPrice() + " tokens";
            case TOO_EXPENSIVE -> "Finish more games to get " + missing + " more tokens";
        });
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        boolean inUse = offer == Offer.IN_USE;
        RoundRectangle2D shape = new RoundRectangle2D.Double(2, 2, getWidth() - 5, getHeight() - 5, 16, 16);
        g.setColor(theme.fieldBackground());
        g.fill(shape);
        g.setColor(inUse ? theme.accent() : theme.fieldBorder());
        g.setStroke(new BasicStroke(inUse ? 4f : 1.5f));
        g.draw(shape);

        g.setFont(theme.bodyFont(Font.BOLD, 17));
        FontMetrics bold = g.getFontMetrics();
        g.setFont(theme.bodyFont(Font.PLAIN, 14));
        FontMetrics plain = g.getFontMetrics();
        int bottom = button.getY() - 6;
        int size = bottom - 10 - bold.getHeight() - plain.getHeight() - 4;
        CharacterArt.piece(g, theme, character, colour,
                new Rectangle((getWidth() - size) / 2, 10, size, size), false);

        g.setColor(theme.panelText());
        g.setFont(bold.getFont());
        String name = character.getDisplayName();
        g.drawString(name, (getWidth() - bold.stringWidth(name)) / 2,
                bottom - plain.getHeight() - bold.getDescent());
        g.setFont(plain.getFont());
        int baseline = bottom - plain.getDescent();
        if (offer == Offer.IN_USE || offer == Offer.OWNED) {
            String text = character == PieceCharacter.PAWN ? "Free" : "Yours";
            g.drawString(text, (getWidth() - plain.stringWidth(text)) / 2, baseline);
        } else {
            String price = String.valueOf(character.getPrice());
            int left = (getWidth() - COIN - 5 - plain.stringWidth(price)) / 2;
            new TokenIcon(COIN).paintIcon(this, g, left, bottom - (plain.getHeight() + COIN) / 2);
            g.drawString(price, left + COIN + 5, baseline);
        }
        g.dispose();
    }
}
