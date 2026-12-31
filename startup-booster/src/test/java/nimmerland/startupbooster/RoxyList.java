package nimmerland.startupbooster;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.ZipFile;

/**
 * Prints the list for a version of Roxy. Use it only after checking that both fixes are still right for that version.
 * {@code java src/test/java/nimmerland/startupbooster/RoxyList.java ROXY.jar} prints it, and it belongs into
 * {@code src/main/resources/nimmerland-startup-booster.roxy.txt}.
 */
public final class RoxyList {
    private static final String LOADER = "net/rasanovum/roxy/loader/";
    private static final String CLASS = ".class";

    private RoxyList() {}

    public static void main(String[] arguments) throws Exception {
        var file = Path.of(arguments[0]);
        var sha256 = MessageDigest.getInstance("SHA-256");
        System.out.print("# The code of Roxy that runs before the mods are loaded, from " + file.getFileName() + "\n");
        System.out.print("# The first 16 digits of the SHA-256 of each class file, then the class\n");
        try (var jar = new ZipFile(file.toFile())) {
            for (var name : classes(jar)) {
                var hash = HexFormat.of().formatHex(sha256.digest(read(jar, name))).substring(0, 16);
                System.out.print(hash + " " + name.substring(0, name.length() - CLASS.length()) + "\n");
            }
        }
    }

    /**
     * Everything in Roxy's package for the loader, and every other class of Roxy that this code uses, however many
     * steps away. A class whose name only stands in a text does not count: Roxy writes such names into Voxy.
     */
    private static TreeSet<String> classes(ZipFile jar) throws IOException {
        var open = new ArrayDeque<String>();
        jar.stream().map(entry -> entry.getName())
                .filter(name -> name.startsWith(LOADER) && name.endsWith(CLASS)).forEach(open::add);
        var all = new TreeSet<String>();
        while (!open.isEmpty()) {
            var name = open.remove();
            if (jar.getEntry(name) != null && all.add(name)) open.addAll(used(read(jar, name)));
        }
        return all;
    }

    /** The classes that a class file refers to, from the table of constants at its start. */
    private static List<String> used(byte[] code) throws IOException {
        var in = new DataInputStream(new ByteArrayInputStream(code));
        in.skipNBytes(8);
        int count = in.readUnsignedShort();
        var texts = new HashMap<Integer, String>();
        var classes = new ArrayList<Integer>();
        for (int i = 1; i < count; i++) {
            int kind = in.readUnsignedByte();
            switch (kind) {
                case 1 -> texts.put(i, new String(in.readNBytes(in.readUnsignedShort()), StandardCharsets.UTF_8));
                case 7 -> classes.add(in.readUnsignedShort());
                case 8, 16, 19, 20 -> in.skipNBytes(2);
                case 15 -> in.skipNBytes(3);
                case 5, 6 -> {
                    // A long or a double takes two places in the table.
                    in.skipNBytes(8);
                    i++;
                }
                default -> in.skipNBytes(4);
            }
        }
        // An array of a class is written as [Lname;
        return classes.stream().map(texts::get).map(name -> name.replaceAll("^\\[+L|;$", "") + CLASS).toList();
    }

    private static byte[] read(ZipFile jar, String name) throws IOException {
        try (var in = jar.getInputStream(jar.getEntry(name))) {
            return in.readAllBytes();
        }
    }
}
