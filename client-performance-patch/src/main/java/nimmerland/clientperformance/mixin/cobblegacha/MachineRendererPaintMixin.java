package nimmerland.clientperformance.mixin.cobblegacha;

import com.cobbleserverutils.machine.MachineEntity;
import com.cobbleserverutils.machine.client.MachineModel;
import com.cobbleserverutils.machine.client.MachineRenderer;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import nimmerland.clientperformance.cobblegacha.MachinePainter;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MachineRenderer.class, remap = false)
abstract class MachineRendererPaintMixin {
    @Unique private static final String RENDER = "render(Lcom/cobbleserverutils/machine/MachineEntity;F"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    @Unique private final MachinePainter nimmerland$painter = new MachinePainter();

    @Inject(method = RENDER, at = @At("HEAD"))
    private void nimmerland$nextMachine(CallbackInfo callback) {
        nimmerland$painter.nextMachine();
    }

    // One machine has up to 11,000 corners, and for each of them the loop of CobbleGacha Expanded 4.3 follows five
    // objects. The painter draws the same corners from flat lists, and the loop then gets an empty list. Where that is
    // not possible, the loop gets its own list and nothing changes. The first use of "passes" is the question whether
    // there is anything to draw. The locals are those of the tested class, which the list of fixes makes sure of.
    @Definition(id = "passes", field = "Lcom/cobbleserverutils/machine/client/MachineModel;"
            + "passes:[[Lcom/cobbleserverutils/machine/client/MachineModel$DrawCube;")
    @Expression("?.passes[?]")
    @ModifyExpressionValue(method = RENDER, at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 1))
    private MachineModel.DrawCube[] nimmerland$paint(MachineModel.DrawCube[] cubes, MachineEntity machine,
            float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay,
            @Local(index = 10) double tick, @Local(index = 12) float opening, @Local(index = 13) int pick,
            @Local(index = 14) Matrix4f[] moves, @Local(index = 15) float lcdOffset,
            @Local(index = 16) boolean celebration, @Local(index = 17) int pass,
            @Local(index = 18) VertexConsumer vertices) {
        boolean painted = nimmerland$painter.paint(cubes, vertices, poses, moves, light, overlay, tick, opening, pick,
                lcdOffset, celebration, pass);
        return painted ? MachinePainter.NOTHING : cubes;
    }
}
