package nimmerland.clientperformance.mixin.minecraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import nimmerland.clientperformance.minecraft.MovingPictures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NativeImage.class)
abstract class NativeImageMixin {
    @Shadow public abstract int getWidth();

    // All images come through here, not only the moving ones. The last two numbers say where in the image the picture
    // begins.
    @WrapOperation(method = "_upload", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;_texSubImage2D(IIIIIIIIJ)V"))
    private void nimmerland$throughBuffer(int target, int level, int x, int y, int width, int height, int format,
            int type, long image, Operation<Void> send, @Local(argsOnly = true, ordinal = 3) int skipPixels,
            @Local(argsOnly = true, ordinal = 4) int skipRows) {
        if (MovingPictures.send(target, level, x, y, width, height, format, type, image, skipPixels, skipRows,
                getWidth())) {
            return;
        }
        send.call(target, level, x, y, width, height, format, type, image);
    }
}
