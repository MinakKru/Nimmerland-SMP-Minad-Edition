package nimmerland.startupbooster.runtime;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nimmerland.shared.Log;

/**
 * Works out which module can read which. Java compares every module with every other one again and again until nothing
 * changes, and that takes long with hundreds of mods. This gets the same result with sets of bits.
 */
public final class ModuleLinks {
    private ModuleLinks() {}

    /**
     * @param reads    each module with the modules it reads. What is missing gets added to these sets
     * @param passesOn some modules with the modules that everybody who reads them can read too. Stays as it is
     * @return an empty list, so that Java's own loop has nothing left to do. If anything goes wrong, it is
     *         {@code reads.values()}, and Java does the work itself
     */
    public static Collection<?> complete(Map<Object, Set<Object>> reads, Map<Object, Set<Object>> passesOn) {
        try {
            long start = System.nanoTime();
            var modules = new Numbers();
            var before = new ArrayList<BitSet>();
            for (var set : reads.values()) before.add(modules.bits(set));
            var passed = new HashMap<Integer, BitSet>();
            passesOn.forEach((module, set) -> passed.put(modules.number(module), modules.bits(set)));

            // Everything is worked out before the first set is changed.
            var missing = new ArrayList<BitSet>();
            for (var set : before) missing.add(missing(set, passed));

            int added = 0;
            var next = missing.iterator();
            for (var set : reads.values()) {
                var bits = next.next();
                for (int i = bits.nextSetBit(0); i >= 0; i = bits.nextSetBit(i + 1)) set.add(modules.all.get(i));
                added += bits.cardinality();
            }
            if (reads.size() > 100) {
                Log.write("module-linking: " + reads.size() + " modules, " + added + " links added in "
                        + (System.nanoTime() - start) / 1_000_000 + " ms");
            }
            return List.of();
        } catch (Throwable t) {
            Log.write("module-linking: left to Java: " + t);
            return reads.values();
        }
    }

    /** What a module that reads {@code before} can read on top of that. */
    private static BitSet missing(BitSet before, Map<Integer, BitSet> passed) {
        var all = (BitSet) before.clone();
        var open = (BitSet) before.clone();
        for (int i; (i = open.nextSetBit(0)) >= 0; ) {
            open.clear(i);
            var more = passed.get(i);
            if (more == null) continue;
            var fresh = (BitSet) more.clone();
            fresh.andNot(all);
            all.or(fresh);
            open.or(fresh);
        }
        all.andNot(before);
        return all;
    }

    /** Gives each module a number. */
    private static final class Numbers {
        final List<Object> all = new ArrayList<>();
        private final Map<Object, Integer> numbers = new HashMap<>();

        int number(Object module) {
            var known = numbers.putIfAbsent(module, all.size());
            if (known != null) return known;
            all.add(module);
            return all.size() - 1;
        }

        BitSet bits(Set<Object> modules) {
            var bits = new BitSet();
            for (var module : modules) bits.set(number(module));
            return bits;
        }
    }
}
