package com.codealpha.hotel.view.common;

import com.codealpha.hotel.service.AuthorizationException;
import com.codealpha.hotel.service.ValidationException;
import com.codealpha.hotel.util.AppLogger;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SwingWorkerRunner {

    private SwingWorkerRunner() {
    }

    public static <T> void run(
        Component owner,
        Runnable onStart,
        Supplier<T> backgroundTask,
        Consumer<T> onSuccess,
        Runnable onFinish
    ) {
        Window window = owner instanceof Window w ? w : SwingUtilities.getWindowAncestor(owner);
        if (window != null) {
            window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        if (onStart != null) {
            onStart.run();
        }

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return backgroundTask.get();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    handleException(owner, ex.getCause());
                } finally {
                    if (window != null) {
                        window.setCursor(Cursor.getDefaultCursor());
                    }
                    if (onFinish != null) {
                        onFinish.run();
                    }
                }
            }
        }.execute();
    }

    public static void handleException(Component owner, Throwable cause) {
        if (cause instanceof ValidationException || cause instanceof AuthorizationException) {
            Toast.show(owner, cause.getMessage(), Toast.Type.WARNING);
            return;
        }
        AppLogger.error("Unexpected UI operation failure", cause);
        Toast.show(owner, "An unexpected error occurred. Details were logged to data/app.log.", Toast.Type.ERROR);
        JOptionPane.showMessageDialog(
            owner,
            "An unexpected error occurred:\n" + (cause != null ? cause.getMessage() : "Unknown error"),
            "Unexpected Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}