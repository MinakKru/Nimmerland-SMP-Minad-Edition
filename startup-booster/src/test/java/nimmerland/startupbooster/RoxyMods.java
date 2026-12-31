package nimmerland.startupbooster;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Makes mod files with everything that Roxy looks at: classes, names of modules, jars inside jars, and damage. */
final class RoxyMods {
    private RoxyMods() {}

    static List<Path> write(Path folder) throws IOException {
        Files.createDirectories(folder);
        var library = TestJars.jar(files("lib/one/A.class", "", "lib/two/B.class", "", "META-INF/MANIFEST.MF",
                "Manifest-Version: 1.0\nAutomatic-Module-Name: library\n\n"));
        var paths = new ArrayList<Path>();

        var plain = files("mod/plain/A.class", "", "mod/plain/B.class", "", "NoPackage.class", "", "text.txt", "text",
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nAutomatic-Module-Name:  plain \n\n",
                "META-INF/versions/21/mod/newer/C.class", "");
        paths.add(Files.write(folder.resolve("plain.jar"), TestJars.jar(plain)));

        var module = files("mod/module/A.class", "");
        module.put("module-info.class", moduleInfo("java.logging"));
        module.put("META-INF/versions/9/module-info.class", moduleInfo("java.sql"));
        paths.add(Files.write(folder.resolve("module.jar"), TestJars.jar(module)));

        // Jars inside jars, one listed, one not listed, one listed but missing, and more of them than Roxy goes down.
        var deep = library;
        for (int i = 6; i > 0; i--) {
            var around = files("deep/level" + i + "/A.class", "");
            around.put("META-INF/jarjar/next.jar", deep);
            deep = TestJars.jar(around);
        }
        var holder = files("mod/holder/A.class", "", "META-INF/jarjar/metadata.json", "{\"jars\": [{\"path\": "
                + "\"libs/listed.jar\"}, {\"path\": \"META-INF/jarjar/missing.jar\"}]}");
        holder.put("libs/listed.jar", TestJars.jar(files("listed/A.class", "")));
        holder.put("libs/unlisted.jar", TestJars.jar(files("unlisted/A.class", "")));
        holder.put("META-INF/jarjar/deep.JAR", deep);
        holder.put("META-INF/jarjar/damaged.jar", "This is not a zip file.".getBytes(StandardCharsets.UTF_8));
        paths.add(Files.write(folder.resolve("holder.jar"), TestJars.jar(holder)));

        // Roxy keeps what it has found in a file before the damage.
        var cut = TestJars.jar(files("cut/first/A.class", "", "cut/second/B.class", ""));
        var half = files("mod/half/A.class", "");
        half.put("META-INF/jarjar/half.jar", Arrays.copyOf(cut, cut.length / 3));
        paths.add(Files.write(folder.resolve("half.jar"), TestJars.jar(half)));
        paths.add(Files.write(folder.resolve("damaged.jar"), "This is not a zip file.".getBytes()));
        paths.add(folder.resolve("missing.jar"));
        paths.add(null);

        var open = folder.resolve("open-folder");
        for (var file : files("mod/open/A.class", "", "META-INF/MANIFEST.MF",
                "Manifest-Version: 1.0\nAutomatic-Module-Name: open\n\n").entrySet()) {
            Files.createDirectories(open.resolve(file.getKey()).getParent());
            Files.write(open.resolve(file.getKey()), file.getValue());
        }
        Files.createDirectories(open.resolve("META-INF/jarjar"));
        Files.write(open.resolve("META-INF/jarjar/inside.jar"), library);
        paths.add(open);

        // A mod inside another file. It stays open, as in the game.
        var outer = files();
        outer.put("inner.jar", TestJars.jar(files("mod/inner/A.class", "")));
        Files.write(folder.resolve("outer.jar"), TestJars.jar(outer));
        paths.add(FileSystems.newFileSystem(URI.create("jar:" + folder.resolve("outer.jar").toUri()), Map.of())
                .getPath("/inner.jar"));

        // Voxy as Roxy has changed it. Its libraries lose what the mods bring along, and its own classes do not count.
        var voxy = files("fabric.mod.json", "{\"id\": \"voxy\", \"jars\": [{\"file\": \"META-INF/jars/part.jar\"}, "
                + "{\"file\": \"META-INF/jars/whole.jar\"}, {\"file\": \"META-INF/jars/known.jar\"}]}",
                "me/cortex/voxy/A.class", "");
        voxy.put("META-INF/roxy-jars/part.jar", TestJars.jar(files("lib/one/A.class", "", "lib/three/C.class", "",
                "mod/plain/A.class", "", "mod/inner/A.class", "", "me/cortex/voxy/B.class", "")));
        voxy.put("META-INF/roxy-jars/whole.jar", TestJars.jar(files("whole/A.class", "")));
        voxy.put("META-INF/roxy-jars/known.jar", library);
        paths.add(Files.write(folder.resolve("roxy-patched-voxy-1.jar"), TestJars.jar(voxy)));
        paths.add(paths.get(0));
        return paths;
    }

    /** Names and texts, in turns. */
    private static Map<String, byte[]> files(String... namesAndTexts) {
        var files = new LinkedHashMap<String, byte[]>();
        for (int i = 0; i < namesAndTexts.length; i += 2) {
            files.put(namesAndTexts[i], namesAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
        }
        return files;
    }

    /** The description of one of Java's own modules. */
    private static byte[] moduleInfo(String module) throws IOException {
        return Files.readAllBytes(FileSystems.getFileSystem(URI.create("jrt:/")).getPath("modules", module,
                "module-info.class"));
    }
}
