package nimmerland.startupbooster;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * Starts small programs in Java processes of their own, without the agent and with it, and compares what they print.
 * Every program gets a new folder below the current one.
 *
 * <p>Arguments: the finished JAR, and for the test of the game's classes their class path.
 */
public final class StartupBoosterTest {
    private static final String LOG = "logs/nimmerland-startup-booster.log";
    private static final String SETTINGS = "config/nimmerland-startup-booster.properties";
    private static final Set<String> ALL =
            Set.of("mixin-names", "module-linking", "open-jars", "roxy-scan", "voxy-patch-cache");
    private static final String ROXY = "net.rasanovum.roxy.loader.";
    private static final String[] GAME_CLASSES = {
        ROXY + "RoxyDependencyLocator", ROXY + "RoxyFabricModReader",
        "org.sinytra.connector.locator.FabricModsDiscoverer", "org.spongepowered.asm.util.Bytecode"
    };

    private static final List<Callable<Void>> TESTS = new ArrayList<>();
    private static final Set<String> FAILED = new TreeSet<>();
    private static Path agent;

    private StartupBoosterTest() {}

    static final class OtherCode {
        public static void main(String[] arguments) throws Exception {
            try (var in = OtherCode.class.getResourceAsStream("ZipProgram.class")) {
                System.out.println(new ZipFileSystemEdit().apply(in.readAllBytes()) == null);
            }
        }
    }

    /** For the tests of the settings, where the agent starts and nothing else happens. */
    static final class Nothing {
        public static void main(String[] arguments) {}
    }

    public static void main(String[] arguments) throws Exception {
        agent = Path.of(arguments[0]).toAbsolutePath();
        if (arguments.length == 1) {
            test(StartupBoosterTest::modules);
            test(StartupBoosterTest::zips);
            test(StartupBoosterTest::voxyCache);
            test(StartupBoosterTest::elsewhere);
            test(StartupBoosterTest::formerMod);
            test(() -> {
                var run = new Run("other-code");
                run.options.addAll(List.of("--add-exports", "java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED"));
                run.start(OtherCode.class);
                check("code that is not as expected stays as it is", run.output.strip().equals("true"), run);
            });
            settings();
        } else {
            gameClasses(arguments[1]);
        }
        try (var pool = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2))) {
            pool.invokeAll(TESTS);
        }
        if (FAILED.isEmpty()) System.out.println("All tests passed.");
        else throw new AssertionError(FAILED.size() + " tests failed: " + FAILED);
    }

    private interface Test {
        void run() throws Exception;
    }

    private static void test(Test test) {
        TESTS.add(() -> {
            try {
                test.run();
            } catch (Exception e) {
                e.printStackTrace(System.out);
                check("a test that ended with " + e, false, "");
            }
            return null;
        });
    }

    private static synchronized void check(String what, boolean good, Object details) {
        System.out.println((good ? "passed: " : "FAILED: ") + what);
        if (good) return;
        FAILED.add(what);
        var text = String.valueOf(details);
        System.out.println(text.substring(0, Math.min(text.length(), 4000)));
    }

    private static void modules() throws Exception {
        var plain = new Run("modules-plain").start(ModuleProgram.class);
        var changed = new Run("modules").withAgent().start(ModuleProgram.class);
        check("Java links modules as before (big set: " + plain.errors.strip() + " ms, now "
                + changed.errors.strip() + " ms)", plain.output.length() > 100_000
                && plain.output.equals(changed.output) && changed.log.contains(" links added in "), changed);
    }

    private static void zips() throws Exception {
        var plain = new Run("zips-plain");
        var changed = new Run("zips").withAgent();
        var off = new Run("zips-off").withAgent().file(SETTINGS, "open-jars=false\n");
        for (var run : List.of(plain, changed, off)) TestJars.write(run.folder.resolve("mods"));
        for (var run : List.of(plain, changed, off)) run.start(ZipProgram.class);
        check("zip files behave as before (" + plain.output.lines().count() + " results)",
                plain.output.lines().count() > 2000 && plain.output.equals(changed.output),
                difference(plain.output, changed.output) + changed);
        var used = changed.log.lines().filter(line -> line.contains(" times again")).findFirst().orElse("");
        check("jars inside jars are shared", used.matches(".* unpacked \\d+ jars .* them \\d{3,} times again"), used);
        check("switched off, zip files stay as they are", plain.output.equals(off.output)
                && !off.log.contains("open-jars"), difference(plain.output, off.output) + off);
    }

    private static String roxyAnswers(Run run) {
        return String.join("\n", run.output.lines().filter(line -> line.startsWith("Roxy: ")).toList());
    }

    private static String difference(String expected, String found) {
        var left = expected.lines().toList();
        var right = found.lines().toList();
        for (int i = 0; i < Math.min(left.size(), right.size()); i++) {
            if (!left.get(i).equals(right.get(i))) return left.get(i) + "\n" + right.get(i) + "\n";
        }
        return left.size() + " and " + right.size() + " lines\n";
    }

    private static void voxyCache() throws Exception {
        var run = new Run("voxy-cache").start(VoxyCacheProgram.class);
        check("the kept copy of Voxy (" + run.output.lines().count() + " steps)",
                run.exit == 0 && run.output.lines().count() > 20 && !run.output.contains("FAILED"), run);
    }

    /** Started in a folder that is no game, for example when a launcher tests Java. */
    private static void elsewhere() throws Exception {
        var run = new Run("elsewhere").withAgent();
        Files.delete(run.folder.resolve("mods"));
        Files.delete(run.folder.resolve("config"));
        run.start(Nothing.class);
        try (var files = Files.list(run.folder)) {
            check("outside a game folder nothing happens", files.count() == 0 && run.isQuiet(), run);
        }
    }

    /** The mod that this one has replaced is a Java agent too, and Java starts both if both are in the arguments. */
    private static void formerMod() throws Exception {
        var run = new Run("former-mod").withAgent();
        var name = "nimmerland/startboost/Start.class";
        try (var in = StartupBoosterTest.class.getResourceAsStream("/" + name)) {
            Files.write(run.folder.resolve("former.jar"), TestJars.jar(Map.of(name, in.readAllBytes())));
        }
        run.options.add("-Xbootclasspath/a:former.jar");
        run.start(Nothing.class);
        check("beside the former mod, every fix is off", run.isQuiet() && run.log.lines().count() == 2
                && run.log.contains("Every fix is off: Nimmerland Start Boost"), run);
    }

    private static void settings() {
        setting("no file", null, ALL);
        setting("an empty file", "", ALL);
        setting("all=false", "all=false\n", Set.of());
        setting("all=false and two by name", "all=false\nroxy-scan=true\nopen-jars=true\n",
                Set.of("roxy-scan", "open-jars"));
        setting("all=true and one by name", "all=true\nroxy-scan=0\n", without(ALL, "roxy-scan"));
        setting("off, no and 0", "module-linking=OFF \nroxy-scan = no\nmixin-names=0\n",
                without(ALL, "module-linking", "roxy-scan", "mixin-names"));
        setting("a byte order mark", "\uFEFFmodule-linking=false\n", without(ALL, "module-linking"));
        setting("no line end", "module-linking=false", without(ALL, "module-linking"));
        setting("a line that is broken", "module-linking=true\npath=C:\\users\n", Set.of());
        setting("all off in the command", null, Set.of(), "-Dnimmerland-startup-booster.all=false");
        setting("the command wins", "mixin-names=true\n", without(ALL, "mixin-names"),
                "-Dnimmerland-startup-booster.mixin-names=false");
        setting("one off in the command", null, without(ALL, "mixin-names"),
                "-Dnimmerland-startup-booster.mixin-names=false");
        test(() -> {
            var run = new Run("utf-16").withAgent();
            Files.write(run.folder.resolve(SETTINGS), "module-linking=false\n".getBytes(StandardCharsets.UTF_16));
            run.start(Nothing.class);
            check("settings: UTF-16 switches everything off", run.switchedOn().isEmpty(), run);
        });
        test(() -> {
            var run = new Run("windows-1252").withAgent();
            Files.write(run.folder.resolve(SETTINGS),
                    "# Pok\u00E9mon\nmodule-linking=false\n".getBytes(StandardCharsets.ISO_8859_1));
            var first = run.start(Nothing.class).switchedOn();
            check("settings: a letter of another encoding does no harm", first.equals(without(ALL, "module-linking"))
                    && run.start(Nothing.class).switchedOn().equals(first) && run.isQuiet(), run);
        });
    }

    private static Set<String> without(Set<String> fixes, String... these) {
        var others = new TreeSet<>(fixes);
        List.of(these).forEach(others::remove);
        return others;
    }

    private static void setting(String what, String file, Set<String> expected, String... options) {
        test(() -> {
            var run = new Run("settings-" + what.replaceAll("\\W", "-")).withAgent();
            run.options.addAll(List.of(options));
            if (file != null) run.file(SETTINGS, file);
            var first = run.start(Nothing.class).switchedOn();
            var written = Files.readString(run.folder.resolve(SETTINGS));
            // What the first start has added to the file must not change anything.
            var second = run.start(Nothing.class).switchedOn();
            // A file that Java cannot read stays as it is.
            boolean complete = file != null && file.contains("C:") ? written.equals(file)
                    : Stream.concat(ALL.stream(), Stream.of("all"))
                            .allMatch(it -> written.replace(" ", "").contains(it + "="));
            check("settings: " + what, first.equals(expected) && second.equals(expected) && run.isQuiet()
                    && complete && written.startsWith(file == null ? "# " : file)
                    && written.equals(Files.readString(run.folder.resolve(SETTINGS))), run + written);
        });
    }

    private static void gameClasses(String classPath) {
        test(() -> {
            var plain = new Run("game-plain").withGame(classPath).start(GameClassesProgram.class, GAME_CLASSES);
            var run = new Run("game").withGame(classPath).withAgent().start(GameClassesProgram.class, GAME_CLASSES);
            check("Java accepts the changed classes", run.output.lines().filter(line -> line.startsWith("loaded "))
                    .count() == GAME_CLASSES.length, run);
            for (var name : GAME_CLASSES) check("changed: " + name, run.log.contains(": changed " + name), run.log);
            check("Mixin's names are right", run.output.contains("\nthe names of instructions are the same"), run);
            var answers = roxyAnswers(run);
            check("Roxy finds and makes the same (" + answers.lines().count() + " answers)",
                    run.log.contains("roxy-scan: read ") && !run.log.contains("left to Roxy")
                    && !run.output.contains("FAILED") && answers.contains("lib/three/C.class")
                    && answers.equals(roxyAnswers(plain)), difference(plain.output, run.output) + run);
            check("Connector's answers stay the same", answers(plain).size() == 2
                    && answers(plain).equals(answers(run)), plain + "\n" + run);
            check("Connector leaves nothing open", plain.output.contains("left open: 2")
                    && run.output.contains("left open: 0"), plain + "\n" + run);
        });
        for (var name : List.of("loader/RoxyJarContents", "loader/RoxyFabricModReader", "core/RoxyIrisSamplerPatch")) {
            test(() -> {
                var run = new Run("other-roxy-" + name.replace('/', '-')).withAgent();
                var other = run.folder.resolve("other-roxy.jar");
                changeOneByte(roxy(classPath), other, name);
                run.withGame(classPath.replace(roxy(classPath).toString(), other.toString()))
                        .start(GameClassesProgram.class, GAME_CLASSES[0], GAME_CLASSES[1]);
                check("another version of Roxy stays as it is (" + name + ")", run.log.contains(name.replace('/', '.')
                        + " is not the tested one") && run.log.contains("roxy-scan is off")
                        && run.log.contains("voxy-patch-cache is off")
                        && !run.log.contains("changed net.rasanovum"), run);
            });
        }
    }

    private static List<String> answers(Run run) {
        return run.output.lines().filter(line -> line.contains("is a Fabric mod")).toList();
    }

    private static Path roxy(String classPath) throws IOException {
        for (var part : classPath.split(File.pathSeparator)) {
            if (!part.endsWith(".jar")) continue;
            try (var jar = new ZipFile(part)) {
                if (jar.getEntry("net/rasanovum/roxy/loader/RoxyDependencyLocator.class") != null) return Path.of(part);
            }
        }
        throw new IllegalStateException("Roxy is missing");
    }

    /** Copies Roxy's own classes and changes the last byte of one of them. */
    private static void changeOneByte(Path roxy, Path other, String name) throws IOException {
        var files = new HashMap<String, byte[]>();
        try (var jar = new ZipFile(roxy.toFile())) {
            for (var entry : jar.stream().filter(file -> file.getName().startsWith("net/rasanovum/")).toList()) {
                try (var in = jar.getInputStream(entry)) {
                    files.put(entry.getName(), in.readAllBytes());
                }
            }
        }
        var bytes = files.get("net/rasanovum/roxy/" + name + ".class");
        bytes[bytes.length - 1] ^= 1;
        Files.write(other, TestJars.jar(files));
    }

    /** One program in a process and a folder of its own. */
    private static final class Run {
        final Path folder;
        final List<String> options = new ArrayList<>();
        String classPath = System.getProperty("java.class.path");
        String output = "";
        String errors = "";
        String log = "";
        int exit = -1;

        Run(String name) throws IOException {
            folder = Path.of(name).toAbsolutePath();
            if (Files.exists(folder)) {
                try (var files = Files.walk(folder)) {
                    for (var file : files.sorted(Comparator.reverseOrder()).toList()) {
                        file.toFile().setWritable(true);
                        Files.delete(file);
                    }
                }
            }
            Files.createDirectories(folder.resolve("mods"));
            Files.createDirectory(folder.resolve("config"));
        }

        Run withAgent() {
            options.add("-javaagent:" + agent);
            return this;
        }

        /** Gives the program the game's classes too, with the same rights as in the game. */
        Run withGame(String game) {
            // This project has a stand-in for a class of NeoForge, so the real ones come first.
            classPath = game + File.pathSeparator + classPath;
            options.addAll(List.of("--add-opens", "java.base/java.util.jar=ALL-UNNAMED",
                    "--add-opens", "java.base/java.lang.invoke=ALL-UNNAMED",
                    "--add-exports", "java.base/sun.security.util=ALL-UNNAMED"));
            return this;
        }

        Run file(String name, String text) throws IOException {
            Files.writeString(folder.resolve(name), text);
            return this;
        }

        Run start(Class<?> program, String... arguments) throws Exception {
            var command = new ArrayList<String>();
            command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            command.addAll(options);
            command.addAll(List.of("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", classPath,
                    program.getName()));
            command.addAll(Arrays.asList(arguments));
            var outputFile = Files.createTempFile(folder.getParent(), "output", ".txt");
            var errorFile = Files.createTempFile(folder.getParent(), "errors", ".txt");
            var builder = new ProcessBuilder(command).directory(folder.toFile())
                    .redirectOutput(outputFile.toFile()).redirectError(errorFile.toFile());
            // Java mentions these in its errors, and they could change what is compared.
            builder.environment().keySet().removeAll(Set.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"));
            var process = builder.start();
            boolean ended = process.waitFor(2, TimeUnit.MINUTES);
            exit = ended ? process.exitValue() : process.destroyForcibly().waitFor();
            output = withoutNote(Files.readString(outputFile));
            errors = withoutNote(Files.readString(errorFile));
            Files.delete(outputFile);
            Files.delete(errorFile);
            var path = folder.resolve(LOG);
            log = Files.exists(path) ? Files.readString(path) : "";
            return this;
        }

        /** Some builds of Java write a harmless line when a file is added to the boot class path. */
        private static String withoutNote(String text) {
            return text.replaceAll("(?m)^.*Sharing is only supported for boot loader classes.*\\R", "");
        }

        Set<String> switchedOn() {
            var before = "Switched on: ";
            var line = log.lines().filter(text -> text.contains(before)).findFirst().orElse(before + "no such line");
            var names = new TreeSet<>(List.of(line.substring(line.indexOf(before) + before.length()).split(", ")));
            names.remove("nothing");
            return names;
        }

        boolean isQuiet() {
            return exit == 0 && output.isEmpty() && errors.isEmpty();
        }

        @Override
        public String toString() {
            return "exit code " + exit + "\n--- log\n" + log + "--- errors\n" + errors + "--- output\n" + output;
        }
    }
}
