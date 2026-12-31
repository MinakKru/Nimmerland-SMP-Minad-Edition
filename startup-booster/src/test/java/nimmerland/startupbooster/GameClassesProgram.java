package nimmerland.startupbooster;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipFile;
import nimmerland.startupbooster.runtime.RoxyScan;

/** Loads the game's classes that the agent changes, and tries what can run without the game. */
public final class GameClassesProgram {
    private GameClassesProgram() {}

    public static void main(String[] arguments) {
        for (var name : arguments) {
            try {
                // Java checks the changed code while it loads the class.
                var type = Class.forName(name);
                System.out.println("loaded " + type.getName());
                if (name.endsWith(".RoxyDependencyLocator")) search(type);
                if (name.endsWith(".Bytecode")) names(type);
                if (name.endsWith(".FabricModsDiscoverer")) fabricMods(type);
            } catch (Throwable t) {
                // For example with another version of Roxy. The other classes are tried all the same.
                System.out.println("FAILED: " + name + " " + t);
                t.printStackTrace();
            }
        }
    }

    /** Asked twice, the second time from memory, the names are those that Mixin finds itself. */
    private static void names(Class<?> bytecode) throws Exception {
        var remembered = bytecode.getMethod("getOpcodeName", int.class);
        var original = bytecode.getDeclaredMethod("getOpcodeName", int.class, String.class, int.class);
        original.setAccessible(true);
        boolean same = true;
        for (int round = 0; round < 2; round++) {
            for (int opcode = -3; opcode < 300; opcode++) {
                same &= original.invoke(null, opcode, "UNINITIALIZED_THIS", 1).equals(remembered.invoke(null, opcode));
            }
        }
        System.out.println((same ? "" : "FAILED: ") + "the names of instructions are the same");
    }

    /** Lets Roxy go through a list of mod files. Prints what it finds in them and what it hands over to the loader. */
    private static void search(Class<?> locator) throws Throwable {
        allowUnionAddresses();
        var modFile = Class.forName("net.neoforged.neoforgespi.locating.IModFile");
        var mods = new ArrayList<Object>();
        for (var path : RoxyMods.write(Path.of("roxy").toAbsolutePath())) {
            mods.add(Proxy.newProxyInstance(modFile.getClassLoader(), new Class<?>[] {modFile},
                    (proxy, method, values) -> method.getName().equals("getFilePath") ? path : null));
        }

        var method = locator.getDeclaredMethod("collectProvidedFromPath", Path.class, Set.class, Set.class);
        method.setAccessible(true);
        var read = MethodHandles.lookup().unreflect(method);
        var getPath = modFile.getMethod("getFilePath");
        RoxyScan.begin(mods, read);
        for (var mod : mods) {
            var path = (Path) getPath.invoke(mod);
            var expected = List.of(new TreeSet<String>(), new TreeSet<String>());
            method.invoke(null, path, expected.get(0), expected.get(1));
            var found = List.of(new TreeSet<String>(), new TreeSet<String>());
            RoxyScan.provide(path, found.get(0), found.get(1), read);
            System.out.println((found.equals(expected) ? "" : "FAILED: ") + "Roxy: found in "
                    + (path == null ? null : path.getFileName()) + " " + found);
        }

        var pipeline = Class.forName("net.neoforged.neoforgespi.locating.IDiscoveryPipeline");
        InvocationHandler prints = (proxy, call, values) -> {
            if (call.getName().equals("addModFile")) {
                var file = (Path) getPath.invoke(values[0]);
                try (var jar = new ZipFile(file.toFile())) {
                    var names = new TreeSet<String>();
                    jar.stream().forEach(entry -> names.add(entry.getName() + " " + entry.getCrc()));
                    // Roxy's names for its files hold a number that is another one each time.
                    var name = file.getFileName().toString().replaceAll("\\d{6,}", "");
                    System.out.println("Roxy: made " + name + " " + names);
                }
            } else {
                System.out.println("Roxy: " + call.getName() + " " + Arrays.toString(values));
            }
            return call.getReturnType() == boolean.class ? true : null;
        };
        // Another part of Roxy cannot open a mod inside another file, so that one is left out here.
        var onDisk = new ArrayList<Object>();
        for (var mod : mods) {
            var path = (Path) getPath.invoke(mod);
            if (path == null || path.getFileSystem() == FileSystems.getDefault()) onDisk.add(mod);
        }
        locator.getMethod("scanMods", List.class, pipeline).invoke(locator.getConstructor().newInstance(), onDisk,
                Proxy.newProxyInstance(pipeline.getClassLoader(), new Class<?>[] {pipeline}, prints));
    }

    /** Roxy and the loader use addresses that only exist in the game. */
    private static void allowUnionAddresses() {
        var union = new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL url) {
                return new URLConnection(url) {
                    @Override
                    public void connect() {}

                    @Override
                    public InputStream getInputStream() throws IOException {
                        return Files.newInputStream(Path.of(URI.create(url.toString())));
                    }
                };
            }
        };
        URL.setURLStreamHandlerFactory(protocol -> protocol.equals("union") ? union : null);
    }

    private static void fabricMods(Class<?> discoverer) throws Exception {
        var question = discoverer.getDeclaredMethod("isFabricModJar", Path.class);
        question.setAccessible(true);
        var fabric = Files.write(Path.of("fabric.jar"), TestJars.jar(Map.of("fabric.mod.json", "{}".getBytes())));
        var plain = Files.write(Path.of("plain.jar"), TestJars.jar(Map.of("text.txt", "text".getBytes())));
        int before = openUnions();
        for (var jar : List.of(fabric, plain)) {
            System.out.println(jar + " is a Fabric mod: " + question.invoke(null, jar.toAbsolutePath()));
        }
        System.out.println("left open: " + (openUnions() - before));
    }

    /** How many jars the loader's own file system holds open. */
    private static int openUnions() throws Exception {
        for (var provider : FileSystemProvider.installedProviders()) {
            if (!provider.getScheme().equals("union")) continue;
            var open = provider.getClass().getDeclaredField("fileSystems");
            open.setAccessible(true);
            return ((Map<?, ?>) open.get(provider)).size();
        }
        throw new IllegalStateException("The loader's file system is missing");
    }
}
