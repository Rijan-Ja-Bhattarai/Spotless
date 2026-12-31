package spotify.view;

import java.awt.*;
import javax.swing.*;
import spotify.controller.Actions;
import static spotify.view.Theme.*;

final class LoginPanel extends JPanel {
    private final JTextField username = field("Username");
    private final JPasswordField password = styleField(new JPasswordField(), "Password");
    private final JLabel error = label(" ", BODY, Theme.ERROR);
    private final JButton signIn;

    LoginPanel(Actions actions) {
        super(new GridBagLayout());
        setOpaque(false);
        JPanel card = page();
        card.add(label("Spotless", HEAD, MINT), BorderLayout.NORTH);
        JPanel form = panel(new GridLayout(0, 1, 0, SMALL));
        form.add(label("Admin sign in", TITLE, TEXT));
        form.add(caption("Use admin and demo for this local demonstration."));
        form.add(prompt("Username", username));
        form.add(username);
        form.add(prompt("Password", password));
        form.add(password);
        error.getAccessibleContext().setAccessibleName("Login error");
        form.add(error);
        signIn = primary("Sign in", () -> {
            error.setText(" ");
            char[] value = password.getPassword();
            password.setText("");
            actions.signIn(username.getText(), value);
        });
        form.add(signIn);
        card.add(form);
        add(card);
    }

    private JLabel prompt(String name, JTextField field) {
        JLabel label = caption(name);
        label.setLabelFor(field);
        return label;
    }

    JButton defaultButton() {
        return signIn;
    }

    void busy(boolean writing) {
        signIn.setEnabled(!writing);
        username.setEnabled(!writing);
        password.setEnabled(!writing);
    }

    void error(String message) {
        error.setText(message);
        password.requestFocusInWindow();
    }
}
