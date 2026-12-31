package nimmerland.clientperformance.softimprints;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import com.nine.softimprints.core.contact.model.capture.DiscardingVertexConsumer;
import com.nine.softimprints.core.contact.model.capture.ModelContactCaptureSession;
import com.nine.softimprints.core.contact.model.capture.ModelContactMeshVertexConsumer;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import dev.nimmermore.client.LayerCut;
import java.util.Arrays;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Pose;
import nimmerland.shared.Log;

/**
 * Soft Imprints 2.8.0 measures every creature about 20 times a second: it goes through all faces of the model and
 * makes a box of each. Only the last measurement before a footprint is ever looked at. So this notes which parts of the
 * model were drawn and where, and makes the boxes when a footprint needs them, with the code of Soft Imprints and of
 * the game. The first box is still made at once, because Soft Imprints asks whether there is any.
 */
public final class LaterBoxes {
    /** Added to a measurement while it runs and to its result. */
    public interface Holder {
        LaterBoxes nimmerland$later();

        void nimmerland$later(LaterBoxes later);
    }

    /** Added to a measurement while it runs. */
    public interface Running extends Holder {
        boolean nimmerland$hasBox();
    }

    /** Added to every part of a model. */
    public interface Part {
        /** See roomOf. Null if nobody asked yet. */
        float[] nimmerland$room();

        void nimmerland$room(float[] room);
    }

    /** So many numbers belong to each note: the matrix of a part, or the four corners of a face. */
    private static final int NUMBERS = 16;
    /** A box around points in a ball has its corners at most so many radii from the middle of the ball. */
    private static final double CORNER = Math.sqrt(3.0);

    /** After an error, and if a measurement cannot hold the notes, everything is measured at once. */
    private static boolean failed = !Holder.class.isAssignableFrom(ModelContactSnapshot.class);

    /** A part of the model, or null for a single face. */
    private Object[] parts = new Object[48];
    private float[] numbers = new float[48 * NUMBERS];
    private int size;
    private ModelContactSnapshot complete;
    /** How far the boxes reach, or 0 if nobody asked yet. */
    private double reach;
    /** Something is missing in the notes. */
    private boolean broken;

    private LaterBoxes() { }

    /** Returns null if everything has to be measured at once. */
    public static LaterBoxes start() {
        return failed ? null : new LaterBoxes();
    }

    private static void fail(Throwable e) {
        failed = true;
        Log.write("footprint-boxes is off after an error", e);
    }

    /** Returns true if the face is noted. Every number was a float before, so nothing is lost. */
    public boolean noteFace(double x0, double y0, double z0, double x1, double y1, double z1,
            double x2, double y2, double z2, double x3, double y3, double z3) {
        if (broken) return false;
        int at = next(null);
        put(at, x0, y0, z0);
        put(at + 3, x1, y1, z1);
        put(at + 6, x2, y2, z2);
        put(at + 9, x3, y3, z3);
        return true;
    }

    /**
     * Returns true if the part is noted. It is not while Nimmermore leaves out some of its faces, because Nimmermore
     * would not do so again later.
     */
    public boolean notePart(ModelPart.Cube part, PoseStack.Pose pose) {
        if (broken) return false;
        try {
            if (LayerCut.cubeFaces() != LayerCut.ALL_FACES) return false;
            // First this, because it can replace the list of numbers with a longer one.
            int at = next(part);
            pose.pose().get(numbers, at);
            return true;
        } catch (RuntimeException | LinkageError e) {
            broken = true;
            fail(e);
            return false;
        }
    }

    private int next(Object part) {
        if (size == parts.length) {
            parts = Arrays.copyOf(parts, size * 2);
            numbers = Arrays.copyOf(numbers, size * 2 * NUMBERS);
        }
        parts[size] = part;
        return size++ * NUMBERS;
    }

    private void put(int at, double x, double y, double z) {
        numbers[at] = (float) x;
        numbers[at + 1] = (float) y;
        numbers[at + 2] = (float) z;
    }

    /** The same measurement with all its boxes. Null if that is not possible: Soft Imprints then uses its fallback. */
    public static ModelContactSnapshot complete(ModelContactSnapshot measured) {
        if (!((Object) measured instanceof Holder holder)) return measured;
        var later = holder.nimmerland$later();
        if (later == null) return measured;
        if (later.complete != null) return later.complete;
        if (later.broken || later.parts == null) return null;
        try {
            later.complete = later.measure(measured);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
        later.parts = null;
        later.numbers = null;
        return later.complete;
    }

    /**
     * No box is farther from the middle of the creature than this, whichever way it turns. The height does not count.
     * Infinite if that is not known.
     */
    public static double reach(ModelContactSnapshot measured) {
        var later = (Object) measured instanceof Holder holder ? holder.nimmerland$later() : null;
        if (later != null && later.complete == null) return later.reachOfNotes();
        var all = later == null ? measured : later.complete;
        return length(Math.max(-all.minX(), all.maxX()), 0.0, Math.max(-all.minZ(), all.maxZ()));
    }

    /** This is rather too large than too small, but much quicker than making the boxes. */
    private double reachOfNotes() {
        if (reach > 0.0) return reach;
        if (broken || parts == null || LayerCut.cubeFaces() != LayerCut.ALL_FACES) return Double.POSITIVE_INFINITY;
        double farthest = 0.0;
        for (int i = 0; i < size; i++) {
            int at = i * NUMBERS;
            farthest = Math.max(farthest, parts[i] == null ? reachOfFace(at)
                    : reachOfPart(roomOf((ModelPart.Cube) parts[i]), at));
        }
        reach = farthest;
        return reach;
    }

    private double reachOfFace(int at) {
        var n = numbers;
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (int corner = at; corner < at + 12; corner += 3) {
            x += n[corner] / 4.0;
            y += n[corner + 1] / 4.0;
            z += n[corner + 2] / 4.0;
        }
        double size = 0.0;
        for (int corner = at; corner < at + 12; corner += 3) {
            size = Math.max(size, length(n[corner] - x, n[corner + 1] - y, n[corner + 2] - z));
        }
        return length(x, 0.0, z) + size * CORNER;
    }

    private double reachOfPart(float[] room, int at) {
        var n = numbers;
        double x = Math.abs(n[at] * room[0] + n[at + 4] * room[1] + n[at + 8] * room[2] + n[at + 12]);
        double z = Math.abs(n[at + 2] * room[0] + n[at + 6] * room[1] + n[at + 10] * room[2] + n[at + 14]);
        if (isSkewed(at)) return length(x, 0.0, z) + length(room[3], room[4], room[5]) * largestScale(at) * CORNER;
        x += Math.abs(n[at]) * room[3] + Math.abs(n[at + 4]) * room[4] + Math.abs(n[at + 8]) * room[5];
        z += Math.abs(n[at + 2]) * room[3] + Math.abs(n[at + 6]) * room[4] + Math.abs(n[at + 10]) * room[5];
        return length(x, 0.0, z);
    }

    /** The room that a part takes up, measured by Soft Imprints: its middle and half its size in each direction. */
    private static float[] roomOf(ModelPart.Cube part) {
        var room = ((Part) part).nimmerland$room();
        if (room != null) return room;
        var session = new ModelContactCaptureSession(0, 0, 0, Pose.STANDING, 0.0F);
        // Soft Imprints draws everything that far down and takes it off again when it measures.
        var pose = new PoseStack();
        pose.translate(0.0F, ModelContactSnapshotCache.captureRenderYOffset(), 0.0F);
        part.compile(pose.last(), targetOf(session), 0, 0, -1);
        var boxes = session.build();
        room = new float[6];
        if (boxes != null) {
            room[0] = (float) (boxes.minX() + boxes.maxX()) / 2.0F;
            room[1] = (float) (boxes.minY() + boxes.maxY()) / 2.0F;
            room[2] = (float) (boxes.minZ() + boxes.maxZ()) / 2.0F;
            room[3] = (float) (boxes.maxX() - boxes.minX()) / 2.0F;
            room[4] = (float) (boxes.maxY() - boxes.minY()) / 2.0F;
            room[5] = (float) (boxes.maxZ() - boxes.minZ()) / 2.0F;
        }
        ((Part) part).nimmerland$room(room);
        return room;
    }

    /**
     * Whether the corners of a part have no right angles any more. Soft Imprints measures each face with a box that has
     * right angles, so such a box is larger than the face.
     */
    private boolean isSkewed(int at) {
        return !(isUpright(at, at + 4) && isUpright(at, at + 8) && isUpright(at + 4, at + 8));
    }

    private boolean isUpright(int a, int b) {
        double both = product(a, b);
        return both * both <= 1e-8 * product(a, a) * product(b, b);
    }

    /** The matrix makes nothing longer than by this. */
    private double largestScale(int at) {
        return Math.sqrt(product(at, at) + product(at + 4, at + 4) + product(at + 8, at + 8));
    }

    /** Of two directions in a matrix. */
    private double product(int a, int b) {
        var n = numbers;
        return (double) n[a] * n[b] + (double) n[a + 1] * n[b + 1] + (double) n[a + 2] * n[b + 2];
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** What is drawn into this is measured at once. */
    private static ModelContactMeshVertexConsumer targetOf(ModelContactCaptureSession session) {
        ((Holder) (Object) session).nimmerland$later(null);
        return new ModelContactMeshVertexConsumer(DiscardingVertexConsumer.INSTANCE, session);
    }

    private ModelContactSnapshot measure(ModelContactSnapshot of) {
        var session = new ModelContactCaptureSession(of.entityId(), of.gameTime(), of.frameIndex(), of.capturePose(),
                of.captureBodyYaw());
        var target = targetOf(session);
        var pose = new PoseStack().last();
        var n = numbers;
        for (int i = 0; i < size; i++) {
            int at = i * NUMBERS;
            if (parts[i] == null) {
                session.captureMeshQuad(n[at], n[at + 1], n[at + 2], n[at + 3], n[at + 4], n[at + 5],
                        n[at + 6], n[at + 7], n[at + 8], n[at + 9], n[at + 10], n[at + 11]);
            } else {
                pose.pose().set(n, at);
                ((ModelPart.Cube) parts[i]).compile(pose, target, 0, 0, -1);
            }
        }
        return session.build();
    }
}
