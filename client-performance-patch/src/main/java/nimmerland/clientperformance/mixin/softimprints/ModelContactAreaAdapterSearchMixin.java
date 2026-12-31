package nimmerland.clientperformance.mixin.softimprints;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshotBox;
import java.util.List;
import nimmerland.clientperformance.softimprints.CoveredCells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ModelContactAreaAdapter.class, remap = false)
abstract class ModelContactAreaAdapterSearchMixin {
    @WrapOperation(method = "adapt(Lcom/nine/softimprints/core/contact/model/snapshot/ModelContactSnapshot;"
            + "Lnet/minecraft/world/entity/Entity;D)Lcom/nine/softimprints/core/contact/bounds/CompositeContactShape;",
            at = @At(value = "INVOKE",
                    target = "Lcom/nine/softimprints/core/contact/model/area/ModelContactAreaAdapter;"
                            + "passesCoverageThreshold(Ljava/util/List;DDDDDDI)Z"))
    private static boolean nimmerland$onlyBoxesNearby(List<ModelContactSnapshotBox> boxes, double minX, double maxX,
            double minZ, double maxZ, double minY, double maxY, int enough, Operation<Boolean> original) {
        if (!CoveredCells.canAnswer()) return original.call(boxes, minX, maxX, minZ, maxZ, minY, maxY, enough);
        return CoveredCells.isCovered(boxes, minX, maxX, minZ, maxZ, minY, maxY, enough);
    }
}
