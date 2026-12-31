package nimmerland.clientperformance.cobblegacha;

import com.cobbleserverutils.machine.client.MachineModel;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.client.render.vertex.buffer.BufferBuilderExtension;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Writes the corners of a CobbleGacha machine from flat lists, byte for byte as Minecraft's BufferBuilder would. Each
 * renderer has its own painter, so the lists go away together with its models.
 */
public final class MachinePainter {
    public static final MachineModel.DrawCube[] NOTHING = {};

    /** Bytes of one corner. */
    private static final int SIZE = 36;
    /** So many corners are handed over at once, always whole faces. */
    private static final int AT_ONCE = 128;
    private static final int FULL_LIGHT = 15728880;

    private final Map<MachineModel.DrawCube[], FlatPart> parts = new IdentityHashMap<>();
    private final Vector3f normal = new Vector3f();
    /** Where the groups of the machine are that is drawn now. Null until {@link #nextMachine} was called. */
    private PoseStack.Pose[] poses;

    public void nextMachine() {
        if (poses == null) poses = new PoseStack.Pose[0];
        else Arrays.fill(poses, null);
    }

    /**
     * Returns false if nothing was drawn. Only for Minecraft's plain buffer, as it is without a shader pack, it is
     * known that the bytes are the same.
     */
    public boolean paint(MachineModel.DrawCube[] cubes, VertexConsumer target, PoseStack stack, Matrix4f[] moves,
            int light, int overlay, double tick, float opening, int pick, float lcdOffset, boolean celebration,
            int pass) {
        if (poses == null || target.getClass() != BufferBuilder.class) return false;
        if (!(target instanceof VertexBufferWriter writer) || !writer.sodium$canUseIntrinsics()) return false;
        if (!(target instanceof BufferBuilderExtension buffer)) return false;
        if (buffer.sodium$getVertexFormat() != DefaultVertexFormat.NEW_ENTITY) return false;

        if (poses.length < moves.length) poses = Arrays.copyOf(poses, moves.length);
        var part = parts.computeIfAbsent(cubes, FlatPart::new);
        part.move(group -> pose(group, stack, moves), normal);
        float[] uv = part.uv(pick);
        try (var memory = MemoryStack.stackPush()) {
            long start = memory.nmalloc(8, AT_ONCE * SIZE);
            long end = start + AT_ONCE * SIZE;
            long at = start;
            int face = 0;
            for (int cube = 0; cube < part.cubes; cube++) {
                boolean shines = part.shines[cube];
                int packedLight = shines ? FULL_LIGHT : light;
                int glow = shines && pass != 3 ? glow(part.phase[cube], tick, opening, celebration) : 255;
                // A grey, so the order of red and blue does not matter.
                int color = 0xFF000000 | glow << 16 | glow << 8 | glow;
                for (; face < part.end[cube]; face++) {
                    int packedNormal = part.packed[part.normalOf[face]];
                    float shift = part.lcd[face] ? lcdOffset : 0;
                    for (int i = face * 4; i < face * 4 + 4; i++) {
                        MemoryUtil.memPutFloat(at, part.x[i]);
                        MemoryUtil.memPutFloat(at + 4, part.y[i]);
                        MemoryUtil.memPutFloat(at + 8, part.z[i]);
                        MemoryUtil.memPutInt(at + 12, color);
                        MemoryUtil.memPutFloat(at + 16, uv[i * 2] + shift);
                        MemoryUtil.memPutFloat(at + 20, uv[i * 2 + 1]);
                        MemoryUtil.memPutInt(at + 24, overlay);
                        MemoryUtil.memPutInt(at + 28, packedLight);
                        MemoryUtil.memPutInt(at + 32, packedNormal);
                        at += SIZE;
                    }
                    if (at == end) {
                        writer.sodium$push(memory, start, AT_ONCE, DefaultVertexFormat.NEW_ENTITY);
                        at = start;
                    }
                }
            }
            if (at != start) {
                writer.sodium$push(memory, start, (int) ((at - start) / SIZE), DefaultVertexFormat.NEW_ENTITY);
            }
        }
        return true;
    }

    /** How bright a shining part is, with the calculation of CobbleGacha's MachineRenderer. */
    private static int glow(int phase, double tick, float opening, boolean celebration) {
        boolean opens = opening >= 0;
        double time = opens ? (double) (opening * 8.0F) : tick * 0.1;
        double wave = 0.5 + 0.5 * Math.sin(time - (double) phase * 0.85);
        if (celebration) return (int) (220.0 + 35.0 * wave);
        return (int) ((opens ? 110.0 : 205.0) + (opens ? 145.0 : 50.0) * wave);
    }

    private PoseStack.Pose pose(int group, PoseStack stack, Matrix4f[] moves) {
        var pose = poses[group];
        if (pose == null) {
            stack.pushPose();
            stack.mulPose(moves[group]);
            pose = stack.last().copy();
            stack.popPose();
            poses[group] = pose;
        }
        return pose;
    }
}
