package nimmerland.startupbooster;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import nimmerland.shared.Log;
import nimmerland.startupbooster.runtime.JarCache;
import nimmerland.startupbooster.runtime.Settings;

/** Changes classes in memory while Java loads them. A class that does not look as expected stays as it is. */
final class Fixes implements ClassFileTransformer {
    private static final String ROXY_LOADER = "net/rasanovum/roxy/loader/";
    private static final String MOD_CONTAINER = "net/neoforged/fml/ModContainer";

    private final Map<String, Edit> edits = new LinkedHashMap<>();
    private final Set<String> changed = ConcurrentHashMap.newKeySet();

    private Fixes() {
        var all = List.of(
                new ModuleLinkingEdit(),
                new RoxyScanEdit(ROXY_LOADER + "RoxyDependencyLocator"),
                new RememberEdit("voxy-patch-cache", ROXY_LOADER + "RoxyFabricModReader",
                        "patchJar(Ljava/nio/file/Path;Lcom/google/gson/JsonObject;)Ljava/nio/file/Path;", "VoxyCache"),
                new ZipFileSystemEdit(),
                new ConnectorEdit(),
                new RememberEdit("mixin-names", "org/spongepowered/asm/util/Bytecode",
                        "getOpcodeName(I)Ljava/lang/String;", "OpcodeNames"));
        for (var edit : all) if (Settings.FIXES.isOn(edit.fix)) edits.put(edit.target, edit);
    }

    static void install(Instrumentation instrumentation) {
        var fixes = new Fixes();
        if (fixes.edits.isEmpty()) return;
        instrumentation.addTransformer(fixes, true);
        fixes.changeNow(instrumentation, ModuleLinkingEdit.TARGET);
        if (fixes.changeNow(instrumentation, ZipFileSystemEdit.TARGET)) JarCache.begin();
    }

    /** Java may have loaded its own classes already. Such a class is changed afterwards. */
    private boolean changeNow(Instrumentation instrumentation, String target) {
        var edit = edits.get(target);
        if (edit == null) return false;
        try {
            var type = Class.forName(target.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
            if (!changed.contains(target)) instrumentation.retransformClasses(type);
            return changed.contains(target);
        } catch (Throwable t) {
            Log.write(edit.fix + " is off: this Java does not accept the change: " + t);
            return false;
        }
    }

    @Override
    public byte[] transform(Module module, ClassLoader loader, String name, Class<?> redefined,
            ProtectionDomain domain, byte[] code) {
        if (name == null) return null;
        // NeoForge builds the mods now, so all of them have been found.
        if (name.equals(MOD_CONTAINER)) JarCache.end();
        var edit = edits.get(name);
        if (edit == null) return null;
        try {
            if (name.startsWith(ROXY_LOADER) && !TestedRoxy.isIn(loader)) {
                Log.write(edit.fix + " is off: this is not the tested version of Roxy");
                return null;
            }
            var result = edit.apply(code);
            if (result == null) return null;
            changed.add(name);
            Log.write(edit.fix + ": changed " + name.replace('/', '.'));
            return result;
        } catch (Throwable t) {
            Log.write(edit.fix + " is off: " + name.replace('/', '.') + " could not be changed: " + t);
            return null;
        }
    }
}
