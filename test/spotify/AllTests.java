package spotify;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Pattern;
import spotify.service.DemoLogin;

/** Offline suite. Run from the project root via ant test. */
public final class AllTests {
    public static void main(String[] args) throws Exception {
        checkBoundaries();
        DemoLogin login = new DemoLogin();
        equal(false, login.accepts("", new char[0]));
        equal(false, login.accepts("guest", "demo".toCharArray()));
        equal(false, login.accepts("admin", "wrong".toCharArray()));
        equal(true, login.accepts("admin", "demo".toCharArray()));
        Path directory = Files.createTempDirectory("spotless-tests-");
        try {
            CatalogueTests.run(directory);
        } finally {
            try (var files = Files.list(directory)) {
                for (Path file : files.toList()) {
                    Files.delete(file);
                }
            }
            Files.delete(directory);
        }
        System.out.println("All offline checks passed.");
    }

    // A regression guard for common mistakes. Manual review is still required.
    private static void checkBoundaries() throws Exception {
        Path root = Path.of("src", "spotify");
        try (var paths = Files.walk(root)) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                Path relative = root.relativize(file);
                String module = relative.getName(0).toString();
                forbid(file, "java\\.net\\.|https?://|openConnection\\(|openStream\\(");
                switch (module) {
                    case "view" -> forbid(file, "spotify\\.(service|repository|algorithm|datastore|validation)\\.");
                    case "model", "algorithm" -> {
                        forbid(file, "javax\\.swing|java\\.awt|spotify\\.(service|view|controller|repository)\\.");
                        forbid(file, "(Arrays|Collections)\\.(sort|binarySearch)\\(|\\.sorted\\(");
                    }
                    case "repository", "datastore", "service", "validation" ->
                        forbid(file, "javax\\.swing|spotify\\.(view|controller)\\.");
                    case "controller" -> forbid(file, "spotify\\.repository\\.");
                }
            }
        }
        System.out.println("Source boundary checks passed.");
    }

    private static void forbid(Path file, String regex) throws Exception {
        var match = Pattern.compile(regex).matcher(Files.readString(file));
        if (match.find()) {
            throw new AssertionError("Unexpected dependency in " + file + " at " + match.group());
        }
    }

    public static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public interface Operation {
        void run() throws Exception;
    }

    public static String rejects(Class<? extends Exception> type, Operation operation) throws Exception {
        try {
            operation.run();
        } catch (Exception ex) {
            if (!type.isInstance(ex) || ex.getMessage() == null || ex.getMessage().isBlank()) {
                throw new AssertionError("Expected " + type.getSimpleName() + " with guidance", ex);
            }
            return ex.getMessage();
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
}
