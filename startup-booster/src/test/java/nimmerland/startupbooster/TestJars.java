package nimmerland.startupbooster;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Makes the jars that {@link ZipProgram} opens. They are the same each time. */
final class TestJars {
    private TestJars() {}

    static void write(Path mods) throws IOException {
        var random = new Random(5);
        var texts = new LinkedHashMap<String, byte[]>();
        for (int i = 0; i < 60; i++) texts.put(i + ".txt", text(random, i));
        var one = jar(texts);
        var other = jar(Map.of("3.txt", bytes("another 3")));

        var a = new LinkedHashMap<String, byte[]>();
        a.put("META-INF/jarjar/one.jar", one);
        a.put("META-INF/jarjar/stored.JAR", one);
        a.put("META-INF/jarjar/deep.jar", jar(Map.of("META-INF/jarjar/one.jar", one)));
        a.put("folder.jar/", new byte[0]);
        a.put("folder.jar/file.txt", bytes("in a folder"));
        a.put("na\u00efve \u65e5.jar", other);
        a.put("elsewhere/one.jar", other);
        a.put("wrong-sum.jar", other);
        a.put("1/twin.jar", jar(Map.of("3.txt", bytes("another 4"))));
        a.put("2/twin.jar", jar(Map.of("3.txt", bytes("another 5"))));
        a.put("empty.jar", new byte[0]);
        a.put("jar", bytes("no ending"));
        a.put(".jar", bytes("only an ending"));
        a.put("text.txt", bytes("text"));
        Files.write(mods.resolve("a.jar"), withWrongSum(jar(a), "wrong-sum.jar"));

        var b = new LinkedHashMap<String, byte[]>();
        b.put("libs/one.jar", one);
        b.put("other/one.jar", other);
        b.put("text.txt", bytes("text"));
        b.put("wrong-sum.jar", jar(Map.of("3.txt", bytes("another 6"))));
        Files.write(mods.resolve("b.jar"), withWrongSum(jar(b), "wrong-sum.jar"));
        Files.writeString(mods.resolve("no-zip.jar"), "This is not a zip file.");
        Files.createDirectory(mods.resolve("folder.jar"));
    }

    static byte[] jar(Map<String, byte[]> files) throws IOException {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            for (var file : files.entrySet()) {
                var entry = new ZipEntry(file.getKey());
                entry.setTime(0);
                if (file.getKey().contains("stored")) {
                    entry.setMethod(ZipEntry.STORED);
                    entry.setSize(file.getValue().length);
                    entry.setCrc(sum(file.getValue()));
                }
                zip.putNextEntry(entry);
                zip.write(file.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    static long sum(byte[] bytes) {
        var crc = new CRC32();
        crc.update(bytes);
        return crc.getValue();
    }

    private static byte[] text(Random random, int number) {
        var text = new StringBuilder(number + " ");
        for (int i = random.nextInt(9000); i > 0; i--) text.append((char) ('a' + random.nextInt(6)));
        return bytes(text.toString());
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /** Puts a wrong checksum into the table of contents. An entry there has 46 bytes before its name. */
    private static byte[] withWrongSum(byte[] jar, String name) {
        int entry = new String(jar, StandardCharsets.ISO_8859_1).lastIndexOf(name) - 46;
        var table = ByteBuffer.wrap(jar).order(ByteOrder.LITTLE_ENDIAN);
        if (table.getInt(entry) != 0x02014b50) throw new IllegalStateException("no entry for " + name);
        table.putInt(entry + 16, 0x01020304);
        return jar;
    }
}
