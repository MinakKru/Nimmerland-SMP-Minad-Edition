package nimmerland.clientperformance.mixin.cobblemon;

import com.bedrockk.molang.Expression;
import com.bedrockk.molang.runtime.MoLangRuntime;
import com.bedrockk.molang.runtime.value.MoValue;
import com.cobblemon.mod.common.util.MoLangExtensionsKt;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import nimmerland.clientperformance.cobblemon.QuickFormulas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MoLangExtensionsKt.class, remap = false)
abstract class MoLangExtensionsKtMixin {
    // The formulas of bones and the conditions of poses come through here. Cobblemon's own handling of errors stays
    // around it.
    @WrapOperation(method = "resolve(Lcom/bedrockk/molang/runtime/MoLangRuntime;Lcom/bedrockk/molang/Expression;"
            + "Ljava/util/Map;)Lcom/bedrockk/molang/runtime/value/MoValue;",
            at = @At(value = "INVOKE", target = "Lcom/bedrockk/molang/runtime/MoLangRuntime;execute("
                    + "Lcom/bedrockk/molang/Expression;Ljava/util/Map;)Lcom/bedrockk/molang/runtime/value/MoValue;"))
    private static MoValue nimmerland$withPlainNumbers(MoLangRuntime runtime, Expression formula,
            Map<String, MoValue> context, Operation<MoValue> library) {
        return QuickFormulas.execute(runtime, formula, context, library);
    }
}
