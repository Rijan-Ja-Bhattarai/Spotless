package spotify.controller;

import java.io.IOException;
import java.util.Arrays;
import spotify.model.SongDraft;
import spotify.service.DemoLogin;
import spotify.service.SongService;

/** EDT entry points. Only local worker tasks touch mutable catalogue state. */
public final class SongController implements Actions {
    private final Screen screen;
    private final SongService service;
    private final DemoLogin login;
    private boolean signedIn;
    private final LocalWorker local = new LocalWorker();
    private boolean writing;
    private boolean closed;

    public SongController(Screen screen, SongService service, DemoLogin login) {
        this.screen = screen;
        this.service = service;
        this.login = login;
    }

    public void start() {
        screen.bind(this);
    }

    @Override public void signIn(String username, char[] password) {
        try {
            if (closed || writing || signedIn) return;
            if (!login.accepts(username, password)) {
                screen.loginError("Check the demo username and password.");
                return;
            }
            update(service::load, false);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @Override public void save(String id, SongDraft draft) {
        if (!signedIn) return;
        update(() -> service.save(id, draft), true);
    }

    @Override public void delete(String id) {
        if (!signedIn) return;
        update(() -> service.delete(id), false);
    }

    @FunctionalInterface
    private interface Change {
        void apply() throws IOException;
    }

    private void update(Change change, boolean closeForm) {
        if (closed || writing) return;
        writing = true;
        screen.busy(true);
        local.submit(() -> {
            change.apply();
            return service.dashboard();
        }, dashboard -> {
            if (closed) return;
            writing = false;
            screen.busy(false);
            signedIn = true;
            screen.dashboard(dashboard);
            if (closeForm) screen.saved();
        }, message -> {
            writing = false;
            if (!closed) {
                screen.busy(false);
                screen.error(message);
            }
        });
    }

    @Override public void shutdown() {
        if (closed) return;
        if (writing) {
            screen.error("Please wait for the library update to finish before closing.");
            return;
        }
        closed = true;
        local.finish();
        screen.dispose();
    }
}
