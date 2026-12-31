package nimmerland.shared;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** The settings file of a mod: one switch for each fix, and "all" for all of them. Without a file, every fix is on. */
public final class Switches {
    private static final String ALL = "all";
    private static final Set<String> OFF = Set.of("false", "off", "no", "0");

    private final String mod;
    private final String title;
    private final String[][] fixes;
    private final Properties values = new Properties();

    /**
     * @param mod   the name of the mod's JAR without its ending. The settings file has the same name
     * @param title the name of the mod for players
     * @param fixes name and description of each fix
     */
    public Switches(String mod, String title, String[]... fixes) {
        this.mod = mod;
        this.title = title;
        this.fixes = fixes;
    }

    /** Reads the file and notes in the log what is on. Java has to run in the folder of the game. */
    public void load() {
        read();
        var on = switchedOn();
        Log.write("Switched on: " + (on.isEmpty() ? "nothing" : String.join(", ", on)));
    }

    private void read() {
        var name = "config/" + mod + ".properties";
        var file = Path.of(name).toAbsolutePath();
        try {
            if (Files.notExists(file)) {
                addMissing(file, "", "# " + title + ": every fix is on.",
                        "# To switch a fix off, remove the # in front of its last line and restart the game.");
                return;
            }
            // A letter of another encoding does no harm, because the switches have none. UTF-16 has a 0 in each letter.
            var text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (text.indexOf('\0') >= 0) throw new IOException("it was not saved as UTF-8");
            // Some editors put a byte order mark in front of the first line.
            values.load(new StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text));
            // An older version may have written the file. What it says stays as it is.
            addMissing(file, text);
        } catch (IOException | IllegalArgumentException e) {
            values.clear();
            values.setProperty(ALL, "false");
            Log.write("Every fix is off, because " + name + " cannot be read: " + e);
        }
    }

    /** The names of the fixes that are on. */
    public List<String> switchedOn() {
        var names = new ArrayList<String>();
        for (var fix : fixes) if (isOn(fix[0])) names.add(fix[0]);
        return names;
    }

    /** A fix without a value follows "all". For tests, -DNAME-OF-THE-JAR.FIX=false works too. */
    public boolean isOn(String fix) {
        for (var name : List.of(fix, ALL)) {
            var value = System.getProperty(mod + "." + name, values.getProperty(name));
            if (value != null) return !OFF.contains(value.trim().toLowerCase(Locale.ROOT));
        }
        return true;
    }

    /** Writes every switch that the text does not have as a comment, so nobody has to look up the names. */
    private void addMissing(Path file, String text, String... before) {
        var lines = new ArrayList<>(List.of(before));
        var known = text.replace(" ", "");
        addMissing(lines, known, ALL, "All fixes together.");
        for (var fix : fixes) addMissing(lines, known, fix[0], fix[1]);
        if (lines.isEmpty()) return;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            Log.write("Could not write " + file.getFileName() + ": " + e);
        }
    }

    private static void addMissing(List<String> lines, String known, String name, String description) {
        if (!known.contains(name + "=")) lines.addAll(List.of("", "# " + description, "#" + name + "=false"));
    }
}
