package spotify.view;

import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import spotify.model.Song;
import static spotify.view.Theme.*;

/** Keep the model row attached to its actual Song, even after a new display order. */
final class SongTable extends JPanel {
    private final Rows model = new Rows();
    private final JTable table;
    private final JLabel status = caption("Select a song");
    private final JPanel buttons = row();
    private final String empty;
    private boolean busy;

    SongTable(String name, String empty) {
        super(new BorderLayout(GAP, GAP));
        setOpaque(false);
        this.empty = empty;
        table = table(model, name);
        table.getColumnModel().getColumn(0).setPreferredWidth(180);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getSelectionModel().addListSelectionListener(e -> update());
        add(scroll(table));
        JPanel footer = box();
        footer.add(status, BorderLayout.NORTH);
        footer.add(buttons);
        add(footer, BorderLayout.SOUTH);
    }

    void action(String label, Consumer<Song> handler) {
        JButton button = button(label, () -> {
            Song song = selected();
            if (song != null) handler.accept(song);
        });
        button.setEnabled(false);
        buttons.add(button);
    }

    void busy(boolean writing) {
        busy = writing;
        update();
    }

    void songs(List<Song> songs) {
        Song previous = selected();
        model.songs = songs;
        model.fireTableDataChanged();
        if (previous != null) {
            for (int i = 0; i < songs.size(); i++) {
                if (songs.get(i).id().equals(previous.id())) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        update();
    }

    private Song selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.songs.get(table.convertRowIndexToModel(row));
    }

    private void update() {
        Song song = selected();
        for (Component button : buttons.getComponents()) button.setEnabled(song != null && !busy);
        if (song == null) {
            status.setText(model.songs.isEmpty() ? empty : model.songs.size() + " songs   ·   Select a row");
        } else {
            status.setText(song.title() + "   ·   " + song.artist() + "     " + song.description());
        }
    }

    private static final class Rows extends AbstractTableModel {
        private final String[] columns = {"Title", "Artist", "Genre", "Release date", "Time"};
        private List<Song> songs = List.of();

        @Override public int getRowCount() { return songs.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override public Object getValueAt(int row, int column) {
            Song song = songs.get(row);
            return switch (column) {
                case 0 -> song.title();
                case 1 -> song.artist();
                case 2 -> song.genre();
                case 3 -> song.releaseDate();
                default -> time(song.durationSeconds());
            };
        }
    }
}
