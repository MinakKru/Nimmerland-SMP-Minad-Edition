package nimmerland.shared;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;

/**
 * Each mod writes a short log file of its own. The log of the game does not exist yet when the Startup Booster begins.
 * It also holds player names and addresses of servers, and these files do not, so a player can show them to anybody.
 */
public final class Log {
    private static Path path;
    private static PrintStream file;

    private Log() {}

    /** Without this, nothing is written. @param mod the name of the mod's JAR without its ending */
    public static synchronized void begin(String mod) {
        path = Path.of("logs", mod + ".log").toAbsolutePath();
    }

    public static void write(String line) {
        write(line, null);
    }

    /** @param error is written with everything that led to it, or null */
    public static synchronized void write(String line, Throwable error) {
        if (path == null) return;
        try {
            if (file == null) file = open();
            var now = LocalTime.now();
            file.println(two(now.getHour()) + ":" + two(now.getMinute()) + ":" + two(now.getSecond()) + " " + line);
            if (error != null) error.printStackTrace(file);
        } catch (Throwable t) {
            // A log must never stop the game.
        }
    }

    private static PrintStream open() {
        try {
            Files.createDirectories(path.getParent());
            return new PrintStream(Files.newOutputStream(path), true, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return System.out;
        }
    }

    private static String two(int number) {
        return number < 10 ? "0" + number : "" + number;
    }
}
