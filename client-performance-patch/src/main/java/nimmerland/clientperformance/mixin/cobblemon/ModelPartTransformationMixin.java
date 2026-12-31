package nimmerland.clientperformance.mixin.cobblemon;

import com.bedrockk.molang.ast.BooleanExpression;
import com.bedrockk.molang.ast.NumberExpression;
import com.bedrockk.molang.runtime.MoLangRuntime;
import com.cobblemon.mod.common.api.molang.ExpressionLike;
import com.cobblemon.mod.common.api.molang.SingleExpression;
import com.cobblemon.mod.common.client.render.models.blockbench.pose.ModelPartTransformation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ModelPartTransformation.class, remap = false)
abstract class ModelPartTransformationMixin {
    // Each part of a model has a formula for whether it is seen, nearly always the word "true". These two kinds of
    // formulas give the same value whatever they are given, so the formula engine does not have to be started.
    @WrapOperation(method = {"set", "apply"}, at = @At(value = "INVOKE",
            target = "Lcom/cobblemon/mod/common/util/MoLangExtensionsKt;resolveBoolean$default("
                    + "Lcom/bedrockk/molang/runtime/MoLangRuntime;Lcom/cobblemon/mod/common/api/molang/ExpressionLike;"
                    + "Ljava/util/Map;ILjava/lang/Object;)Z"), expect = 3)
    private boolean nimmerland$isSeen(MoLangRuntime runtime, ExpressionLike formula, Map<?, ?> context, int defaults,
            Object marker, Operation<Boolean> resolve) {
        if (formula instanceof SingleExpression single) {
            var inside = single.getExpr();
            var kind = inside.getClass();
            if (kind == BooleanExpression.class || kind == NumberExpression.class) {
                return inside.evaluate(null, null).asDouble() != 0.0;
            }
        }
        return resolve.call(runtime, formula, context, defaults, marker);
    }
}
