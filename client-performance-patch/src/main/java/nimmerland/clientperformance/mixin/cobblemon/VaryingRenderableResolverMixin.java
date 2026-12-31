package nimmerland.clientperformance.mixin.cobblemon;

import com.cobblemon.mod.common.client.render.ModelAssetVariation;
import com.cobblemon.mod.common.client.render.VaryingRenderableResolver;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import nimmerland.clientperformance.cobblemon.MatchingLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = VaryingRenderableResolver.class, remap = false)
abstract class VaryingRenderableResolverMixin {
    // For the poser, the model, the texture and the picture, Cobblemon 1.8.4 walks through all looks of the species
    // from the last to the first, several times per Pokémon and frame.
    @WrapOperation(method = "getVariationValue", at = @At(value = "INVOKE",
            target = "Ljava/util/List;listIterator(I)Ljava/util/ListIterator;"))
    private ListIterator<ModelAssetVariation> nimmerland$fewFromTheEnd(List<ModelAssetVariation> all, int end,
            Operation<ListIterator<ModelAssetVariation>> walk, PosableState state) {
        var few = MatchingLooks.of(all, state);
        return walk.call(few, few.size());
    }

    // For glowing and other extra layers it goes from the first to the last. The second iterator() in this method is
    // the one over the layers.
    @WrapOperation(method = "getResolvedLayers", at = @At(value = "INVOKE",
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;", ordinal = 0))
    private Iterator<ModelAssetVariation> nimmerland$few(List<ModelAssetVariation> all,
            Operation<Iterator<ModelAssetVariation>> walk, PosableState state) {
        return walk.call(MatchingLooks.of(all, state));
    }
}
