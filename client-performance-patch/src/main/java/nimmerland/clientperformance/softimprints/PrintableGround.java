package nimmerland.clientperformance.softimprints;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nine.softimprints.core.contact.bounds.CompositeContactShape;
import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import com.nine.softimprints.profile.ImprintProfiles;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import nimmerland.shared.Log;

/**
 * Only a few blocks take footprints: sand, snow and what a resource pack adds. Soft Imprints 2.8.0 looks at the ground
 * last. Before that it draws every creature a second time in each tick to measure it, and works out the exact shape of
 * its feet for every step. So this looks at the ground first.
 */
public final class PrintableGround {
    /** A shape without any area. As on all other ground, Soft Imprints then leaves nothing and the step is done. */
    public static final CompositeContactShape NO_PRINT = CompositeContactShape.create(0.0, 0.0, 0.0, 0.0, 0.0);

    /** These are blocks. The first is larger than a cell of a footprint, by which its shape can be rounded up. */
    private static final double ROOM = 0.05;
    private static final double LARGEST = 16.0;
    private static final int AROUND = 8;
    /** After so many ticks, or that far from the place where it was, a creature needs a new look around. */
    private static final int LOOK_HOLDS = 10;
    private static final double LOOK_REACHES = AROUND / 2.0;
    /** So many ticks old may a measurement get. */
    private static final int FRESH = 10;
    private static final int MANY = 1000;

    /** Whether such ground was near a creature, and when and where that was. */
    private record Look(boolean near, long time, double x, double y, double z) {
        boolean holds(Entity creature, long now) {
            double byX = creature.getX() - x;
            double byY = creature.getY() - y;
            double byZ = creature.getZ() - z;
            return now >= time && now - time < LOOK_HOLDS
                    && byX * byX + byY * byY + byZ * byZ < LOOK_REACHES * LOOK_REACHES;
        }
    }

    private static final Int2ObjectOpenHashMap<Look> LOOKS = new Int2ObjectOpenHashMap<>();
    private static WeakReference<Level> looksOf = new WeakReference<>(null);
    private static boolean failed;

    private PrintableGround() { }

    private static void fail(Throwable e) {
        failed = true;
        Log.write("footprint-ground is off after an error", e);
    }

    /**
     * Whether no block below the creature takes footprints. Soft Imprints looks at the same two layers, but only right
     * below the feet.
     */
    public static boolean isMissing(ModelContactSnapshot measured, Entity creature, double groundY) {
        if (failed || !RenderSystem.isOnRenderThread()) return false;
        try {
            double reach = LaterBoxes.reach(measured) + ROOM;
            if (!(reach <= LARGEST)) return false;
            int maxX = Mth.floor(creature.getX() + reach);
            int maxZ = Mth.floor(creature.getZ() + reach);
            int top = Mth.floor(groundY);
            var level = creature.level();
            var place = new BlockPos.MutableBlockPos();
            for (int x = Mth.floor(creature.getX() - reach); x <= maxX; x++) {
                for (int z = Mth.floor(creature.getZ() - reach); z <= maxZ; z++) {
                    if (takesPrints(level.getBlockState(place.set(x, top, z)))) return false;
                    if (takesPrints(level.getBlockState(place.set(x, top - 1, z)))) return false;
                }
            }
            return true;
        } catch (RuntimeException | LinkageError e) {
            fail(e);
            return false;
        }
    }

    /**
     * Whether a creature does not have to be measured now, because its last measurement is still good and no ground
     * that takes footprints is near. It must have one: without any, Soft Imprints would keep the step for later, and
     * the footprint would then be in another place.
     */
    public static boolean canWait(Entity creature) {
        if (failed || !RenderSystem.isOnRenderThread()) return false;
        try {
            var last = ModelContactSnapshotCache.resolveUsableSnapshot(creature);
            if (last == null) return false;
            long now = creature.level().getGameTime();
            long age = now - last.gameTime();
            // The last number spreads the creatures over several ticks.
            return age >= 0 && age < FRESH + (creature.getId() & 7) && !isNear(creature, last, now);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
            return false;
        }
    }

    private static boolean isNear(Entity creature, ModelContactSnapshot last, long now) {
        var level = creature.level();
        if (!looksOf.refersTo(level) || LOOKS.size() > MANY) {
            LOOKS.clear();
            looksOf = new WeakReference<>(level);
        }
        var look = LOOKS.get(creature.getId());
        if (look == null || !look.holds(creature, now)) {
            double x = creature.getX();
            double y = creature.getY();
            double z = creature.getZ();
            look = new Look(isNear(level, x, y, z, LaterBoxes.reach(last)), now, x, y, z);
            LOOKS.put(creature.getId(), look);
        }
        return look.near;
    }

    private static boolean isNear(Level level, double x, double y, double z, double reach) {
        if (!(reach <= LARGEST)) return true;
        int minX = Mth.floor(x - reach) - AROUND;
        int maxX = Mth.floor(x + reach) + AROUND;
        int minZ = Mth.floor(z - reach) - AROUND;
        int maxZ = Mth.floor(z + reach) + AROUND;
        int minY = Math.max(Mth.floor(y) - AROUND, level.getMinBuildHeight());
        int maxY = Math.min(Mth.floor(y) + AROUND, level.getMaxBuildHeight() - 1);
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                int fromX = Math.max(minX, chunkX << 4) & 15;
                int toX = Math.min(maxX, (chunkX << 4) + 15) & 15;
                int fromZ = Math.max(minZ, chunkZ << 4) & 15;
                int toZ = Math.min(maxZ, (chunkZ << 4) + 15) & 15;
                for (int from = minY; from <= maxY; from = (from | 15) + 1) {
                    var section = chunk.getSection(level.getSectionIndex(from));
                    // The section knows which kinds of blocks it has. Most have none of these.
                    if (section.hasOnlyAir() || !section.maybeHas(PrintableGround::takesPrints)) continue;
                    if (has(section, fromX, toX, from & 15, Math.min(maxY, from | 15) & 15, fromZ, toZ)) return true;
                }
            }
        }
        return false;
    }

    private static boolean has(LevelChunkSection section, int fromX, int toX, int fromY, int toY, int fromZ, int toZ) {
        for (int y = fromY; y <= toY; y++) {
            for (int z = fromZ; z <= toZ; z++) {
                for (int x = fromX; x <= toX; x++) {
                    if (takesPrints(section.getBlockState(x, y, z))) return true;
                }
            }
        }
        return false;
    }

    private static boolean takesPrints(BlockState block) {
        return ImprintProfiles.supportsBlock(block.getBlock());
    }
}
