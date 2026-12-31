package spotify.validation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import spotify.model.Song;
import spotify.model.SongDraft;

/** One validator per candidate catalogue, with one pass for uniqueness and genre names. */
public final class SongValidator {
    private record Identity(String title, String artist, LocalDate date) {}

    private final LocalDate today;
    private final Set<String> ids = new HashSet<>();
    private final Set<Identity> identities = new HashSet<>();
    private final Map<String, String> genres = new HashMap<>();

    public SongValidator(LocalDate today) {
        this.today = today;
    }

    /** Register a previously validated song while preparing an add or edit. */
    public void include(Song song) {
        if (!ids.add(song.id())) {
            throw new IllegalArgumentException("Duplicate song ID.");
        }
        Identity key = new Identity(song.title().toLowerCase(Locale.ROOT),
                song.artist().toLowerCase(Locale.ROOT), song.releaseDate());
        if (!identities.add(key)) {
            throw new IllegalArgumentException("A song with this title, artist and release date already exists.");
        }
        genres.putIfAbsent(song.genre().toLowerCase(Locale.ROOT), song.genre());
    }

    public Song validate(String id, SongDraft draft, LocalDateTime addedAt) {
        String title = required(draft.title(), "Title");
        String artist = required(draft.artist(), "Artist");
        String genre = required(draft.genre(), "Genre");
        LocalDate date = releaseDate(draft.releaseDate());
        int seconds = duration(draft.durationSeconds());
        Song song = new Song(required(id, "Song ID"), title, artist,
                genres.getOrDefault(genre.toLowerCase(Locale.ROOT), genre),
                optional(draft.description()), date, seconds, addedAt, optional(draft.audioPath()).strip());
        include(song);
        return song;
    }

    private String optional(String text) {
        return text == null ? "" : text;
    }

    private String required(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return text.strip();
    }

    private LocalDate releaseDate(String text) {
        try {
            LocalDate date = LocalDate.parse(required(text, "Release date"));
            if (date.getYear() < 1 || date.isAfter(today)) {
                throw new IllegalArgumentException("Release date must be a past date or today.");
            }
            return date;
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Release date must be a valid date in YYYY-MM-DD format.", error);
        }
    }

    private int duration(String text) {
        try {
            int seconds = Integer.parseInt(required(text, "Duration"));
            if (seconds > 0) {
                return seconds;
            }
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Duration must be a whole number of seconds greater than zero.", error);
        }
        throw new IllegalArgumentException("Duration must be greater than zero seconds.");
    }
}
