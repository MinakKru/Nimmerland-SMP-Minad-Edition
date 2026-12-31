package nimmerland.clientperformance.mixin.minecraft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import nimmerland.clientperformance.softimprints.LaterBoxes;
import nimmerland.clientperformance.softimprints.PartTaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applied before the changes of other mods, Sodium and Nimmermore among them. So a part that is only noted here goes
 * through their code when it is drawn later.
 */
@Mixin(value = ModelPart.Cube.class, priority = 100)
abstract class ModelPartCubeMixin implements LaterBoxes.Part {
    @Unique private float[] nimmerland$room;

    @Override
    public float[] nimmerland$room() {
        return nimmerland$room;
    }

    @Override
    public void nimmerland$room(float[] room) {
        nimmerland$room = room;
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void nimmerland$noteForFootprints(PoseStack.Pose pose, VertexConsumer target, int light, int overlay,
            int color, CallbackInfo callback) {
        if (!(target instanceof PartTaker taker)) return;
        if (taker.nimmerland$take((ModelPart.Cube) (Object) this, pose)) callback.cancel();
    }
}
