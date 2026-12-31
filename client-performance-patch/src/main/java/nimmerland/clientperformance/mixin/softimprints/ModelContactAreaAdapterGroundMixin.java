package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.bounds.CompositeContactShape;
import com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import net.minecraft.world.entity.Entity;
import nimmerland.clientperformance.softimprints.PrintableGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Asks before the fix footprint-boxes (its priority is 1000) makes all boxes of the creature. */
@Mixin(value = ModelContactAreaAdapter.class, remap = false, priority = 900)
abstract class ModelContactAreaAdapterGroundMixin {
    @Shadow
    private static double resolveGroundY(Entity creature, double x, double y, double z) {
        throw new AssertionError();
    }

    @Inject(method = "adapt(Lcom/nine/softimprints/core/contact/model/snapshot/ModelContactSnapshot;"
            + "Lnet/minecraft/world/entity/Entity;D)Lcom/nine/softimprints/core/contact/bounds/CompositeContactShape;",
            at = @At("HEAD"), cancellable = true)
    private static void nimmerland$onlyOnSuchGround(ModelContactSnapshot measured, Entity creature, double turn,
            CallbackInfoReturnable<CompositeContactShape> callback) {
        if (measured == null || measured.isEmpty() || creature == null) return;
        double groundY = resolveGroundY(creature, creature.getX(), creature.getY(), creature.getZ());
        if (PrintableGround.isMissing(measured, creature, groundY)) callback.setReturnValue(PrintableGround.NO_PRINT);
    }
}
