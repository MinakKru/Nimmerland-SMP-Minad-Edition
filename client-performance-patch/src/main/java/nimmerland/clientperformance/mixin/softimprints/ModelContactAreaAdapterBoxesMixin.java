package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import nimmerland.clientperformance.softimprints.LaterBoxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The only place that looks at the boxes and at the size of a measurement. */
@Mixin(value = ModelContactAreaAdapter.class, remap = false)
abstract class ModelContactAreaAdapterBoxesMixin {
    @ModifyVariable(method = "adapt(Lcom/nine/softimprints/core/contact/model/snapshot/ModelContactSnapshot;"
            + "Lnet/minecraft/world/entity/Entity;D)Lcom/nine/softimprints/core/contact/bounds/CompositeContactShape;",
            at = @At("HEAD"), argsOnly = true)
    private static ModelContactSnapshot nimmerland$withAllBoxes(ModelContactSnapshot measured) {
        return LaterBoxes.complete(measured);
    }
}
