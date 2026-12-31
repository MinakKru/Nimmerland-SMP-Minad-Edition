package nimmerland.clientperformance;

import com.cobbledex.MaterialFormPolicy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import nimmerland.shared.Log;

/**
 * Keeps Java busy with two methods, once with the rule of {@link LightCompile} and once without it. The first method
 * has a name from its list. Java prints each method that it compiles, and with how much effort: 4 is the most, 1 to 3
 * are quick.
 */
public final class LightCompileTest {
    private static final String LISTED = "com.cobbledex.MaterialFormPolicy::decisionFor";
    private static final String OTHER = "nimmerland.clientperformance.LightCompileTest::other";

    private LightCompileTest() { }

    public static void main(String[] arguments) throws Exception {
        if (arguments.length > 0) {
            work(arguments[0].equals("with"));
            return;
        }
        var plain = start("without");
        var changed = start("with");
        check("without the rule, Java compiles both methods with the most effort",
                isCompiled(plain, "4", LISTED) && isCompiled(plain, "4", OTHER));
        check("a very long method is only compiled the quick way",
                isCompiled(changed, "[1-3]", LISTED) && !isCompiled(changed, "4", LISTED));
        check("every other method is compiled as before", isCompiled(changed, "4", OTHER));
        check("the results are the same", !result(plain).isEmpty() && result(plain).equals(result(changed)));
    }

    /** What the two Java processes do. */
    private static void work(boolean withRule) throws Exception {
        if (withRule) {
            var log = Path.of("logs", Settings.NAME + ".log");
            Files.deleteIfExists(log);
            Log.begin(Settings.NAME);
            LightCompile.begin();
            for (int i = 0; i < 100 && (Files.notExists(log) || Files.size(log) == 0); i++) Thread.sleep(100);
            System.out.print(Files.readString(log));
        }
        long number = 1;
        for (int i = 0; i < 20_000; i++) number = other(MaterialFormPolicy.decisionFor(number));
        System.out.println("result " + number);
    }

    private static long other(long number) {
        for (int i = 0; i < 1000; i++) number = number * 17 + i;
        return number;
    }

    private static String start(String how) throws Exception {
        var output = Path.of("output-" + how + ".txt");
        var command = List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xbatch",
                "-XX:+PrintCompilation", "-cp", System.getProperty("java.class.path"),
                LightCompileTest.class.getName(), how);
        int exit = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(output.toFile()).start()
                .waitFor();
        check("the program " + how + " the rule runs", exit == 0);
        return Files.readString(output, StandardCharsets.ISO_8859_1);
    }

    private static boolean isCompiled(String output, String effort, String method) {
        var line = Pattern.compile("(?m)^ *\\d+ +\\d+ [%sbn! ]* " + effort + " +" + Pattern.quote(method) + " ");
        return line.matcher(output).find();
    }

    private static String result(String output) {
        return String.join("\n", output.lines().filter(line -> line.startsWith("result ")).toList());
    }

    private static void check(String what, boolean good) {
        System.out.println((good ? "passed: " : "FAILED: ") + what);
        if (!good) throw new AssertionError(what);
    }
}
