package spotify.repository;

import java.io.IOException;
import java.util.List;
import spotify.model.Song;

public interface SongRepository {
    /** A missing file is distinct from a saved, empty library. */
    List<Song> load() throws IOException;
    void save(List<Song> songs) throws IOException;
}
