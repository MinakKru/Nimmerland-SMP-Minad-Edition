package nimmerland.clientperformance.softimprints;

import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import nimmerland.shared.Log;

/**
 * In first person, Soft Imprints 2.8.0 draws the player into nowhere 20 times a second to measure the feet. It only
 * makes a footprint after a landing, a step, a turn of the body or another pose on the ground, and it throws the
 * measurement away itself after a landing and after another pose. So nobody misses one from the air or from someone
 * who stands still.
 */
public final class RestingFeet {
    /** All of these are ticks. An ordinary jump takes about 12. */
    private static final int IN_THE_AIR = 10;
    /** Soft Imprints still makes footprints for 60 ticks after another pose. */
    private static final int STILL = 70;
    /** How old the measurement of someone who stands still may get. */
    private static final int FRESH = 10;

    private static WeakReference<LocalPlayer> player = new WeakReference<>(null);
    /** When the player was last seen on the ground, and when moving. */
    private static long onGround;
    private static long moved;
    private static double x;
    private static double y;
    private static double z;
    private static float bodyTurn;
    private static Pose pose;
    private static boolean failed;

    private RestingFeet() { }

    /** Whether a new measurement would not change any footprint. */
    public static boolean areMeasured() {
        if (failed) return false;
        try {
            var now = Minecraft.getInstance().player;
            return now != null && now.level() != null && areMeasured(now);
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            Log.write("own-footprints is off after an error", e);
            return false;
        }
    }

    private static boolean areMeasured(LocalPlayer now) {
        long time = now.level().getGameTime();
        boolean other = !player.refersTo(now) || time < moved || time < onGround;
        if (other) player = new WeakReference<>(now);
        if (other || now.onGround()) onGround = time;
        if (other || moves(now)) {
            moved = time;
            x = now.getX();
            y = now.getY();
            z = now.getZ();
            bodyTurn = now.yBodyRot;
            pose = now.getPose();
        }
        if (!now.onGround()) {
            return time - onGround >= IN_THE_AIR && ModelContactSnapshotCache.resolveLastCompatibleSnapshot(now) != null;
        }
        if (time - moved < STILL) return false;
        var last = ModelContactSnapshotCache.resolveUsableSnapshot(now);
        return last != null && last.gameTime() > moved && time - last.gameTime() <= FRESH
                && last.captureBodyYaw() == bodyTurn;
    }

    private static boolean moves(LocalPlayer now) {
        return now.getX() != x || now.getY() != y || now.getZ() != z || now.yBodyRot != bodyTurn
                || now.getPose() != pose || now.walkAnimation.speed() > 1e-4F || now.swinging;
    }
}
