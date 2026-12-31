package spotify.view;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import spotify.controller.Actions;
import spotify.model.SongDraft;
import static spotify.view.Theme.*;

final class SongDialog extends JDialog {
    private final JTextField title = field("Title");
    private final JTextField artist = field("Artist");
    private final JTextField genre = field("Genre");
    private final JTextField date = field("Release date");
    private final JTextField seconds = field("Duration in seconds");
    private final JTextArea description = new JTextArea(3, 24);
    private final JTextArea error = new JTextArea(2, 34);
    private final JButton save;
    private final JButton cancel = button("Cancel", this::dispose);

    SongDialog(JFrame owner, Actions actions, String id, SongDraft draft, String heading) {
        super(owner, heading, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = page();
        root.setBackground(CANVAS);
        root.setOpaque(true);
        root.add(label(heading, HEAD, TEXT), BorderLayout.NORTH);
        JPanel form = panel(new GridBagLayout());
        title.setText(draft.title());
        artist.setText(draft.artist());
        genre.setText(draft.genre());
        date.setText(draft.releaseDate());
        seconds.setText(draft.durationSeconds());
        description.setText(draft.description());
        description.getAccessibleContext().setAccessibleName("Description");
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setBackground(PANEL);
        description.setCaretColor(MINT);
        description.setForeground(TEXT);
        description.setFont(BODY);
        description.setBorder(pad(SMALL));
        input(form, "Title", title);
        input(form, "Artist", artist);
        input(form, "Genre", genre);
        input(form, "Release (YYYY-MM-DD)", date);
        input(form, "Duration (seconds)", seconds);
        input(form, "Description (optional)", scroll(description));
        root.add(form);
        save = primary("Save", () -> actions.save(id, new SongDraft(title.getText(), artist.getText(),
                genre.getText(), description.getText(), date.getText(), seconds.getText(), draft.audioPath())));
        error.setFont(BODY);
        error.getAccessibleContext().setAccessibleName("Validation error");
        error.setForeground(Theme.ERROR);
        error.setOpaque(false);
        error.setEditable(false);
        error.setLineWrap(true);
        error.setWrapStyleWord(true);
        JPanel bottom = box();
        bottom.add(error);
        bottom.add(row(cancel, save), BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(e -> cancel.doClick(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }

    private void input(JPanel panel, String name, JComponent control) {
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, SMALL, GAP);
        JLabel text = caption(name);
        text.setLabelFor(control);
        panel.add(text, c);
        c.gridwidth = GridBagConstraints.REMAINDER;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets.right = 0;
        panel.add(control, c);
    }

    void busy(boolean writing) {
        save.setEnabled(!writing);
        cancel.setEnabled(!writing);
        setDefaultCloseOperation(writing ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
    }

    void error(String message) {
        error.setText(message);
        String key = message.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("title")) title.requestFocusInWindow();
        else if (key.contains("artist")) artist.requestFocusInWindow();
        else if (key.contains("genre")) genre.requestFocusInWindow();
        else if (key.contains("date") || key.contains("release")) date.requestFocusInWindow();
        else if (key.contains("duration") || key.contains("second")) seconds.requestFocusInWindow();
    }
}
