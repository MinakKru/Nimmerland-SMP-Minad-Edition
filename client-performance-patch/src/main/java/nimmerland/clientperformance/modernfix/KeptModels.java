package nimmerland.clientperformance.modernfix;

import java.lang.ref.WeakReference;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;

/**
 * The models that one bakery has built, found again without its lock. A model stays for about a minute after it was
 * last asked for, and at most {@link #MOST_HELD} of them stay. All others are only known as long as somebody else
 * keeps them, such as a block, so they take no memory of their own.
 */
public final class KeptModels {
    private static final int MOST_HELD = 1500;
    private static final int TICKS_BETWEEN_SWEEPS = 200;
    private static final int SWEEPS_TO_STAY = 6;

    /** Builds a model. Is only called with the bakery's lock, except for the missing model. */
    public interface Builder {
        BakedModel build(ModelResourceLocation name);
    }

    private static final class Entry extends WeakReference<BakedModel> {
        volatile BakedModel held;
        volatile int lastUsed;

        Entry(BakedModel model) {
            super(model);
        }
    }

    private final ConcurrentHashMap<ModelResourceLocation, Entry> entries = new ConcurrentHashMap<>();
    private final AtomicInteger held = new AtomicInteger();
    private volatile boolean open;
    private volatile int sweeps;
    private int ticks;

    /** The model if it is still there, without waiting for anybody, or null. */
    public BakedModel find(ModelResourceLocation name) {
        var entry = entries.get(name);
        if (entry == null) return null;
        var model = entry.held;
        if (model == null) {
            model = entry.get();
            if (model == null) return null;
            hold(entry, model);
        }
        int now = sweeps;
        if (entry.lastUsed != now) entry.lastUsed = now;
        return model;
    }

    public BakedModel build(ModelResourceLocation name, Builder builder, ReentrantLock lock) {
        if (name.equals(ModelBakery.MISSING_MODEL_VARIANT)) return builder.build(name);
        lock.lock();
        try {
            // Another thread may have built it in the meantime.
            var model = find(name);
            if (model != null) return model;
            model = builder.build(name);
            // The one missing model that all share is not kept, because ModernFix may find the real one later.
            if (open && model != null && model != builder.build(ModelBakery.MISSING_MODEL_VARIANT)) keep(name, model);
            return model;
        } finally {
            lock.unlock();
        }
    }

    private void keep(ModelResourceLocation name, BakedModel model) {
        var entry = new Entry(model);
        entry.lastUsed = sweeps;
        hold(entry, model);
        entries.put(name, entry);
    }

    private void hold(Entry entry, BakedModel model) {
        // Two threads may count one entry twice. The next sweep counts anew.
        if (held.get() >= MOST_HELD) return;
        entry.held = model;
        held.incrementAndGet();
    }

    /** From now on models are kept. */
    public void open() {
        open = true;
    }

    public void tick() {
        if (++ticks % TICKS_BETWEEN_SWEEPS == 0) sweep();
    }

    private void sweep() {
        int now = ++sweeps;
        int count = 0;
        // When somebody leafs through a long list of items, room is made sooner.
        int stay = held.get() >= MOST_HELD ? 1 : SWEEPS_TO_STAY;
        for (var each : entries.entrySet()) {
            var entry = each.getValue();
            if (entry.held != null) {
                if (now - entry.lastUsed <= stay) count++;
                else entry.held = null;
            } else if (entry.refersTo(null)) {
                entries.remove(each.getKey(), entry);
            }
        }
        held.set(count);
    }
}
