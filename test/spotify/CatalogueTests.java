package spotify;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import spotify.model.*;
import spotify.repository.CsvSongRepository;
import spotify.repository.SongRepository;
import spotify.service.SongService;

import static spotify.AllTests.equal;
import static spotify.AllTests.rejects;

final class CatalogueTests {
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC);

    static void run(Path directory) throws Exception {
        Path file = directory.resolve("songs.csv");
        CsvSongRepository repository = new CsvSongRepository(file);
        rejects(NoSuchFileException.class, repository::load);
        SongService service = load(repository);
        Dashboard original = service.dashboard();
        equal(5, original.songs().size());
        equal(960L, original.totalSeconds());
        equal(List.of("S05", "S04", "S03", "S02", "S01"), ids(original.recent()));
        checkValidation(service);
        equal(original.songs(), repository.load());

        checkEdit(service);
        equal(service.dashboard(), load(repository).dashboard());
        repository.save(original.songs());
        service = load(repository);
        checkAddAndDelete(service, repository);
        checkWriteFailure(original);
        checkCalendar(repository);
        checkExternalChanges(directory.resolve("shared.csv"), original);
        checkMalformed(repository, original, file);
        System.out.println("Dashboard, offline CRUD, validation, and CSV passed.");
    }

    private static SongService load(SongRepository repository) throws IOException {
        SongService service = new SongService(repository, CLOCK);
        service.load();
        return service;
    }

    private static void checkEdit(SongService service) throws IOException {
        Song first = service.dashboard().songs().get(3);
        service.save(first.id(), new SongDraft("Rain", "Luma", "Pop", "", "2024-03-01", "150", ""));
        equal(990L, service.dashboard().totalSeconds());
        Song changed = service.dashboard().songs().get(3);
        equal("S04", changed.id());
        equal(first.addedAt(), changed.addedAt());
        equal(150, changed.durationSeconds());
        service.save("S03", new SongDraft("Echo", "Vale", "Rock", "", "2023-02-14", "240", ""));
        equal(List.of("S05", "S04", "S03", "S02", "S01"), ids(service.dashboard().recent()));
    }

    private static void checkValidation(SongService service) throws Exception {
        Dashboard before = service.dashboard();
        for (String seconds : List.of("abc", "", "0", "-1", "1.5", "2147483648")) {
            rejects(IllegalArgumentException.class, () -> service.save(null, draft("Drift", "2024-01-01", seconds)));
        }
        for (String date : List.of("2023-02-29", "", "2026-06-02")) {
            rejects(IllegalArgumentException.class, () -> service.save(null, draft("Drift", date, "60")));
        }
        rejects(IllegalArgumentException.class, () -> service.save(null,
                new SongDraft("Drift", " ", "Pop", "", "2024-01-01", "60", "")));
        rejects(IllegalArgumentException.class, () -> service.save(null,
                new SongDraft("  EMBER  ", " Luma ", "Pop", "", "2024-03-01", "60", "")));
        rejects(IllegalArgumentException.class, () -> service.save(null, draft("   ", "2024-01-01", "60")));
        rejects(IllegalArgumentException.class, () -> service.delete("unknown"));
        rejects(IllegalArgumentException.class, () -> service.save("unknown", draft("Drift", "2024-01-01", "60")));
        equal(before, service.dashboard());
    }

    private static SongDraft draft(String title, String date, String seconds) {
        return new SongDraft(title, "Mira", "Jazz", "", date, seconds, "");
    }

    private static void checkAddAndDelete(SongService service, CsvSongRepository repository) throws Exception {
        service.save(null, draft("Drift", "2024-01-01", "60"));
        equal(6, service.dashboard().songs().size());
        equal(1020L, service.dashboard().totalSeconds());
        Song drift = service.dashboard().songs().get(5);
        equal(List.of(drift.id(), "S05", "S04", "S03", "S02"), ids(service.dashboard().recent()));
        service.delete(drift.id());
        equal(5, service.dashboard().songs().size());
        service.delete("S02");
        equal(List.of("S01", "S03", "S04", "S05"), ids(load(repository).dashboard().songs()));

        String description = "नमस्ते, \"rain\"\nsecond line";
        service.save(null, new SongDraft("Song, One", "Artist", " pop ", description, "2024-02-29", "1", "a,b.wav"));
        Song added = load(repository).dashboard().songs().get(4);
        equal("Pop", added.genre());
        equal(description, added.description());
        equal(1, added.durationSeconds());
        equal("a,b.wav", added.audioPath());
        for (Song song : service.dashboard().songs()) {
            service.delete(song.id());
        }
        equal(new Dashboard(List.of(), List.of(), 0, 0, 0), load(repository).dashboard());
    }

    private static void checkWriteFailure(Dashboard original) throws Exception {
        SongService service = load(new SongRepository() {
            public List<Song> load() {
                return original.songs();
            }

            public void save(List<Song> songs) throws IOException {
                throw new IOException("Read-only test directory");
            }
        });
        rejects(IOException.class, () -> service.delete("S02"));
        rejects(IOException.class, () -> service.save(null, draft("Drift", "2024-01-01", "60")));
        equal(original, service.dashboard());
    }

    private static void checkExternalChanges(Path file, Dashboard original) throws Exception {
        SongService service = load(new CsvSongRepository(file));
        String edited = Files.readString(file).replace("Coast", "Shore");
        Files.writeString(file, edited);
        String message = rejects(IOException.class, () -> service.delete("S01"));
        equal(true, message.contains("changed outside Spotless"));
        equal(edited, Files.readString(file));
        equal(original, service.dashboard());

        service.load();
        equal("Shore", service.dashboard().songs().get(1).title());
        service.delete("S01");
        equal(4, new CsvSongRepository(file).load().size());
        Files.delete(file);
        rejects(IOException.class, () -> service.delete("S02"));
        equal(false, Files.exists(file));
        equal(4, service.dashboard().songs().size());
    }

    private static void checkMalformed(CsvSongRepository repository, Dashboard original, Path file) throws Exception {
        repository.save(original.songs());
        SongService service = load(repository);
        String corrupt = Files.readString(file).replace("\"180\"", "\"bad\"");
        Files.writeString(file, corrupt);
        rejects(IOException.class, () -> service.delete("S01"));
        equal(corrupt, Files.readString(file));
        equal(original, service.dashboard());
        String error = rejects(IOException.class, service::load);
        equal(true, error.contains("record 2"));
        equal(original, service.dashboard());
        rejects(IOException.class, () -> service.delete("S01"));
        equal(corrupt, Files.readString(file));
    }

    private static void checkCalendar(CsvSongRepository repository) throws Exception {
        LocalDate monday = LocalDate.now(CLOCK);
        repository.save(List.of(
            new Song("A", "Old", "A", "Pop", "", monday.minusYears(1), 10, monday.minusDays(1).atStartOfDay(), ""),
            new Song("B", "New", "B", "Pop", "", monday.minusYears(2), 20, monday.atStartOfDay(), "")));
        Dashboard data = load(repository).dashboard();
        equal(1, data.monthly());
        equal(1, data.weekly());
        equal(List.of("B", "A"), ids(data.recent()));
    }

    private static List<String> ids(List<Song> songs) {
        return songs.stream().map(Song::id).toList();
    }
}
