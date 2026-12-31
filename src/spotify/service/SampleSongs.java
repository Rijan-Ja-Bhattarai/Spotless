package spotify.service;

import java.time.LocalDate;
import java.util.List;
import spotify.model.Song;

/** Five fictional songs, used only for a missing catalogue. */
final class SampleSongs {
    private SampleSongs() {}

    static List<Song> initial() {
        return List.of(
                sample("S01", "Ember", "Luma", "Pop", "2024-03-01", 210, 20),
                sample("S02", "Coast", "Mira", "Jazz", "2022-08-10", 180, 21),
                sample("S03", "Ember", "Vale", "Rock", "2023-02-14", 240, 22),
                sample("S04", "Rain", "Luma", "Pop", "2024-03-01", 120, 23),
                sample("S05", "Skyline", "Nori", "Folk", "2025-01-20", 210, 24));
    }

    private static Song sample(String id, String title, String artist, String genre,
                               String date, int duration, int day) {
        return new Song(id, title, artist, genre, "", LocalDate.parse(date), duration,
                LocalDate.of(2025, 1, day).atTime(10, 0), "");
    }
}
