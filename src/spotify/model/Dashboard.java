package spotify.model;

import java.util.List;

public record Dashboard(List<Song> songs, List<Song> recent, long totalSeconds, int weekly, int monthly) {
    public Dashboard {
        songs = List.copyOf(songs);
        recent = List.copyOf(recent);
    }
}
