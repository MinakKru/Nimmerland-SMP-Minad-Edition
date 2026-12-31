package nimmerland.startupbooster;

import java.lang.module.Configuration;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Requires.Modifier;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * Lets Java link made-up modules and prints which module can read which. {@link StartupBoosterTest} runs it with and
 * without the agent, and both have to print the same.
 */
public final class ModuleProgram {
    private ModuleProgram() {}

    public static void main(String[] arguments) {
        for (int seed = 0; seed < 12; seed++) {
            var random = new Random(seed);
            var above = new ArrayList<String>();
            var parent = ModuleLayer.boot().configuration();
            for (int depth = 0; depth < 3; depth++) {
                int automatic = new int[] {0, 5, 40, 120}[random.nextInt(4)];
                parent = link(random, "s" + seed + "d" + depth, automatic, 1 + random.nextInt(60), parent, above);
                print(parent);
            }
        }
        // About as many as in the pack. Most mods are automatic modules.
        long start = System.nanoTime();
        var big = link(new Random(99), "big", 420, 50, ModuleLayer.boot().configuration(), new ArrayList<>());
        System.err.println((System.nanoTime() - start) / 1_000_000);
        print(big);
    }

    private static void print(Configuration configuration) {
        configuration.modules().stream().sorted(Comparator.comparing(module -> module.name())).forEach(module ->
                System.out.println(module.name() + ": "
                        + module.reads().stream().map(read -> read.name()).sorted().toList()));
    }

    /** @param above the modules of the layers above, which the new ones may need too. The new ones are added to it */
    private static Configuration link(Random random, String prefix, int automatic, int explicit, Configuration parent,
            List<String> above) {
        var modules = new LinkedHashMap<String, ModuleReference>();
        var names = new ArrayList<String>();
        for (int i = 0; i < automatic + explicit; i++) names.add(prefix + "m" + i);
        for (int i = 0; i < automatic + explicit; i++) {
            var name = names.get(i);
            var module = i < automatic ? ModuleDescriptor.newAutomaticModule(name)
                    : ModuleDescriptor.newModule(name).requires("java.base");
            module.packages(Set.of(name + ".p"));
            var used = new HashSet<String>();
            for (int k = i < automatic || i == 0 ? 0 : random.nextInt(5); k > 0; k--) {
                // Only earlier ones, because Java refuses modules that need each other in a circle.
                var needed = !above.isEmpty() && random.nextInt(4) == 0 ? above.get(random.nextInt(above.size()))
                        : names.get(random.nextInt(i));
                if (!used.add(needed)) continue;
                if (random.nextBoolean()) module.requires(Set.of(Modifier.TRANSITIVE), needed);
                else module.requires(needed);
            }
            modules.put(name, reference(module.build()));
        }
        above.addAll(names);
        return Configuration.resolve(finder(modules), List.of(parent), ModuleFinder.of(), names);
    }

    private static ModuleReference reference(ModuleDescriptor module) {
        return new ModuleReference(module, URI.create("test:" + module.name())) {
            @Override
            public ModuleReader open() {
                throw new UnsupportedOperationException();
            }
        };
    }

    private static ModuleFinder finder(Map<String, ModuleReference> modules) {
        return new ModuleFinder() {
            @Override
            public Optional<ModuleReference> find(String name) {
                return Optional.ofNullable(modules.get(name));
            }

            @Override
            public Set<ModuleReference> findAll() {
                return new HashSet<>(modules.values());
            }
        };
    }
}
