package controller;

import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

/** What the controllers need to run slow work away from the interface thread. */
final class Tasks {

    private Tasks() {
    }

    /** Runs on a new thread that does not keep the program open. */
    static void inBackground(String name, Runnable work) {
        Thread thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Turns a number of bytes into a percentage, reported only when it changes, so
     * that the interface is not flooded.
     */
    static LongConsumer percentOf(long total, IntConsumer report) {
        int[] last = {-1};
        return done -> {
            int percent = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
            if (percent != last[0]) {
                last[0] = percent;
                report.accept(percent);
            }
        };
    }

    /** A number of bytes as people read it, for example 1.4 GB. */
    static String size(long bytes) {
        double megabytes = bytes / (1024.0 * 1024);
        return megabytes >= 1024
                ? String.format(Locale.ROOT, "%.1f GB", megabytes / 1024)
                : String.format(Locale.ROOT, "%.0f MB", Math.max(1, megabytes));
    }

    /** Message to show for an error; some exceptions have none. */
    static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
