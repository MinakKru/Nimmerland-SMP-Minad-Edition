package nimmerland.startupbooster.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.zip.CRC32;
import nimmerland.shared.Log;

/**
 * Roxy makes a changed copy of Voxy at every start and throws it away afterwards. This keeps the copy on the player's
 * own computer until something changes that it can depend on.
 */
public final class VoxyCache {
    private static final Path FOLDER = Settings.CACHE;
    /** As Roxy names its own file, because the loader can make the name of a module from the name of a file. */
    private static final String PREFIX = "roxy-patched-voxy-";
    /** What the copy can depend on besides the mods and Roxy's settings: the game's files and Roxy's name tables. */
    private static final String[] PROPERTIES = {
        "java.class.path", "legacyClassPath", "libraryDirectory", "roxy.neoformMappings", "roxy.intermediaryMapping"
    };
    private static String key;

    private VoxyCache() {}

    /** The kept copy, or null if Roxy has to make a new one. */
    public static Path find(Path voxy) {
        key = null;
        try {
            var now = key(voxy);
            var copy = copy(now);
            if (Files.isRegularFile(copy) && Files.isRegularFile(sumFile(copy))) {
                if (isWhole(copy)) {
                    Log.write("voxy-patch-cache: used " + copy.getFileName());
                    return copy;
                }
                // For example after a power cut. The game would stop at every start with such a file.
                Log.write("voxy-patch-cache: the kept file is damaged, so Roxy makes a new one");
                Files.deleteIfExists(sumFile(copy));
                Files.deleteIfExists(copy);
            }
            key = now;
        } catch (Exception e) {
            Log.write("voxy-patch-cache: not used: " + e);
        }
        return null;
    }

    /** @param made the copy that Roxy has just made. This start still uses it */
    public static Path keep(Path made, Path voxy) {
        if (key == null || made == null) return made;
        Path part = null;
        try {
            Files.createDirectories(FOLDER);
            part = Files.createTempFile(FOLDER, PREFIX, ".part");
            Files.copy(made, part, StandardCopyOption.REPLACE_EXISTING);
            var copy = copy(key);
            Files.deleteIfExists(sumFile(copy));
            Files.move(part, copy, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            // A copy without this file is not used, so it comes last.
            Files.writeString(sumFile(copy), sum(made));
            try (var files = Files.newDirectoryStream(FOLDER, PREFIX + "*")) {
                for (var file : files) {
                    if (!file.equals(copy) && !file.equals(sumFile(copy))) Files.deleteIfExists(file);
                }
            }
            Log.write("voxy-patch-cache: kept " + copy.getFileName());
        } catch (Exception e) {
            Log.write("voxy-patch-cache: could not keep the file: " + e);
        } finally {
            delete(part);
        }
        return made;
    }

    private static Path copy(String key) {
        return FOLDER.resolve(PREFIX + key + ".jar");
    }

    private static Path sumFile(Path copy) {
        return copy.resolveSibling(copy.getFileName() + ".sum");
    }

    private static void delete(Path part) {
        try {
            if (part != null) Files.deleteIfExists(part);
        } catch (IOException e) {
            // The next copy that is kept clears it away.
        }
    }

    private static boolean isWhole(Path copy) {
        try {
            return Files.readString(sumFile(copy)).equals(sum(copy));
        } catch (IOException e) {
            return false;
        }
    }

    private static String sum(Path file) throws IOException {
        var bytes = Files.readAllBytes(file);
        var crc = new CRC32();
        crc.update(bytes);
        return bytes.length + " " + Long.toHexString(crc.getValue());
    }

    /** Another one as soon as a mod is added, removed or replaced, or Roxy's settings or the game's files change. */
    private static String key(Path voxy) throws IOException, NoSuchAlgorithmException {
        if (!voxy.toAbsolutePath().startsWith(Settings.MODS)) throw new IOException("Voxy is not in the folder mods");
        var parts = new ArrayList<String>();
        parts.add(voxy.getFileName().toString());
        for (var name : PROPERTIES) parts.add(name + "=" + System.getProperty(name));
        var mods = new ArrayList<Path>();
        // Voxy itself always counts, also when it is in a folder below.
        mods.add(voxy);
        try (DirectoryStream<Path> files = Files.newDirectoryStream(Settings.MODS, "*.jar")) {
            files.forEach(mods::add);
        }
        mods.sort(null);
        for (var mod : mods) {
            var facts = Files.readAttributes(mod, BasicFileAttributes.class);
            parts.add(mod.getFileName() + " " + facts.size() + " " + facts.lastModifiedTime().toMillis());
        }
        var digest = MessageDigest.getInstance("SHA-256");
        for (var part : parts) {
            digest.update(part.getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
        }
        var settings = Settings.GAME.resolve("config/roxy-compat.json");
        if (Files.isRegularFile(settings)) digest.update(Files.readAllBytes(settings));
        return HexFormat.of().formatHex(digest.digest(), 0, 10);
    }
}
