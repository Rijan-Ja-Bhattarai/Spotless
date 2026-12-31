package spotify.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Song(String id, String title, String artist, String genre, String description,
                   LocalDate releaseDate, int durationSeconds, LocalDateTime addedAt, String audioPath) {}
