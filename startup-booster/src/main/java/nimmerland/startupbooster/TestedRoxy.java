package nimmerland.startupbooster;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import nimmerland.shared.Log;

/**
 * roxy-scan and voxy-patch-cache rely on all the code that Roxy runs before the mods are loaded, not only on the two
 * classes they change. They run only if every class in the list is the one from the tested version.
 */
final class TestedRoxy {
    /** One line per class: the first 16 digits of the SHA-256 of its class file, a space, and its name. */
    private static final String LIST = "/nimmerland-startup-booster.roxy.txt";
    private static Boolean tested;

    private TestedRoxy() {}

    static synchronized boolean isIn(ClassLoader loader) {
        if (tested == null) {
            try {
                tested = compare(loader);
            } catch (Exception e) {
                Log.write("Could not check the version of Roxy: " + e);
                tested = false;
            }
        }
        return tested;
    }

    private static boolean compare(ClassLoader loader) throws Exception {
        var sha256 = MessageDigest.getInstance("SHA-256");
        try (var list = new BufferedReader(new InputStreamReader(
                TestedRoxy.class.getResourceAsStream(LIST), StandardCharsets.UTF_8))) {
            for (String line; (line = list.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                var name = line.substring(17);
                var code = read(loader, name);
                var now = code == null ? "missing"
                        : HexFormat.of().formatHex(sha256.digest(code)).substring(0, 16);
                if (line.startsWith(now)) continue;
                Log.write("In this version of Roxy, " + name.replace('/', '.') + " is not the tested one");
                return false;
            }
        }
        return true;
    }

    private static byte[] read(ClassLoader loader, String name) throws IOException {
        try (var in = loader.getResourceAsStream(name + ".class")) {
            return in == null ? null : in.readAllBytes();
        }
    }
}
