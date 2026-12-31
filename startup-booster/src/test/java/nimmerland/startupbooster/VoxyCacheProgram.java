package nimmerland.startupbooster;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.Random;
import nimmerland.startupbooster.runtime.VoxyCache;

/** Plays through the life of the kept copy of Voxy. Prints a line for each step, with "FAILED" if it went wrong. */
public final class VoxyCacheProgram {
    private static final Path VOXY = Path.of("mods", "voxy.jar").toAbsolutePath();
    private static final Path MADE = Path.of("made.jar");

    private VoxyCacheProgram() {}

    public static void main(String[] arguments) throws Exception {
        var bytes = new byte[3_000_000];
        new Random(1).nextBytes(bytes);
        Files.write(VOXY, new byte[] {1, 2, 3});
        Files.write(MADE, bytes);

        check("the first start finds nothing", VoxyCache.find(VOXY) == null);
        check("that start uses Roxy's own file", VoxyCache.keep(MADE, VOXY) == MADE);
        var copy = VoxyCache.find(VOXY);
        check("the second start finds the same bytes", Arrays.equals(Files.readAllBytes(copy), bytes));

        var hole = bytes.clone();
        Arrays.fill(hole, 1_000_000, 2_000_000, (byte) 0);
        Files.write(copy, hole);
        check("a hole in the file is noticed", VoxyCache.find(VOXY) == null && Files.notExists(copy));
        makeAgain();
        Files.write(copy, Arrays.copyOf(bytes, 10));
        check("a file that was cut off is noticed", VoxyCache.find(VOXY) == null);
        makeAgain();
        var sum = copy.resolveSibling(copy.getFileName() + ".sum");
        Files.write(sum, new byte[] {-1, -1, -1});
        check("a damaged checksum is noticed", VoxyCache.find(VOXY) == null);
        makeAgain();
        Files.delete(sum);
        check("without the checksum it is not used", VoxyCache.find(VOXY) == null);
        makeAgain();

        Files.writeString(Path.of("mods", "new.jar"), "a new mod");
        expectNew("a new mod", copy);
        Files.setLastModifiedTime(Path.of("mods", "new.jar"), FileTime.fromMillis(1_000_000));
        expectNew("a mod with another date", copy);
        Files.writeString(Path.of("mods", "new.jar"), "a longer new mod");
        Files.setLastModifiedTime(Path.of("mods", "new.jar"), FileTime.fromMillis(1_000_000));
        expectNew("a mod with another size", copy);
        Files.delete(Path.of("mods", "new.jar"));
        expectNew("a mod that is gone", copy);
        Files.writeString(Path.of("config", "roxy-compat.json"), "{}");
        expectNew("new settings of Roxy", copy);
        Files.writeString(Path.of("config", "roxy-compat.json"), "{\"tfc\": false}");
        expectNew("changed settings of Roxy", copy);
        for (var name : new String[] {"java.class.path", "legacyClassPath", "libraryDirectory", "roxy.neoformMappings",
                "roxy.intermediaryMapping"}) {
            System.setProperty(name, "elsewhere");
            expectNew("another " + name, copy);
        }
        try (var files = Files.list(copy.getParent())) {
            check("only the newest copy and its checksum are kept", files.count() == 2);
        }
        check("a Voxy from another folder is not kept", VoxyCache.find(MADE) == null
                && VoxyCache.keep(MADE, MADE) == MADE && VoxyCache.find(MADE) == null);
        check("if Roxy made nothing, nothing is kept", VoxyCache.keep(null, VOXY) == null);
    }

    private static void makeAgain() {
        VoxyCache.keep(MADE, VOXY);
        check("   made again, it is found", VoxyCache.find(VOXY) != null);
    }

    private static void expectNew(String what, Path copy) {
        check(what + " needs a new copy", VoxyCache.find(VOXY) == null);
        makeAgain();
    }

    private static void check(String what, boolean good) {
        System.out.println((good ? "" : "FAILED: ") + what);
    }
}
