package spotify.view;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import spotify.controller.Actions;
import spotify.controller.Screen;
import spotify.model.*;
import static spotify.view.Theme.*;

public final class MainFrame extends JFrame implements Screen {
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = panel(cards);
    private Actions actions;
    private AdminPanel admin;
    private LoginPanel login;
    private SongDialog editor;
    private boolean writing;

    public MainFrame() {
        super("Spotless");
        getContentPane().setBackground(CANVAS);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(920, 660));
        setSize(1120, 740);
        setLocationRelativeTo(null);
    }

    @Override public void bind(Actions actions) {
        this.actions = actions;
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) {
                actions.shutdown();
            }
        });
        admin = new AdminPanel(actions, () -> form(null, new SongDraft("", "", "", "", "", "", ""),
                "Add song"), this::edit);
        login = new LoginPanel(actions);
        pages.add(login, "Login");
        pages.add(admin, "Admin");
        getRootPane().setDefaultButton(login.defaultButton());
        add(pages);
    }

    private void edit(Song song) {
        form(song.id(), new SongDraft(song.title(), song.artist(), song.genre(), song.description(),
                song.releaseDate().toString(), String.valueOf(song.durationSeconds()), song.audioPath()), "Edit song");
    }

    private void form(String id, SongDraft draft, String heading) {
        if (writing) return;
        editor = new SongDialog(this, actions, id, draft, heading);
        editor.setVisible(true);
        editor = null;
    }

    @Override public void loginError(String message) {
        login.error(message);
    }

    @Override public void busy(boolean writing) {
        this.writing = writing;
        login.busy(writing);
        admin.busy(writing);
        if (editor != null) editor.busy(writing);
    }

    @Override public void dashboard(Dashboard data) {
        admin.render(data);
        getRootPane().setDefaultButton(null);
        cards.show(pages, "Admin");
    }

    @Override public void saved() {
        if (editor != null) editor.dispose();
    }

    @Override public void error(String message) {
        if (editor != null) editor.error(message);
        else JOptionPane.showMessageDialog(this, label(message, BODY, UIManager.getColor("Label.foreground")),
                "Action failed", JOptionPane.ERROR_MESSAGE);
    }
}
