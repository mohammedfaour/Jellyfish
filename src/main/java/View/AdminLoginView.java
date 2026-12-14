package View;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;

/**
 * The administrator login screen shown before the Question Manager (SRS FR-A-01, FR-A-02,
 * FR-A-04, FR-A-13, FR-UI-06). It has three forms:
 * <ul>
 *   <li><b>Login</b>: one password field.</li>
 *   <li><b>First password</b>: shown while no administrator password was ever set; the new
 *       password is typed twice.</li>
 *   <li><b>Locked</b>: shown when the saved credentials are missing or damaged; it only
 *       explains why the Question Manager cannot open.</li>
 * </ul>
 * Password fields never show the typed characters (FR-A-04), and Enter in a field does the
 * same as its button. The view only shows things and reports clicks; the rules are in
 * {@code Model.AdminAuth} and the decisions in {@code Controller.AdminLoginController}.
 * Components have names, so tests can find them. The screen is drawn by the theme in use
 * (FR-UI-09).
 */
public class AdminLoginView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /** Name of the login form. */
    public static final String LOGIN = "LOGIN";
    /** Name of the first-password form. */
    public static final String SETUP = "SETUP";
    /** Name of the locked form. */
    public static final String LOCKED = "LOCKED";

    private static final Color ERROR = new Color(190, 30, 30);
    private static final Color INFO = new Color(30, 110, 50);
    private static final Font TEXT = new Font("Arial", Font.PLAIN, 16);

    private final JLabel title = new ThemedLabel(" ", ThemedLabel.Role.TITLE, 32, false,
            SwingConstants.CENTER);
    private final CardLayout cards = new CardLayout();
    private final JPanel forms = new JPanel(cards);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = new ThemedButton("Log In", true, 17);
    private final JPasswordField newPasswordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final JButton saveButton = new ThemedButton("Save Password", true, 17);
    private final JLabel lockedText = new ThemedLabel(" ", ThemedLabel.Role.BODY, 16, true,
            SwingConstants.CENTER);
    private final JLabel messageLabel = new ThemedLabel(" ", ThemedLabel.Role.STATUS, 15, true,
            SwingConstants.CENTER);
    private final JButton menuButton = new ThemedButton("Back to Menu", false, 17);
    private String shownForm = LOGIN;

    public AdminLoginView() {
        super(new BorderLayout(0, 16), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(40, 40, 30, 40));

        add(title, BorderLayout.NORTH);

        forms.setOpaque(false);
        forms.add(loginForm(), LOGIN);
        forms.add(setupForm(), SETUP);
        forms.add(lockedForm(), LOCKED);
        messageLabel.setName("message");
        // The form and its message sit on a card in the middle of the screen.
        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 10), ThemedPanel.Kind.CARD);
        card.add(forms, BorderLayout.CENTER);
        card.add(messageLabel, BorderLayout.SOUTH);
        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        middle.add(card);
        add(middle, BorderLayout.CENTER);

        menuButton.setName("back");
        menuButton.setPreferredSize(new Dimension(200, 50));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setOpaque(false);
        buttons.add(menuButton);
        add(buttons, BorderLayout.SOUTH);

        showLogin();
    }

    private JPanel loginForm() {
        passwordField.setName("password");
        loginButton.setName("login");
        JPanel form = form(LOGIN);
        GridBagConstraints c = constraints();
        form.add(text("Only the administrator can view and change the questions."), wide(c, 0));
        form.add(label("Password:"), at(c, 0, 1));
        form.add(field(passwordField), at(c, 1, 1));
        form.add(button(loginButton), wide(c, 2));
        return form;
    }

    private JPanel setupForm() {
        newPasswordField.setName("newPassword");
        confirmField.setName("confirmPassword");
        saveButton.setName("savePassword");
        JPanel form = form(SETUP);
        GridBagConstraints c = constraints();
        form.add(text("No administrator password is set yet. Choose one with at least 8 characters."),
                wide(c, 0));
        form.add(label("New password:"), at(c, 0, 1));
        form.add(field(newPasswordField), at(c, 1, 1));
        form.add(label("Type it again:"), at(c, 0, 2));
        form.add(field(confirmField), at(c, 1, 2));
        form.add(button(saveButton), wide(c, 3));
        return form;
    }

    private JPanel lockedForm() {
        lockedText.setName("lockedText");
        JPanel form = form(LOCKED);
        form.add(lockedText, wide(constraints(), 0));
        return form;
    }

    // ------------------------------------------------------------------ what the controller uses

    /** Shows the login form with an empty password field. */
    public void showLogin() {
        show(LOGIN, "Administrator Login");
        passwordField.requestFocusInWindow();
    }

    /** Shows the form for setting the first administrator password (FR-A-02). */
    public void showSetup() {
        show(SETUP, "Set the Administrator Password");
        newPasswordField.requestFocusInWindow();
    }

    /**
     * Shows that the Question Manager cannot open (FR-A-13).
     *
     * @param explanation why, in words the user understands
     */
    public void showLocked(String explanation) {
        show(LOCKED, "Question Management Locked");
        lockedText.setText("<html><div style='text-align:center;width:520px'>"
                + escape(explanation) + "</div></html>");
    }

    /**
     * Shows a line under the form.
     *
     * @param message the text; a blank text hides the line
     * @param error   true for a problem (red), false for information (green)
     */
    public void showMessage(String message, boolean error) {
        messageLabel.setForeground(error ? ERROR : INFO);
        messageLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    /** Turns the login field and button on or off (off while login is blocked, FR-A-04). */
    public void setLoginEnabled(boolean enabled) {
        passwordField.setEnabled(enabled);
        loginButton.setEnabled(enabled);
    }

    /** @return true if the login field and button are on */
    public boolean isLoginEnabled() {
        return loginButton.isEnabled();
    }

    /** @return the typed password; the caller clears the array after use */
    public char[] getPassword() {
        return passwordField.getPassword();
    }

    /** @return the new password of the first-password form */
    public char[] getNewPassword() {
        return newPasswordField.getPassword();
    }

    /** @return the new password typed again */
    public char[] getConfirmation() {
        return confirmField.getPassword();
    }

    /** Empties every password field, so no typed password stays on the screen. */
    public void clearPasswords() {
        passwordField.setText("");
        newPasswordField.setText("");
        confirmField.setText("");
    }

    /** @return {@link #LOGIN}, {@link #SETUP} or {@link #LOCKED} */
    public String getShownForm() {
        return shownForm;
    }

    /** @return the line under the form, or a blank text */
    public String getMessage() {
        return messageLabel.getText();
    }

    /** "Log In" and Enter in the password field. */
    public void addLoginListener(ActionListener listener) {
        loginButton.addActionListener(listener);
        passwordField.addActionListener(listener);
    }

    /** "Save Password" and Enter in the second field of the first-password form. */
    public void addSaveListener(ActionListener listener) {
        saveButton.addActionListener(listener);
        confirmField.addActionListener(listener);
    }

    /** "Back to Menu". */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }

    // ------------------------------------------------------------------ helpers

    private void show(String form, String heading) {
        shownForm = form;
        cards.show(forms, form);
        title.setText(heading);
        clearPasswords();
        setLoginEnabled(true);
        showMessage(" ", false);
    }

    private static JPanel form(String name) {
        JPanel form = new JPanel(new GridBagLayout());
        form.setName(name);
        form.setOpaque(false);
        return form;
    }

    private static GridBagConstraints constraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        return c;
    }

    private static GridBagConstraints at(GridBagConstraints c, int x, int y) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = 1;
        c.anchor = x == 0 ? GridBagConstraints.LINE_END : GridBagConstraints.LINE_START;
        return (GridBagConstraints) c.clone();
    }

    private static GridBagConstraints wide(GridBagConstraints c, int y) {
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        return (GridBagConstraints) c.clone();
    }

    private static JLabel text(String value) {
        return new ThemedLabel(value, ThemedLabel.Role.BODY, 16, true, SwingConstants.CENTER);
    }

    private static JLabel label(String value) {
        return new ThemedLabel(value, ThemedLabel.Role.STRONG, 16, true, SwingConstants.LEFT);
    }

    private static JPasswordField field(JPasswordField field) {
        field.setFont(TEXT);
        return field;
    }

    private static JButton button(JButton button) {
        button.setPreferredSize(new Dimension(200, 50));
        return button;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
