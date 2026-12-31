package spotify.controller;

import spotify.model.*;

/** Events emitted on the EDT. Null ID creates a song. */
public interface Actions {
    void signIn(String username, char[] password);
    void save(String id, SongDraft draft);
    void delete(String id);
    void shutdown();
}
