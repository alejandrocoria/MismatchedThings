package games.alejandrocoria.helmetprobe;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Reports {
    private Reports() {}

    public static Path directory() {
        return Path.of(System.getProperty("helmet.probe.report"));
    }

    public static void require(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }

    public static void finish(String phase, String result, Throwable failure) {
        try {
            Files.createDirectories(directory());
            if (failure == null) {
                Files.writeString(directory().resolve(phase + ".ok"), result);
            } else {
                var trace = new StringWriter();
                failure.printStackTrace(new PrintWriter(trace));
                Files.writeString(directory().resolve(phase + ".failure.txt"), trace.toString());
                failure.printStackTrace();
            }
        } catch (Exception io) {
            throw new IllegalStateException("Cannot write probe result", io);
        }
    }
}
