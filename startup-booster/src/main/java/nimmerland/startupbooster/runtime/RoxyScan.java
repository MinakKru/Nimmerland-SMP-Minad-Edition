package nimmerland.startupbooster.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import nimmerland.shared.Log;

/**
 * Roxy collects the names of all packages and modules that the mods bring along. For that it reads every mod file and
 * unpacks all jars inside it, one file after the other. Here Roxy's own method reads several files at the same time,
 * each into sets of its own. The main thread then only puts them together, and their order makes no difference.
 */
public final class RoxyScan {
    private record Found(Set<String> packages, Set<String> modules) {}

    /** Only the main thread uses this and the two numbers below. */
    private static final Map<Path, Future<Found>> STARTED = new HashMap<>();
    private static int files;
    private static long waited;
    private static Method filePath;

    private RoxyScan() {}

    /**
     * In place of {@code mods.iterator()} in scanMods.
     *
     * @param read Roxy's method collectProvidedFromPath
     */
    public static Iterator<?> begin(List<?> mods, MethodHandle read) {
        STARTED.clear();
        waited = 0;
        try {
            int threads = Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 1, 6);
            var pool = Executors.newFixedThreadPool(threads, work -> {
                var thread = new Thread(work, "Nimmerland Startup Booster scan");
                thread.setDaemon(true);
                return thread;
            });
            try {
                for (var mod : mods) {
                    var path = path(mod);
                    if (!isRead(path) || STARTED.containsKey(path)) continue;
                    STARTED.put(path, pool.submit(() -> read(path, read)));
                }
            } finally {
                pool.shutdown();
            }
        } catch (Throwable t) {
            Log.write("roxy-scan: left to Roxy: " + t);
        }
        files = STARTED.size();
        return mods.iterator();
    }

    /** In place of {@code collectProvidedFromPath(path, packages, modules)} in collectProvided. */
    public static void provide(Path path, Set<String> packages, Set<String> modules, MethodHandle read)
            throws Throwable {
        var started = STARTED.remove(path);
        var found = started == null ? null : await(started);
        if (found == null) {
            read.invokeExact(path, packages, modules);
        } else {
            packages.addAll(found.packages);
            modules.addAll(found.modules);
        }
        if (started != null && STARTED.isEmpty()) {
            Log.write("roxy-scan: read " + files + " mod files, Roxy waited " + waited / 1_000_000 + " ms for them");
        }
    }

    private static Found read(Path path, MethodHandle read) throws Exception {
        var found = new Found(new HashSet<>(), new HashSet<>());
        try {
            read.invokeExact(path, found.packages, found.modules);
        } catch (Throwable t) {
            throw new ExecutionException(t);
        }
        return found;
    }

    /** What was found in a file, or null if Roxy has to read it itself. */
    private static Found await(Future<Found> started) {
        long start = System.nanoTime();
        try {
            return started.get();
        } catch (ExecutionException e) {
            Log.write("roxy-scan: a file is left to Roxy: " + e.getCause());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            waited += System.nanoTime() - start;
        }
    }

    /** Roxy leaves out the files that it has made itself. A file inside another one stays with the main thread. */
    private static boolean isRead(Path path) {
        if (path == null || path.getFileName() == null || path.getFileSystem() != FileSystems.getDefault()) return false;
        var name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return !name.startsWith("roxy-patched-voxy-") && !name.startsWith("roxy-metadata-");
    }

    /** {@code IModFile.getFilePath()}. This class cannot see NeoForge's classes, so it has to look for the method. */
    private static Path path(Object mod) throws ReflectiveOperationException {
        if (filePath == null || !filePath.getDeclaringClass().isInstance(mod)) filePath = findFilePath(mod);
        return (Path) filePath.invoke(mod);
    }

    private static Method findFilePath(Object mod) throws NoSuchMethodException {
        for (Class<?> type = mod.getClass(); type != null; type = type.getSuperclass()) {
            for (var parent : type.getInterfaces()) {
                if (parent.getName().equals("net.neoforged.neoforgespi.locating.IModFile")) {
                    return parent.getMethod("getFilePath");
                }
            }
        }
        throw new NoSuchMethodException(mod.getClass() + " is no IModFile");
    }
}
