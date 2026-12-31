package spotify;

import java.nio.file.Path;
import java.time.Clock;
import javax.swing.SwingUtilities;
import spotify.controller.SongController;
import spotify.repository.CsvSongRepository;
import spotify.service.DemoLogin;
import spotify.service.SongService;
import spotify.view.MainFrame;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        Path directory = Path.of(System.getProperty("spotless.data", "data"));
        var repository = new CsvSongRepository(directory.resolve("songs.csv"));
        var service = new SongService(repository, Clock.systemDefaultZone());
        SwingUtilities.invokeLater(() -> {
            var frame = new MainFrame();
            var controller = new SongController(frame, service, new DemoLogin());
            controller.start();
            frame.setVisible(true);
        });
    }
}
