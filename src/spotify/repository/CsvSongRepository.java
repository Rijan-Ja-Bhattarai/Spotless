package spotify.repository;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import spotify.model.Song;

/** UTF-8 catalogue. The optional last column was absent in the original design. */
public final class CsvSongRepository implements SongRepository {
    private static final List<String> HEADER = List.of("id", "title", "artist", "genre",
            "description", "releaseDate", "durationSeconds", "addedAt", "audioPath");
    private final Path file;
    // Compare the actual CSV, including changes that leave its size and timestamp unchanged.
    private String lastContents;

    public CsvSongRepository(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public List<Song> load() throws IOException {
        List<Song> songs = new ArrayList<>();
        lastContents = null;
        try {
            String contents = Files.readString(file);
            PushbackReader reader = new PushbackReader(new StringReader(contents));
            List<String> header = readRow(reader);
            if (!HEADER.equals(header) && !HEADER.subList(0, 8).equals(header)) {
                throw new IOException("Unexpected or missing CSV header.");
            }
            List<String> row;
            while ((row = readRow(reader)) != null) {
                if (row.size() != header.size()) {
                    throw new IOException("Expected " + header.size() + " columns.");
                }
                songs.add(parse(row));
            }
            lastContents = contents;
            return List.copyOf(songs);
        } catch (NoSuchFileException missing) {
            // Do not replace a broken symbolic link with the starter catalogue.
            if (Files.isSymbolicLink(file)) {
                throw new IOException("Repair the catalogue link before loading.", missing);
            }
            throw missing;
        } catch (IOException error) {
            throw new IOException("Cannot read " + file.getFileName() + ". Check data record "
                    + (songs.size() + 1) + " and the file header. " + error.getMessage(), error);
        }
    }

    private Song parse(List<String> row) throws IOException {
        try {
            int seconds = Integer.parseInt(row.get(6));
            if (seconds <= 0) {
                throw new NumberFormatException();
            }
            return new Song(row.get(0), row.get(1), row.get(2), row.get(3), row.get(4),
                    LocalDate.parse(row.get(5)), seconds, LocalDateTime.parse(row.get(7)),
                    row.size() == 9 ? row.get(8) : "");
        } catch (NumberFormatException error) {
            throw new IOException("Duration must be a positive whole number.", error);
        } catch (DateTimeParseException error) {
            throw new IOException("Check the ISO date and added timestamp.", error);
        }
    }

    /** Quotes may wrap a whole field, including embedded line breaks. Two quotes escape one. */
    private List<String> readRow(PushbackReader reader) throws IOException {
        List<String> fields = new ArrayList<>();
        int next = reader.read();
        if (next == -1) {
            return null;
        }
        while (true) {
            StringBuilder field = new StringBuilder();
            if (next == '"') {
                while (true) {
                    next = reader.read();
                    if (next == -1) {
                        throw new IOException("Unclosed quoted field.");
                    }
                    if (next == '"') {
                        next = reader.read();
                        if (next != '"') {
                            break;
                        }
                    }
                    field.append((char) next);
                }
            } else {
                while (next != -1 && next != ',' && next != '\n' && next != '\r') {
                    if (next == '"') {
                        throw new IOException("Unexpected quote in unquoted field.");
                    }
                    field.append((char) next);
                    next = reader.read();
                }
            }
            fields.add(field.toString());
            if (next == '\r') {
                int after = reader.read();
                if (after != '\n' && after != -1) {
                    reader.unread(after);
                }
                return fields;
            }
            if (next == '\n' || next == -1) {
                return fields;
            }
            if (next != ',') {
                throw new IOException("Expected comma after closing quote.");
            }
            next = reader.read();
        }
    }

    @Override
    public void save(List<Song> songs) throws IOException {
        if (Files.isSymbolicLink(file)) {
            throw new IOException("Choose a regular catalogue file before saving.");
        }
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "songs-", ".tmp");
            try {
                String contents = format(songs);
                Files.writeString(temp, contents);
                if (!unchanged()) {
                    throw new IOException("The catalogue changed outside Spotless. Restart to reload it.");
                }
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                lastContents = contents;
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException error) {
            throw new IOException("Could not save " + file.getFileName()
                    + ". " + error.getMessage() + " Check the file and folder permissions.", error);
        }
    }

    private boolean unchanged() throws IOException {
        if (lastContents == null) {
            return Files.notExists(file);
        }
        return Files.isRegularFile(file) && lastContents.equals(Files.readString(file));
    }

    private String format(List<Song> songs) {
        StringBuilder out = new StringBuilder(String.join(",", HEADER)).append(System.lineSeparator());
        for (Song song : songs) {
            StringJoiner row = new StringJoiner(",");
            for (String field : List.of(song.id(), song.title(), song.artist(), song.genre(),
                    song.description(), song.releaseDate().toString(), String.valueOf(song.durationSeconds()),
                    song.addedAt().toString(), song.audioPath())) {
                row.add("\"" + field.replace("\"", "\"\"") + "\"");
            }
            out.append(row).append(System.lineSeparator());
        }
        return out.toString();
    }
}
