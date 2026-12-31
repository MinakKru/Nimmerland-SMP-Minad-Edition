package nimmerland.startupbooster;

import java.lang.instrument.Instrumentation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import nimmerland.shared.Log;
import nimmerland.startupbooster.runtime.Settings;

/**
 * Gives this mod access to the copy of ASM inside Java. {@link Fixes} is built on that copy and must not be loaded
 * before. This class is public because {@link Agent} comes from another class loader.
 */
public final class Start {
    private static final int TESTED_JAVA = 21;
    /** The mod that this one has replaced. Its fixes for the start are the same. */
    private static final String FORMER_MOD = "nimmerland.startboost.Start";

    private Start() {}

    public static void run(Instrumentation instrumentation, String version) throws Exception {
        // The Java argument can reach other programs too, for example the small one a launcher tests its Java with.
        if (!Files.isDirectory(Path.of("mods"))) return;
        Log.begin(Settings.NAME);
        Log.write(Settings.TITLE + " " + version);
        var problem = problem();
        if (problem != null) {
            Log.write("Every fix is off: " + problem);
            return;
        }
        Settings.FIXES.load();
        var javaBase = Object.class.getModule();
        var own = Start.class.getModule();
        instrumentation.redefineModule(javaBase, Set.of(own),
                Map.of("jdk.internal.org.objectweb.asm", Set.of(own)), Map.of(), Set.of(), Map.of());
        Fixes.install(instrumentation);
    }

    private static String problem() {
        int java = Runtime.version().feature();
        if (java != TESTED_JAVA) return "they were made for Java " + TESTED_JAVA + ", and this is Java " + java;
        try {
            Class.forName(FORMER_MOD, false, null);
            return "Nimmerland Start Boost, the former version of this mod, is still in the Java arguments";
        } catch (ClassNotFoundException e) {
            return null;
        }
    }
}
