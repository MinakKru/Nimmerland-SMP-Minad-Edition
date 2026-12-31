package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.model.render.FirstPersonContactCapturer;
import net.minecraft.client.Minecraft;
import nimmerland.clientperformance.softimprints.PrintableGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Asks after the fix own-footprints (its priority is 1000), because that one has to see the player in every frame. */
@Mixin(value = FirstPersonContactCapturer.class, remap = false, priority = 1100)
abstract class FirstPersonContactCapturerGroundMixin {
    @Inject(method = "captureIfApplicable(F)V", at = @At("HEAD"), cancellable = true)
    private static void nimmerland$onlyNearSuchGround(float partialTick, CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if (player != null && PrintableGround.canWait(player)) callback.cancel();
    }
}
