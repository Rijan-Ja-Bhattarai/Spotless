package spotify.service;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import spotify.datastore.SongLibrary;
import spotify.model.Dashboard;
import spotify.model.Song;
import spotify.model.SongDraft;
import spotify.repository.SongRepository;
import spotify.validation.SongValidator;

/** Serializes local transactions. */
public final class SongService {
    private final SongRepository repository;
    private final Clock clock;
    private SongLibrary library = new SongLibrary(List.of());
    private boolean loaded;

    public SongService(SongRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Leave the previous state visible but prevent writes after a failed load. */
    public synchronized void load() throws IOException {
        loaded = false;
        List<Song> records;
        try {
            records = repository.load();
        } catch (NoSuchFileException missing) {
            commit(SampleSongs.initial());
            loaded = true;
            return;
        }
        SongValidator validator = new SongValidator(LocalDate.now(clock));
        List<Song> checked = new ArrayList<>();
        for (Song song : records) {
            SongDraft fields = new SongDraft(song.title(), song.artist(), song.genre(), song.description(),
                    song.releaseDate().toString(), String.valueOf(song.durationSeconds()), song.audioPath());
            try {
                checked.add(validator.validate(song.id(), fields, song.addedAt()));
            } catch (IllegalArgumentException error) {
                throw new IOException("Check catalogue record " + (checked.size() + 1)
                        + ". " + error.getMessage(), error);
            }
        }
        library = new SongLibrary(checked);
        loaded = true;
    }

    /** A null ID creates a song. Editing preserves the original identity and timestamp. */
    public synchronized void save(String id, SongDraft draft) throws IOException {
        requireLoaded();
        List<Song> candidate = new ArrayList<>(library.songs());
        LocalDateTime now = LocalDateTime.now(clock);
        SongValidator validator = new SongValidator(now.toLocalDate());
        for (Song song : candidate) {
            if (!song.id().equals(id)) {
                validator.include(song);
            }
        }
        if (id == null) {
            candidate.add(validator.validate(UUID.randomUUID().toString(), draft, now));
        } else {
            int position = library.position(id);
            candidate.set(position, validator.validate(id, draft, candidate.get(position).addedAt()));
        }
        commit(candidate);
    }

    public synchronized void delete(String id) throws IOException {
        requireLoaded();
        List<Song> candidate = new ArrayList<>(library.songs());
        candidate.remove(library.position(id));
        commit(candidate);
    }

    private void requireLoaded() throws IOException {
        if (!loaded) {
            throw new IOException("Check the catalogue file and restart before making changes.");
        }
    }

    private void commit(List<Song> candidate) throws IOException {
        SongLibrary next = new SongLibrary(candidate);
        repository.save(next.songs());
        library = next;
    }

    public synchronized Dashboard dashboard() {
        LocalDate today = LocalDate.now(clock);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        YearMonth month = YearMonth.from(today);
        int weekly = 0;
        int monthly = 0;
        long seconds = 0;
        for (Song song : library.songs()) {
            seconds += song.durationSeconds();
            LocalDate added = song.addedAt().toLocalDate();
            if (!added.isBefore(monday) && added.isBefore(monday.plusWeeks(1))) {
                weekly++;
            }
            if (YearMonth.from(added).equals(month)) {
                monthly++;
            }
        }
        return new Dashboard(library.songs(), library.recent(), seconds, weekly, monthly);
    }
}
