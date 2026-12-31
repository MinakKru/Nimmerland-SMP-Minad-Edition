package nimmerland.clientperformance;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.locating.IModFile;
import nimmerland.shared.Log;

/**
 * Decides which fixes run. A fix runs when it is switched on and every class it relies on is the one it was tested
 * with. An update of a mod then switches its fixes off instead of stopping the game.
 */
final class FixList {
    private static final String RESOURCE = "/nimmerland_client_performance_patch.fixes.json";
    private static final String TESTED_MINECRAFT = "1.21.1";
    /** The mod that this one has replaced. Its fixes for playing are the same. */
    private static final String FORMER_MOD = "nimmerland_start_boost";

    /**
     * @param mixins names below the package of the mixins
     * @param tested mod, then class name, then the first 16 digits of the SHA-256 of the tested class file
     */
    record Fix(List<String> mixins, Map<String, Map<String, String>> tested) { }

    private FixList() { }

    static Map<String, Fix> read() throws IOException {
        try (var in = new InputStreamReader(FixList.class.getResourceAsStream(RESOURCE), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(in, new TypeToken<LinkedHashMap<String, Fix>>() { }.getType());
        }
    }

    /**
     * Why no fix can run in this game, or null. NeoForge would stop the game if the file of this mod asked for a
     * version of Minecraft that is not there, so this is asked here.
     */
    static String problem(LoadingModList mods) {
        if (FMLLoader.getDist() != Dist.CLIENT) return "this is a server, and they are only for players";
        var minecraft = FMLLoader.versionInfo().mcVersion();
        if (!TESTED_MINECRAFT.equals(minecraft)) {
            return "they were made for Minecraft " + TESTED_MINECRAFT + ", and this is " + minecraft;
        }
        if (mods.getModFileById(FORMER_MOD) != null) {
            return "Nimmerland Start Boost, the former version of this mod, is still there and has the same fixes";
        }
        return null;
    }

    static Map<String, Fix> running(LoadingModList mods) throws IOException {
        var running = read();
        running.entrySet().removeIf(entry -> {
            if (!Settings.FIXES.isOn(entry.getKey())) return true;
            var difference = difference(mods, entry.getValue().tested());
            if (difference != null) Log.write(entry.getKey() + " is off: " + difference);
            return difference != null;
        });
        return running;
    }

    /** What is not as tested, or null. After an update of a mod, the new values for the list are in the log. */
    private static String difference(LoadingModList mods, Map<String, Map<String, String>> tested) {
        var changed = new ArrayList<String>();
        for (var mod : tested.entrySet()) {
            var installed = mods.getModFileById(mod.getKey());
            if (installed == null) return mod.getKey() + " is not installed";
            mod.getValue().forEach((type, hash) -> {
                var now = hash(installed.getFile(), type);
                if (!now.equals(hash)) changed.add(type + " in " + mod.getKey() + " is now " + now);
            });
        }
        return changed.isEmpty() ? null : "not the tested version. " + String.join(", ", changed);
    }

    private static String hash(IModFile file, String type) {
        try {
            var code = Files.readAllBytes(file.findResource(type.replace('.', '/') + ".class"));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code)).substring(0, 16);
        } catch (IOException | NoSuchAlgorithmException e) {
            return "missing";
        }
    }
}
