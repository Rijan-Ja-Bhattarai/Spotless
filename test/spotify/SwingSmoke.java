package spotify;

import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.*;

import static javax.swing.SwingUtilities.*;
import static spotify.AllTests.equal;

/** Opt-in desktop test. Drive only the application's own widgets and render their content panes. */
public final class SwingSmoke {
    private static final Path OUTPUT = Path.of("build", "screens");
    private static JFrame frame;

    public static void main(String[] args) throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            System.exit(1);
        });
        Files.createDirectories(OUTPUT);
        Path directory = Files.createTempDirectory(Path.of("build"), "smoke-");
        System.setProperty("spotless.data", directory.toString());
        Main.main(args);
        invokeAndWait(() -> {
            frame = (JFrame) Frame.getFrames()[0];
            frame.setSize(1024, 768);
        });
        capture("Login");
        click("Sign in");
        await("blank login rejected", SwingSmoke::loginError);
        fill("Username", "admin");
        fill("Password", "wrong");
        click("Sign in");
        await("incorrect password rejected", SwingSmoke::loginError);
        equal(false, Files.exists(directory.resolve("songs.csv")));
        fill("Password", "demo");
        click("Sign in");
        rows(5);
        capture("Admin");
        rows(5);
        click("Delete");
        await("delete confirmation", () -> active() instanceof JDialog);
        click("Cancel");
        rows(5);
        click("Add song");
        fill("Title", "   ");
        fill("Artist", "Mira");
        fill("Genre", "Jazz");
        fill("Release date", "2024-01-01");
        fill("Duration in seconds", "abc");
        click("Save");
        validation("Title is required");
        fill("Title", "Drift");
        click("Save");
        validation("whole number");
        invokeAndWait(() -> equal("abc", find(JTextField.class, "Duration in seconds").getText()));
        capture("Form");
        fill("Duration in seconds", "60");
        click("Save");
        rows(6);
        capture("Added");
        click("Edit");
        fill("Title", "Drift again");
        click("Save");
        rows(6);
        invokeAndWait(() -> equal("Drift again", find(JTable.class, "All songs").getValueAt(5, 0)));
        click("Delete");
        await("delete confirmation", () -> active() instanceof JDialog);
        click("Delete");
        rows(5);
        invokeAndWait(() -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
        await("shutdown", () -> !frame.isDisplayable());
        Files.delete(directory.resolve("songs.csv"));
        Files.delete(directory);
        System.out.println("Swing demo login, validation and CRUD passed.");
    }

    private static boolean loginError() {
        JLabel error = find(JLabel.class, "Login error");
        return error != null && !error.getText().isBlank() && find(JTable.class, null) == null;
    }

    private static Window active() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog && window.isShowing()) return window;
        }
        return frame;
    }

    private static <T extends JComponent> T find(Class<T> type, String name) {
        return find(active(), type, name);
    }

    private static <T extends JComponent> T find(Component parent, Class<T> type, String name) {
        if (!parent.isShowing()) return null;
        if (type.isInstance(parent) && (name == null
                || name.equals(parent.getAccessibleContext().getAccessibleName()))) return type.cast(parent);
        if (parent instanceof Container container) {
            for (Component child : container.getComponents()) {
                T match = find(child, type, name);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static void await(String name, BooleanSupplier ready) throws Exception {
        long start = System.nanoTime();
        do {
            FutureTask<Boolean> check = new FutureTask<>(ready::getAsBoolean);
            invokeAndWait(check);
            if (check.get()) return;
            Thread.sleep(25);
        } while (System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5));
        throw new AssertionError("Timed out waiting for " + name);
    }

    private static void click(String name) throws Exception {
        await(name, () -> {
            JButton button = find(JButton.class, name);
            if (button == null || !button.isEnabled()) return false;
            // A modal dialog can keep doClick on the stack until the next test action.
            invokeLater(() -> button.doClick(0));
            return true;
        });
    }

    private static void fill(String name, String value) throws Exception {
        await(name, () -> find(JTextField.class, name) != null);
        invokeAndWait(() -> find(JTextField.class, name).setText(value));
    }

    private static void validation(String message) throws Exception {
        await(message, () -> {
            JTextArea error = find(JTextArea.class, "Validation error");
            return error != null && error.getText().contains(message);
        });
    }

    private static void rows(int expected) throws Exception {
        await(expected + " rows", () -> {
            JTable table = find(JTable.class, null);
            if (table == null || table.getRowCount() != expected) return false;
            if (expected > 0) table.setRowSelectionInterval(expected - 1, expected - 1);
            return true;
        });
    }

    private static void capture(String name) throws Exception {
        FutureTask<BufferedImage> render = new FutureTask<>(() -> {
            active().validate();
            Container pane = ((RootPaneContainer) active()).getContentPane();
            BufferedImage image = new BufferedImage(pane.getWidth(), pane.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            try {
                pane.printAll(graphics);
            } finally {
                graphics.dispose();
            }
            return image;
        });
        invokeAndWait(render);
        ImageIO.write(render.get(), "png", OUTPUT.resolve(name + ".png").toFile());
        System.out.println("Rendered " + name);
    }
}
