package View;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.GridLayout;

/**
 * Two small buttons that turn the background music and the short sounds on and off
 * (FR-UI-11, proposed). The same choice is shown on every screen that has these buttons,
 * and it is kept for next time.
 */
public class SoundToggles extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SoundManager sounds;
    private final JButton musicButton = new ThemedButton(" ", false, 13);
    private final JButton soundsButton = new ThemedButton(" ", false, 13);

    public SoundToggles() {
        this(SoundManager.get());
    }

    SoundToggles(SoundManager sounds) {
        super(new GridLayout(1, 2, 8, 0));
        this.sounds = sounds;
        setOpaque(false);
        musicButton.setToolTipText("Turn the background music on or off.");
        soundsButton.setToolTipText("Turn the sounds of the game (moves, answers, captures) on or off.");
        musicButton.addActionListener(e -> {
            sounds.setMusicOn(!sounds.isMusicOn());
            showChoice();
        });
        soundsButton.addActionListener(e -> {
            sounds.setSoundsOn(!sounds.isSoundsOn());
            showChoice();
        });
        // the mouse presses them without giving them the keyboard: Space rolls the dice (FR-UI-13)
        musicButton.setRequestFocusEnabled(false);
        soundsButton.setRequestFocusEnabled(false);
        add(musicButton);
        add(soundsButton);
        setPreferredSize(new Dimension(274, 40));
        setMaximumSize(new Dimension(274, 40));
        showChoice();
    }

    /** Shows the current choice again, e.g. after it was changed on another screen. */
    @Override
    public void addNotify() {
        super.addNotify();
        showChoice();
    }

    private void showChoice() {
        musicButton.setText("Music: " + (sounds.isMusicOn() ? "On" : "Off"));
        soundsButton.setText("Sounds: " + (sounds.isSoundsOn() ? "On" : "Off"));
    }

    /** @return the text of the music button (used by tests) */
    String getMusicText() {
        return musicButton.getText();
    }

    /** @return the text of the sounds button (used by tests) */
    String getSoundsText() {
        return soundsButton.getText();
    }

    /** Presses the music button (used by tests). */
    void pressMusic() {
        musicButton.doClick(0);
    }

    /** Presses the sounds button (used by tests). */
    void pressSounds() {
        soundsButton.doClick(0);
    }
}
