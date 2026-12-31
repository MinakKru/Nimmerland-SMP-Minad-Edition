package nimmerland.startupbooster.runtime;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;
import java.util.zip.ZipFile;
import nimmerland.shared.Log;

/**
 * Many mods carry other jars inside them. Java unpacks such a jar into memory each time somebody opens it, and while
 * the mods are being found that happens several times for each. Here it is unpacked once, by side threads that start
 * together with the game, and everybody gets the same bytes. Java only reads them.
 */
public final class JarCache {
    private static final Map<String, byte[]> JARS = new ConcurrentHashMap<>();
    private static final AtomicInteger REUSED = new AtomicInteger();
    private static volatile boolean active;

    private JarCache() {}

    /** From now on jars inside zip files are shared, and those inside the mods are unpacked ahead of time. */
    public static void begin() {
        active = true;
        var mods = Settings.MODS.toFile().listFiles((folder, name) -> isJar(name));
        if (mods == null) return;
        var next = new AtomicInteger();
        int threads = Math.min(3, Runtime.getRuntime().availableProcessors() - 2);
        for (int i = 0; i < threads; i++) {
            var thread = new Thread(() -> unpack(mods, next), "Nimmerland Startup Booster " + i);
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** All mods have been found. What nobody uses can go. */
    public static void end() {
        if (!active) return;
        active = false;
        Log.write("open-jars: unpacked " + JARS.size() + " jars inside mods once and used them " + REUSED
                + " times again");
        JARS.clear();
    }

    private static void unpack(File[] mods, AtomicInteger next) {
        for (int i; active && (i = next.getAndIncrement()) < mods.length; ) {
            try (var mod = new ZipFile(mods[i])) {
                for (var entries = mod.entries(); active && entries.hasMoreElements(); ) {
                    var entry = entries.nextElement();
                    if (!isJar(entry.getName())) continue;
                    var key = key(entry.getName(), entry.getSize(), entry.getCrc());
                    if (JARS.containsKey(key)) continue;
                    try (var in = mod.getInputStream(entry)) {
                        keep(key, in.readAllBytes(), entry.getSize(), entry.getCrc());
                    }
                }
            } catch (Throwable t) {
                // Whatever is wrong with this file, NeoForge will find it too and say so.
            }
        }
    }

    /**
     * Stands in for {@code in.readAllBytes()} where Java opens a file inside a zip file.
     *
     * @param path    the name of the file in the zip file
     * @param changed somebody has written into the zip file, so its checksums can be old ones
     */
    public static byte[] read(InputStream in, byte[] path, long size, long crc, boolean changed) throws IOException {
        if (!active || changed) return in.readAllBytes();
        var name = new String(path, StandardCharsets.UTF_8);
        if (!isJar(name)) return in.readAllBytes();
        var key = key(name, size, crc);
        var known = JARS.get(key);
        if (known == null) return keep(key, in.readAllBytes(), size, crc);
        REUSED.incrementAndGet();
        return known;
    }

    private static byte[] keep(String key, byte[] jar, long size, long crc) {
        var sum = new CRC32();
        sum.update(jar);
        // A damaged jar stays with the one who opened it.
        if (!active || jar.length != size || sum.getValue() != crc) return jar;
        var known = JARS.putIfAbsent(key, jar);
        return known == null ? jar : known;
    }

    private static String key(String name, long size, long crc) {
        return name.substring(name.lastIndexOf('/') + 1) + '/' + size + '/' + crc;
    }

    static boolean isJar(String name) {
        return name.regionMatches(true, name.length() - 4, ".jar", 0, 4);
    }
}
