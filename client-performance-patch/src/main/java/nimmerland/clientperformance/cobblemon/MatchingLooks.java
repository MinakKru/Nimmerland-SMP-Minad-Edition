package nimmerland.clientperformance.cobblemon;

import com.cobblemon.mod.common.client.render.ModelAssetVariation;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The few looks of one species whose aspects a Pokémon has, in their old order. Cobblemon still asks each of them
 * whether it fits, with its condition, and takes the last one. Only the many others are not asked again and again.
 */
public final class MatchingLooks {
    /** Added to the state of a Pokémon, which remembers the answers for the last two lists it was asked about. */
    public interface Holder {
        MatchingLooks nimmerland$looks();

        void nimmerland$looks(MatchingLooks looks);
    }

    private final List<ModelAssetVariation> all;
    private final int size;
    private final String[] aspects;
    private final List<ModelAssetVariation> few;
    private final MatchingLooks before;

    private MatchingLooks(List<ModelAssetVariation> all, int size, String[] aspects, List<ModelAssetVariation> few,
            MatchingLooks before) {
        this.all = all;
        this.size = size;
        this.aspects = aspects;
        this.few = few;
        this.before = before;
    }

    /** @param all every look of a species. A reload makes a new list for each species */
    public static List<ModelAssetVariation> of(List<ModelAssetVariation> all, PosableState state) {
        if (!(state instanceof Holder holder)) return all;
        var last = holder.nimmerland$looks();
        var aspects = state.getCurrentAspects();
        if (last != null) {
            if (last.answers(all, aspects)) return last.few;
            if (last.before != null && last.before.answers(all, aspects)) return last.before.few;
        }
        int size = all.size();
        var names = aspects.toArray(new String[0]);
        var has = new HashSet<>(Arrays.asList(names));
        var few = new ArrayList<ModelAssetVariation>(4);
        for (var look : all) {
            if (has.containsAll(look.getAspects())) few.add(look);
        }
        holder.nimmerland$looks(new MatchingLooks(all, size, names, few, last == null ? null : last.alone()));
        return few;
    }

    /** The aspects are compared one by one, so it does not matter who changes them, when and how. */
    private boolean answers(List<ModelAssetVariation> list, Set<String> now) {
        if (list != all || list.size() != size || now.size() != aspects.length) return false;
        int i = 0;
        for (var aspect : now) {
            if (i == aspects.length || !aspects[i++].equals(aspect)) return false;
        }
        return i == aspects.length;
    }

    private MatchingLooks alone() {
        return before == null ? this : new MatchingLooks(all, size, aspects, few, null);
    }
}
