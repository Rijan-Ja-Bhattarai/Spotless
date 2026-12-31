package spotify.view;

import java.awt.*;
import javax.swing.*;
import spotify.controller.Actions;
import spotify.model.*;
import static spotify.view.Theme.*;

final class AdminPanel extends JPanel {
    private final Statistics stats = new Statistics();
    private final JLabel recent = caption("");
    private final JButton add;
    private final SongTable table;

    AdminPanel(Actions actions, Runnable create, java.util.function.Consumer<Song> edit) {
        super(new BorderLayout(GAP, GAP));
        setOpaque(false);
        setBorder(pad(PAD));
        JPanel header = box();
        add = primary("Add song", create);
        header.add(line(label("Admin dashboard", HEAD, TEXT), add), BorderLayout.NORTH);
        header.add(stats);
        header.add(recent, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        table = new SongTable("All songs", "Your catalogue is empty. Add a song to begin.");
        table.action("Edit", edit);
        table.action("Delete", song -> confirm(actions, song));
        add(table);
    }

    private void confirm(Actions actions, Song song) {
        Object[] options = {"Cancel", "Delete"};
        JLabel question = label("Delete “" + song.title() + "” by " + song.artist() + "?", BODY,
                UIManager.getColor("Label.foreground"));
        int result = JOptionPane.showOptionDialog(this, question,
                "Delete song", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (result == 1) actions.delete(song.id());
    }

    void render(Dashboard data) {
        stats.showData(data);
        StringBuilder names = new StringBuilder("Recently added");
        for (Song song : data.recent()) names.append("   ·   ").append(song.title());
        recent.setText(names.toString());
        table.songs(data.songs());
    }

    void busy(boolean writing) {
        add.setEnabled(!writing);
        table.busy(writing);
    }
}
