package nimmerland.clientperformance.mixin.softimprints;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nine.softimprints.core.contact.model.capture.DiscardingVertexConsumer;
import com.nine.softimprints.core.contact.model.capture.ModelContactCaptureSession;
import com.nine.softimprints.core.contact.model.capture.ModelContactMeshVertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import nimmerland.clientperformance.softimprints.LaterBoxes;
import nimmerland.clientperformance.softimprints.PartTaker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ModelContactMeshVertexConsumer.class, remap = false)
abstract class ModelContactMeshVertexConsumerMixin implements PartTaker {
    @Shadow @Final private VertexConsumer delegate;
    @Shadow @Final private ModelContactCaptureSession session;
    @Shadow private int vertexCount;

    // Only a drawing that nobody sees can be left out, and only between two faces.
    @Override
    public boolean nimmerland$take(ModelPart.Cube part, PoseStack.Pose pose) {
        if (vertexCount != 0 || delegate != DiscardingVertexConsumer.INSTANCE) return false;
        if (!((Object) session instanceof LaterBoxes.Running running)) return false;
        var later = running.nimmerland$later();
        return later != null && running.nimmerland$hasBox() && later.notePart(part, pose);
    }
}
