package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import net.minecraft.world.entity.Entity;
import nimmerland.clientperformance.softimprints.PrintableGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModelContactSnapshotCache.class, remap = false)
abstract class ModelContactSnapshotCacheMixin {
    // Soft Imprints asks this each time after a creature was drawn. After a yes, it draws the creature again.
    @Inject(method = "tryBeginLivingCapture", at = @At("HEAD"), cancellable = true)
    private static void nimmerland$onlyNearSuchGround(Entity creature, CallbackInfoReturnable<Boolean> callback) {
        if (PrintableGround.canWait(creature)) callback.setReturnValue(false);
    }
}
