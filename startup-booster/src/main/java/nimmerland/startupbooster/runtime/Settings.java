package nimmerland.startupbooster.runtime;

import java.nio.file.Path;
import nimmerland.shared.Switches;

/** The names of the fixes, and the folders that they work in. */
public final class Settings {
    /** The name of the JAR without its ending. The log, the settings and the cache have the same name. */
    public static final String NAME = "nimmerland-startup-booster";
    public static final String TITLE = "Nimmerland SMP - Startup Booster";

    public static final Switches FIXES = new Switches(NAME, TITLE, new String[][] {
        {"module-linking", "Java works out which mod can see which other mod with a faster method."},
        {"open-jars", "Jars inside mods are unpacked once and not each time somebody opens them."},
        {"roxy-scan", "Roxy reads several mod files at the same time, not one after the other."},
        {"voxy-patch-cache", "Roxy's changed copy of Voxy is kept until a mod or a setting of Roxy changes."},
        {"mixin-names", "Mixin remembers the names of instructions."},
    });

    /** Java starts in the folder of the game. */
    static final Path GAME = Path.of("").toAbsolutePath();
    static final Path MODS = GAME.resolve("mods");
    /** For files that this mod can make again at any time. */
    static final Path CACHE = GAME.resolve(".cache").resolve(NAME);

    private Settings() {}
}
