package nimmerland.clientperformance.mixin.softimprints;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.utils.StringUtils;
import com.nine.softimprints.config.ConfigValue;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Soft Imprints 2.8.0 asks for its settings several times for every creature in every frame. Each time it puts the path
// of the setting together and splits it again. For a choice it also looks up a method "fromId" by name, and one kind of
// choice has none, so each question ends in an exception inside of Soft Imprints. The value itself is still read from
// the loaded file each time, so a changed setting works at once.
@Mixin(value = ConfigValue.class, remap = false)
abstract class ConfigValueMixin {
    @Shadow @Final private CommentedFileConfig config;
    @Shadow @Final private Object defaultValue;
    @Shadow @Final public Class<?> clazz;

    @Unique private List<String> nimmerland$path;
    /** The text of a choice and what it stands for. One object, so that both always fit together. */
    @Unique private Object[] nimmerland$choice;

    @Shadow public abstract String path();

    @Shadow public abstract Object cast(Object value);

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void nimmerland$get(CallbackInfoReturnable<Object> info) {
        if (config == null) return;
        var path = nimmerland$path;
        if (path == null) {
            path = StringUtils.split(path(), '.');
            nimmerland$path = path;
        }
        Object value = config.get(path);
        if (value == null) {
            info.setReturnValue(defaultValue);
        } else if (value instanceof String && clazz != null && clazz.isEnum()) {
            var choice = nimmerland$choice;
            if (choice == null || !choice[0].equals(value)) {
                choice = new Object[] {value, cast(value)};
                nimmerland$choice = choice;
            }
            info.setReturnValue(choice[1]);
        } else {
            info.setReturnValue(cast(value));
        }
    }
}
