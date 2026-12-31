package nimmerland.clientperformance;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import nimmerland.shared.Log;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** The start of this mod. Mixin asks it which mixins it may apply: only those of the fixes that run in this game. */
public final class PatchPlugin implements IMixinConfigPlugin {
    /** The mixins that may be applied, and the fix that each belongs to. */
    private final Map<String, String> fixes = new HashMap<>();

    @Override
    public void onLoad(String mixinPackage) {
        Log.begin(Settings.NAME);
        try {
            var mods = LoadingModList.get();
            Log.write(Settings.TITLE + " " + mods.getModFileById(Settings.MOD_ID).versionString());
            var problem = FixList.problem(mods);
            if (problem != null) {
                Log.write("Every fix is off: " + problem);
                return;
            }
            Settings.FIXES.load();
            FixList.running(mods).forEach((name, fix) -> {
                for (var mixin : fix.mixins()) fixes.put(mixinPackage + "." + mixin, name);
            });
            if (Settings.FIXES.isOn(Settings.LIGHT_COMPILE)) LightCompile.begin();
        } catch (Throwable t) {
            fixes.clear();
            Log.write("Every fix is off, because this mod could not start", t);
        }
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return fixes.containsKey(mixin);
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        Log.write(fixes.get(mixin) + ": changed " + target);
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { }

    @Override
    public void acceptTargets(Set<String> targets, Set<String> otherTargets) { }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }
}
