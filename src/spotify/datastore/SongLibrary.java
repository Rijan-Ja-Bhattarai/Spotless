package spotify.datastore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import spotify.model.Song;

/** A committed catalogue. */
public final class SongLibrary {
    private static final int RECENT_LIMIT = 5;
    private final List<Song> songs;
    private final Map<String, Integer> positions = new HashMap<>();

    public SongLibrary(List<Song> records) {
        songs = Collections.unmodifiableList(new ArrayList<>(records));
        for (int i = 0; i < songs.size(); i++) {
            Song song = songs.get(i);
            positions.put(song.id(), i);
        }
    }

    public List<Song> songs() {
        return songs;
    }

    public int position(String id) {
        Integer position = positions.get(id);
        if (position == null) {
            throw new IllegalArgumentException("Song no longer exists. Select a song from the library.");
        }
        return position;
    }

    public List<Song> recent() {
        List<Song> newestFirst = new ArrayList<>();
        for (Song song : songs) {
            int index = 0;
            while (index < newestFirst.size() && newestFirst.get(index).addedAt().isAfter(song.addedAt())) {
                index++;
            }
            newestFirst.add(index, song);
            if (newestFirst.size() > RECENT_LIMIT) newestFirst.remove(RECENT_LIMIT);
        }
        return List.copyOf(newestFirst);
    }
}
