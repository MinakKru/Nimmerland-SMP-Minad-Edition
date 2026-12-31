package nimmerland.clientperformance;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import javax.management.ObjectName;
import nimmerland.shared.Log;

/**
 * Java compiles busy code twice: first quickly, and once more with much more effort. A few very long methods that work
 * in the background need more time for the second round than they ever run, and all other code has to wait for its turn
 * meanwhile. Java is told to leave these methods at the quick version. What they do stays the same.
 */
final class LightCompile {
    private static final String[][] METHODS = {
        // Xaero's World Map, which reads the map from the saved world.
        {"xaero/map/file/worldsave/WorldDataReader", "buildTile"},
        // CobbleDex, which writes its pages for the list of recipes.
        {"com/cobbledex/MaterialFormPolicy", "decisionFor", "snapshotOf"},
        {"com/cobbledex/SpawnDisplayHelper", "spawnMergeKey", "buildSortedSpawns", "mergeVariantSpawns"},
    };
    /** Java starts in the folder of the game. The command may not take a path with spaces or foreign letters. */
    private static final Path RULE = Path.of(".cache", Settings.NAME, "compile-rule.json");

    private LightCompile() { }

    /** Uses a thread of its own, because Java has to start its management tools for this. */
    static void begin() {
        var thread = new Thread(LightCompile::addRule, "Nimmerland compile rule");
        thread.setDaemon(true);
        thread.start();
    }

    private static void addRule() {
        try {
            var names = new ArrayList<String>();
            for (var type : METHODS) {
                for (int i = 1; i < type.length; i++) names.add('"' + type[0] + '.' + type[i] + '"');
            }
            Files.createDirectories(RULE.getParent());
            Files.writeString(RULE, "[{match: [" + String.join(", ", names) + "], c2: {Exclude: true}}]\n");
            var answer = ManagementFactory.getPlatformMBeanServer().invoke(
                    new ObjectName("com.sun.management:type=DiagnosticCommand"), "compilerDirectivesAdd",
                    new Object[] {new String[] {RULE.toString()}}, new String[] {String[].class.getName()});
            if (!String.valueOf(answer).contains("directives added")) throw new IOException(String.valueOf(answer));
            Log.write("light-compile: " + names.size() + " very long methods are only compiled the quick way");
        } catch (Throwable t) {
            Log.write("light-compile is off: " + t);
        }
    }
}
