package nimmerland.clientperformance.mixin.minecraft;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.texture.TextureAtlas;
import nimmerland.clientperformance.minecraft.MovingPictures;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {
    @WrapMethod(method = "cycleAnimationFrames")
    private void nimmerland$sendMovingPictures(Operation<Void> send) {
        MovingPictures.during(send::call);
    }
}
