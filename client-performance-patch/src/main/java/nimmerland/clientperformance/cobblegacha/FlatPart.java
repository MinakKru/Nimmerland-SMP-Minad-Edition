package nimmerland.clientperformance.cobblegacha;

import com.cobbleserverutils.machine.client.MachineModel;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** All faces of one part of a CobbleGacha machine in flat lists, and where they are in the current picture. */
final class FlatPart {
    final int cubes;
    /** For each cube. The last list holds the first face that does not belong to the cube any more. */
    final int[] phase;
    final boolean[] shines;
    final int[] end;
    /** For each face. The first list says which of the directions in {@link #packed} it has. */
    final int[] normalOf;
    final boolean[] lcd;
    /** For each corner, where it is now. */
    final float[] x;
    final float[] y;
    final float[] z;
    /** The directions of the faces as they are now, in the form that the graphics card gets. */
    final int[] packed;

    private final MachineModel.DrawFace[] faces;
    private final float[] fromX;
    private final float[] fromY;
    private final float[] fromZ;
    /** Corners that follow each other and move together: their group, and the first corner after them. */
    private final int[] runGroup;
    private final int[] runEnd;
    private final int[] normalGroup;
    private final float[] normalXyz;
    /** Whether some faces show another picture for each of the seven prizes. */
    private final boolean hasChoices;
    private final float[][] uvs = new float[7][];

    FlatPart(MachineModel.DrawCube[] from) {
        cubes = from.length;
        phase = new int[cubes];
        shines = new boolean[cubes];
        end = new int[cubes];
        faces = Arrays.stream(from).flatMap(cube -> Arrays.stream(cube.faces())).toArray(MachineModel.DrawFace[]::new);
        normalOf = new int[faces.length];
        lcd = new boolean[faces.length];
        x = new float[faces.length * 4];
        y = new float[x.length];
        z = new float[x.length];
        fromX = new float[x.length];
        fromY = new float[x.length];
        fromZ = new float[x.length];

        var runs = new ArrayList<int[]>();
        var directions = new HashMap<List<Number>, Integer>();
        boolean choices = false;
        int face = 0;
        for (int cube = 0; cube < cubes; cube++) {
            int group = from[cube].source().group();
            phase[cube] = from[cube].phase();
            shines[cube] = from[cube].source().emissive();
            for (var drawn : from[cube].faces()) {
                var source = drawn.source();
                for (int i = 0; i < 4; i++) {
                    fromX[face * 4 + i] = source.vertices()[i * 3];
                    fromY[face * 4 + i] = source.vertices()[i * 3 + 1];
                    fromZ[face * 4 + i] = source.vertices()[i * 3 + 2];
                }
                lcd[face] = source.lcd();
                choices |= drawn.choices() != null;
                var normal = source.normal();
                // Most faces of a part share six directions.
                normalOf[face] = directions.computeIfAbsent(List.of(group, normal[0], normal[1], normal[2]),
                        key -> directions.size());
                face++;
            }
            end[cube] = face;
            if (runs.isEmpty() || runs.getLast()[0] != group) runs.add(new int[] {group, 0});
            runs.getLast()[1] = face * 4;
        }
        hasChoices = choices;
        runGroup = runs.stream().mapToInt(run -> run[0]).toArray();
        runEnd = runs.stream().mapToInt(run -> run[1]).toArray();

        packed = new int[directions.size()];
        normalGroup = new int[packed.length];
        normalXyz = new float[packed.length * 3];
        directions.forEach((direction, i) -> {
            normalGroup[i] = direction.get(0).intValue();
            for (int j = 0; j < 3; j++) normalXyz[i * 3 + j] = direction.get(j + 1).floatValue();
        });
    }

    /** The places in the picture for each corner, two numbers each. */
    float[] uv(int pick) {
        int slot = hasChoices ? pick : 0;
        if (uvs[slot] != null) return uvs[slot];
        var uv = new float[faces.length * 8];
        for (int i = 0; i < faces.length; i++) {
            var choices = faces[i].choices();
            System.arraycopy(choices == null ? faces[i].uv() : choices[pick], 0, uv, i * 8, 8);
        }
        uvs[slot] = uv;
        return uv;
    }

    void move(IntFunction<PoseStack.Pose> poses, Vector3f normal) {
        int from = 0;
        for (int run = 0; run < runGroup.length; run++) {
            var matrix = poses.apply(runGroup[run]).pose();
            int to = runEnd[run];
            moveRun(matrix.m00(), matrix.m10(), matrix.m20(), matrix.m30(), from, to, x);
            moveRun(matrix.m01(), matrix.m11(), matrix.m21(), matrix.m31(), from, to, y);
            moveRun(matrix.m02(), matrix.m12(), matrix.m22(), matrix.m32(), from, to, z);
            from = to;
        }
        for (int i = 0; i < packed.length; i++) {
            poses.apply(normalGroup[i])
                    .transformNormal(normalXyz[i * 3], normalXyz[i * 3 + 1], normalXyz[i * 3 + 2], normal);
            packed[i] = packed(normal.x) | packed(normal.y) << 8 | packed(normal.z) << 16;
        }
    }

    // The same calculation as Matrix4f.transformPosition, in a loop that Java can do for several corners at once.
    private void moveRun(float a, float b, float c, float d, int from, int to, float[] result) {
        float[] x = fromX;
        float[] y = fromY;
        float[] z = fromZ;
        for (int i = from; i < to; i++) {
            result[i] = org.joml.Math.fma(a, x[i], org.joml.Math.fma(b, y[i], org.joml.Math.fma(c, z[i], d)));
        }
    }

    private static int packed(float value) {
        return (int) (Mth.clamp(value, -1.0F, 1.0F) * 127.0F) & 0xFF;
    }
}
