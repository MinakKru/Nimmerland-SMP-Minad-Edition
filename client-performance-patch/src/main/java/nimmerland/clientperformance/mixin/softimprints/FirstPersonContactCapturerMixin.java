package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.model.render.FirstPersonContactCapturer;
import nimmerland.clientperformance.softimprints.RestingFeet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonContactCapturer.class, remap = false)
abstract class FirstPersonContactCapturerMixin {
    @Inject(method = "captureIfApplicable(F)V", at = @At("HEAD"), cancellable = true)
    private static void nimmerland$onlyIfNeeded(float partialTick, CallbackInfo callback) {
        if (RestingFeet.areMeasured()) callback.cancel();
    }
}
