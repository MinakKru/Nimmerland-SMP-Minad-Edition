package nimmerland.clientperformance.mixin.softimprints;

import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import nimmerland.clientperformance.softimprints.LaterBoxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ModelContactSnapshot.class, remap = false)
abstract class ModelContactSnapshotMixin implements LaterBoxes.Holder {
    @Unique private LaterBoxes nimmerland$later;

    @Override
    public LaterBoxes nimmerland$later() {
        return nimmerland$later;
    }

    @Override
    public void nimmerland$later(LaterBoxes later) {
        nimmerland$later = later;
    }
}
