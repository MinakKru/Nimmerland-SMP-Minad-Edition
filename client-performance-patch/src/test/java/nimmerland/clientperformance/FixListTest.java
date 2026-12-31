package nimmerland.clientperformance;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.VersionInfo;

/**
 * Every mixin has to belong to exactly one fix and to be in Mixin's list, every fix has to be complete, and every fix
 * needs a switch. In a game that does not fit, nothing may run.
 */
public final class FixListTest {
    private FixListTest() { }

    public static void main(String[] arguments) throws Exception {
        var written = new TreeSet<String>();
        var folder = Path.of(arguments[0], "nimmerland", "clientperformance", "mixin");
        try (var files = Files.walk(folder)) {
            files.map(file -> folder.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "."))
                    .filter(name -> name.endsWith(".class") && !name.contains("$"))
                    .forEach(name -> written.add(name.substring(0, name.length() - ".class".length())));
        }

        var forMixin = new TreeSet<String>();
        var list = FixListTest.class.getResourceAsStream("/nimmerland_client_performance_patch.mixins.json");
        try (var in = new InputStreamReader(list, StandardCharsets.UTF_8)) {
            var config = JsonParser.parseReader(in).getAsJsonObject();
            for (var name : config.getAsJsonArray("client")) {
                check(forMixin.add(name.getAsString()), name + " is twice in the list for Mixin");
            }
            int needed = config.getAsJsonObject("injectors").get("defaultRequire").getAsInt();
            check(!config.get("required").getAsBoolean() && needed == 0, "A mixin that does not fit would stop the game."
                    + " Set required to false and defaultRequire to 0 again");
        }
        check(written.equals(forMixin), "The list for Mixin and the classes differ: " + difference(written, forMixin));

        var inFixes = new TreeSet<String>();
        var fixes = FixList.read();
        fixes.forEach((name, fix) -> {
            for (var mixin : fix.mixins()) check(inFixes.add(mixin), mixin + " belongs to two fixes");
            for (var mod : fix.tested().values()) {
                for (var hash : mod.values()) check(hash.matches("[0-9a-f]{16}"), name + " has a wrong hash");
            }
            check(!fix.mixins().isEmpty() && !fix.tested().isEmpty(), name + " is not complete");
        });
        check(written.equals(inFixes), "The list of fixes and the classes differ: " + difference(written, inFixes));

        var switches = new TreeSet<>(Settings.FIXES.switchedOn());
        check(switches.remove(Settings.LIGHT_COMPILE), Settings.LIGHT_COMPILE + " has no switch");
        check(switches.equals(fixes.keySet()), "The switches and the fixes differ: "
                + difference(switches, fixes.keySet()));
        System.out.println(fixes.size() + " fixes with " + written.size() + " mixins are complete");

        otherGames();
        System.out.println("On a server, in another Minecraft and without the mods, nothing runs");
    }

    private static void otherGames() throws Exception {
        var noMods = LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        var client = problem(noMods, Dist.CLIENT, "1.21.1");
        check(client == null, "It does not run where it belongs: " + client);
        var server = problem(noMods, Dist.DEDICATED_SERVER, "1.21.1");
        check(server != null && server.contains("server"), "It runs on a server: " + server);
        var other = problem(noMods, Dist.CLIENT, "1.21.4");
        check(other != null && other.contains("1.21.4"), "It runs in another Minecraft: " + other);
        check(FixList.running(noMods).isEmpty(), "A fix runs without its mod");
    }

    private static String problem(LoadingModList mods, Dist side, String minecraft) throws Exception {
        set("dist", side);
        set("versionInfo", new VersionInfo("", "", minecraft, ""));
        return FixList.problem(mods);
    }

    /** NeoForge sets these itself when the game starts. */
    private static void set(String field, Object value) throws Exception {
        var place = FMLLoader.class.getDeclaredField(field);
        place.setAccessible(true);
        place.set(null, value);
    }

    private static Set<String> difference(Set<String> a, Set<String> b) {
        var result = new TreeSet<>(a);
        result.addAll(b);
        result.removeIf(name -> a.contains(name) && b.contains(name));
        return result;
    }

    private static void check(boolean good, String problem) {
        if (!good) throw new AssertionError(problem);
    }
}
