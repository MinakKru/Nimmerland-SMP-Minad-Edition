package nimmerland.clientperformance.mixin.modernfix;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import nimmerland.clientperformance.modernfix.KeptModels;
import org.embeddedt.modernfix.duck.IExtendedModelBakery;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With its option "dynamic_resources", ModernFix builds a model when somebody asks for it by name, and then forgets it.
 * Blocks and plain items are remembered further up. Everything else that calls ModelManager.getModel is not: Cobblemon
 * does so in every frame for each Poké Ball, Pokédex or TM on the screen. Each time the model is built again, and the
 * game waits for the one lock that all threads hold while they build theirs.
 *
 * <p>All three methods are added by ModernFix's own mixin, and only if the option is on. So this one comes after it
 * (its priority is 1000), and nothing here is required: without the option there is nothing to do.
 */
@Mixin(value = ModelBakery.class, priority = 1500)
abstract class ModelBakeryMixin {
    /** Each resource reload makes a new bakery, so no model outlives its textures here. */
    @Unique private final KeptModels nimmerland$kept = new KeptModels();

    @Dynamic("Added by ModernFix")
    @WrapMethod(method = "loadBakedModelDynamic", remap = false, require = 0, expect = 0)
    private BakedModel nimmerland$keepModel(ModelResourceLocation name, Operation<BakedModel> build) {
        var model = nimmerland$kept.find(name);
        if (model != null) return model;
        return nimmerland$kept.build(name, build::call, ((IExtendedModelBakery) this).mfix$getLock());
    }

    // Before this moment other mods still exchange models, and some of them look at the first ones too early.
    @Dynamic("Added by ModernFix")
    @Inject(method = "mfix$finishLoading", at = @At("TAIL"), remap = false, require = 0, expect = 0)
    private void nimmerland$open(CallbackInfo callback) {
        nimmerland$kept.open();
    }

    // Once per client tick, on the render thread.
    @Dynamic("Added by ModernFix")
    @Inject(method = "mfix$tick", at = @At("HEAD"), remap = false, require = 0, expect = 0)
    private void nimmerland$tick(CallbackInfo callback) {
        nimmerland$kept.tick();
    }
}
