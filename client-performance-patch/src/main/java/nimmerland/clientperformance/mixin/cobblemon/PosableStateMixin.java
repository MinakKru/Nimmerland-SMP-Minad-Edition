package nimmerland.clientperformance.mixin.cobblemon;

import com.cobblemon.mod.common.client.render.models.blockbench.PosableState;
import nimmerland.clientperformance.cobblemon.MatchingLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = PosableState.class, remap = false)
abstract class PosableStateMixin implements MatchingLooks.Holder {
    @Unique private MatchingLooks nimmerland$looks;

    @Override
    public MatchingLooks nimmerland$looks() {
        return nimmerland$looks;
    }

    @Override
    public void nimmerland$looks(MatchingLooks looks) {
        nimmerland$looks = looks;
    }
}
