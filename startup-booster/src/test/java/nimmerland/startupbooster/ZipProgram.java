package nimmerland.startupbooster;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.zip.ZipException;

/**
 * Opens, reads and changes jars through Java's zip file system and prints what happens. {@link StartupBoosterTest}
 * runs it with and without the agent, and both have to print the same.
 */
public final class ZipProgram {
    private static final Path MODS = Path.of("mods");
    private static final String INNER = "META-INF/jarjar/one.jar";
    private static final byte[] FRESH = "new ".repeat(1000).getBytes();

    private ZipProgram() {}

    private interface Action {
        Object run() throws Exception;
    }

    public static void main(String[] arguments) throws Exception {
        for (int round = 0; round < 3; round++) {
            for (var name : List.of("a.jar", "b.jar")) readAll(round + " " + name, MODS.resolve(name));
        }
        sharedBytes();
        failures();
        changeJar();
        changeProtectedJar("protected.jar");
        changeProtectedJar("protected.zip");
        changeInPlace();
        changeInnerJars(true);
        changeInnerJars(false);
        manyThreads();
        // From here on, all mods have been found, and jars are no longer shared.
        Class.forName("net.neoforged.fml.ModContainer");
        readAll("afterwards a.jar", MODS.resolve("a.jar"));
        print("still in memory", () -> {
            var jars = nimmerland.startupbooster.runtime.JarCache.class.getDeclaredField("JARS");
            jars.setAccessible(true);
            return ((java.util.Map<?, ?>) jars.get(null)).size();
        });
    }

    private static void print(String what, Action action) {
        String result;
        try {
            result = String.valueOf(action.run());
        } catch (Exception | Error e) {
            result = e.getClass().getSimpleName();
        }
        System.out.println(what + ": " + result);
    }

    private static String describe(byte[] bytes) {
        return bytes.length + " bytes " + Long.toHexString(TestJars.sum(bytes));
    }

    /** Everything in a jar, and everything in the jars inside it. */
    private static void readAll(String title, Path jar) throws IOException {
        FileSystem opened;
        try {
            opened = FileSystems.newFileSystem(jar);
        } catch (ZipException e) {
            System.out.println(title + " is no zip file");
            return;
        }
        try (var zip = opened; var walk = Files.walk(zip.getPath("/"))) {
            for (var file : walk.filter(Files::isRegularFile).sorted().toList()) {
                var name = title + " " + file;
                print(name, () -> Files.size(file) + ", " + describe(Files.readAllBytes(file)));
                print(name + " as a stream", () -> {
                    try (var in = Files.newInputStream(file)) {
                        return describe(in.readAllBytes());
                    }
                });
                if (file.toString().toLowerCase(Locale.ROOT).endsWith(".jar")) readAll(name, file);
            }
        }
    }

    private static void sharedBytes() throws IOException {
        try (var zip = FileSystems.newFileSystem(MODS.resolve("a.jar"));
                var first = Files.newByteChannel(zip.getPath(INNER));
                var second = Files.newByteChannel(zip.getPath(INNER))) {
            print("write into a jar that is being read", () -> first.write(ByteBuffer.wrap(FRESH)));
            print("cut it off", () -> first.truncate(5));
            first.position(5);
            second.position(7);
            first.close();
            var part = ByteBuffer.allocate(20);
            second.read(part);
            print("the second reader", () -> second.size() + " " + second.position() + " "
                    + Arrays.toString(part.array()));
        }
    }

    private static void failures() throws IOException {
        try (var zip = FileSystems.newFileSystem(MODS.resolve("a.jar"))) {
            for (var name : List.of("missing.jar", "folder.jar", "empty.jar", ".jar")) {
                print("read " + name, () -> describe(Files.readAllBytes(zip.getPath(name))));
                print("open " + name, () -> FileSystems.newFileSystem(zip.getPath(name)));
            }
        }
        for (var name : List.of("missing.jar", "no-zip.jar", "folder.jar")) {
            print("open " + name + " on the disk", () -> FileSystems.newFileSystem(MODS.resolve(name)));
        }
    }

    private static void changeJar() throws IOException {
        var jar = Files.copy(MODS.resolve("b.jar"), Path.of("changed.jar"));
        try (var zip = FileSystems.newFileSystem(jar)) {
            print("read-only", zip::isReadOnly);
            Files.write(zip.getPath("libs/one.jar"), FRESH);
            Files.write(zip.getPath("new.jar"), FRESH);
            Files.delete(zip.getPath("text.txt"));
            print("changed jar inside", () -> describe(Files.readAllBytes(zip.getPath("libs/one.jar"))));
            print("read-only after a change", zip::isReadOnly);
        }
        readAll("changed", jar);
    }

    private static void changeProtectedJar(String name) throws IOException {
        var jar = Files.copy(MODS.resolve("b.jar"), Path.of(name));
        jar.toFile().setWritable(false);
        try (var zip = FileSystems.newFileSystem(jar)) {
            print("protected: read-only", zip::isReadOnly);
            print("protected: may be written to", () -> Files.isWritable(zip.getPath("text.txt")));
            print("protected: write", () -> write(zip.getPath("new.txt")));
            print("protected: delete", () -> Files.deleteIfExists(zip.getPath("text.txt")));
        }
        print("protected: afterwards", () -> describe(Files.readAllBytes(jar)));
        jar.toFile().setWritable(true);
    }

    /** New bytes of the same length. Java keeps the old checksum in its table in this case. */
    private static void changeInPlace() throws IOException {
        var jar = Files.copy(MODS.resolve("a.jar"), Path.of("in-place.jar"));
        try (var zip = FileSystems.newFileSystem(jar)) {
            var inner = zip.getPath("META-INF/jarjar/stored.JAR");
            var bytes = Files.readAllBytes(inner);
            for (int i = 100; i < bytes.length; i++) bytes[i] ^= 1;
            print("write in place", () -> {
                try (var channel = Files.newByteChannel(inner, StandardOpenOption.WRITE)) {
                    return channel.write(ByteBuffer.wrap(bytes));
                }
            });
            print("read in place", () -> describe(Files.readAllBytes(inner)));
        }
    }

    private static void changeInnerJars(boolean writable) throws IOException {
        var jar = Files.copy(MODS.resolve("a.jar"), Path.of("inner-" + writable + ".jar"));
        jar.toFile().setWritable(writable);
        var title = "inner, " + (writable ? "ordinary" : "protected") + ": ";
        for (var way : List.of("look", "write", "delete")) {
            try (var outer = FileSystems.newFileSystem(jar)) {
                var inner = FileSystems.newFileSystem(outer.getPath(INNER));
                print(title + way + " read-only", () -> outer.isReadOnly() + " " + inner.isReadOnly() + " "
                        + Files.isWritable(inner.getPath("0.txt")) + " "
                        + Files.getFileStore(inner.getPath("0.txt")).isReadOnly());
                if (way.equals("write")) print(title + way, () -> write(inner.getPath("new.txt")));
                if (way.equals("delete")) print(title + way, () -> Files.deleteIfExists(inner.getPath("1.txt")));
                print(title + way + " close", () -> close(inner));
                print(title + way + " open again", () -> {
                    try (var again = FileSystems.newFileSystem(outer.getPath(INNER))) {
                        return Files.exists(again.getPath("new.txt")) + " " + Files.exists(again.getPath("1.txt"));
                    }
                });
                print(title + way + " read-only after the outer one is closed", () -> {
                    var late = FileSystems.newFileSystem(outer.getPath(INNER));
                    outer.close();
                    return late.isReadOnly();
                });
            }
        }
        readAll(title + "afterwards", jar);
        jar.toFile().setWritable(true);
    }

    /** With a fixed time, so that the jar around it gets the same bytes in every run. */
    private static Path write(Path file) throws IOException {
        Files.write(file, FRESH);
        var time = FileTime.fromMillis(1_000_000_000_000L);
        Files.getFileAttributeView(file, BasicFileAttributeView.class).setTimes(time, time, time);
        return file;
    }

    private static String close(FileSystem zip) throws IOException {
        zip.close();
        return "closed";
    }

    private static void manyThreads() throws Exception {
        var tasks = new ArrayList<Callable<String>>();
        for (int i = 0; i < 200; i++) {
            tasks.add(() -> {
                try (var outer = FileSystems.newFileSystem(MODS.resolve("a.jar"));
                        var inner = FileSystems.newFileSystem(outer.getPath(INNER))) {
                    return describe(Files.readAllBytes(inner.getPath("3.txt")));
                }
            });
        }
        var pool = Executors.newFixedThreadPool(8);
        try {
            for (var task : pool.invokeAll(tasks)) print("from many threads", task::get);
        } finally {
            pool.shutdown();
        }
    }
}
