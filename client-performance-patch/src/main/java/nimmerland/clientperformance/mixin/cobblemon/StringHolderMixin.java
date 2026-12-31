package nimmerland.clientperformance.mixin.cobblemon;

import com.bedrockk.molang.StringHolder;
import nimmerland.clientperformance.cobblemon.QuickFormulas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Every formula of Cobblemon's library is a StringHolder. */
@Mixin(value = StringHolder.class, remap = false)
abstract class StringHolderMixin implements QuickFormulas.Holder {
    @Unique private QuickFormulas.Part nimmerland$part;

    @Override
    public QuickFormulas.Part nimmerland$part() {
        return nimmerland$part;
    }

    @Override
    public void nimmerland$part(QuickFormulas.Part part) {
        nimmerland$part = part;
    }
}
