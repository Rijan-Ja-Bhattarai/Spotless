package spotify.controller;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/** One ordered stream for catalogue changes. All callbacks run on the EDT. */
final class LocalWorker {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    <T> void submit(Callable<T> task, Consumer<T> success, Consumer<String> failure) {
        executor.execute(new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override protected void done() {
                try {
                    success.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    failure.accept("Operation interrupted. Please retry.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IOException || cause instanceof IllegalArgumentException
                            || cause instanceof IllegalStateException) {
                        failure.accept(cause.getMessage());
                    } else {
                        failure.accept("Operation failed. Check the selection and try again.");
                        System.err.println("Local operation failed with " + cause.getClass().getSimpleName());
                    }
                }
            }
        });
    }

    void finish() {
        executor.shutdown();
    }
}
