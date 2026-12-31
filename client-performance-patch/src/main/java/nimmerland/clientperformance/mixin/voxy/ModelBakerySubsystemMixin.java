package nimmerland.clientperformance.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.time.Duration;
import java.util.concurrent.locks.LockSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "me.cortex.voxy.client.core.model.ModelBakerySubsystem", remap = false)
abstract class ModelBakerySubsystemMixin {
    // Voxy's model thread works, then sleeps until somebody wakes it, and only then looks whether it should end. To
    // stop it, Voxy wakes it once and waits for its end. If the thread is still at work at that moment and has to wait
    // for a lock before it is done, that wait can use up the wake-up call. The thread then sleeps for good, and the
    // game waits for it forever. Here it is woken again until it has ended.
    @WrapOperation(method = "shutdown", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;join()V"))
    private void nimmerland$wakeUntilItEnds(Thread thread, Operation<Void> join) throws InterruptedException {
        while (!thread.join(Duration.ofMillis(20))) LockSupport.unpark(thread);
        join.call(thread);
    }
}
