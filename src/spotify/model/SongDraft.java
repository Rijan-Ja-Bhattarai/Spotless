package spotify.model;

/** Raw form values, including the optional description. */
public record SongDraft(String title, String artist, String genre, String description,
                        String releaseDate, String durationSeconds, String audioPath) {}
