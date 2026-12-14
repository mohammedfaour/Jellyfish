package View;

import javax.swing.ButtonModel;

/** How a button looks right now, so a theme can draw it (FR-UI-09). */
public enum ButtonState {
    NORMAL,
    /** The mouse is over the button. */
    HOVER,
    /** The button is being pressed. */
    PRESSED,
    /** The button cannot be pressed now. */
    DISABLED;

    /** @return the state of a Swing button model */
    public static ButtonState of(ButtonModel model) {
        if (!model.isEnabled()) {
            return DISABLED;
        }
        if (model.isArmed() && model.isPressed()) {
            return PRESSED;
        }
        return model.isRollover() ? HOVER : NORMAL;
    }
}
