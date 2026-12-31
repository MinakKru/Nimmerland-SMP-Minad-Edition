package nimmerland.clientperformance.mixin.softimprints;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nine.softimprints.core.contact.model.capture.ModelContactCaptureSession;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshotBox;
import java.util.List;
import nimmerland.clientperformance.softimprints.LaterBoxes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModelContactCaptureSession.class, remap = false)
abstract class ModelContactCaptureSessionMixin implements LaterBoxes.Running {
    @Shadow @Final private List<ModelContactSnapshotBox> boxes;

    @Unique private LaterBoxes nimmerland$later;

    @Override
    public LaterBoxes nimmerland$later() {
        return nimmerland$later;
    }

    @Override
    public void nimmerland$later(LaterBoxes later) {
        nimmerland$later = later;
    }

    @Override
    public boolean nimmerland$hasBox() {
        return !boxes.isEmpty();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void nimmerland$start(CallbackInfo callback) {
        nimmerland$later = LaterBoxes.start();
    }

    // Every face is noted, also the ones that are measured at once until there is a box.
    @Inject(method = "captureMeshQuad", at = @At("HEAD"), cancellable = true)
    private void nimmerland$note(double x0, double y0, double z0, double x1, double y1, double z1,
            double x2, double y2, double z2, double x3, double y3, double z3, CallbackInfo callback) {
        if (nimmerland$later == null) return;
        boolean noted = nimmerland$later.noteFace(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3);
        if (noted && !boxes.isEmpty()) callback.cancel();
    }

    @ModifyReturnValue(method = "build", at = @At("RETURN"))
    private ModelContactSnapshot nimmerland$handOver(ModelContactSnapshot result) {
        if (nimmerland$later != null && result != null) {
            ((LaterBoxes.Holder) (Object) result).nimmerland$later(nimmerland$later);
        }
        return result;
    }
}
