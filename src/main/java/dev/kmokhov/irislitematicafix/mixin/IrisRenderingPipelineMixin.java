package dev.kmokhov.irislitematicafix.mixin;

import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.vertices.ImmediateState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris clears {@link ImmediateState#isRenderingLevel} only at {@code LevelRenderer.render} RETURN,
 * after lower-priority RETURN injectors (MaLiLib world-last overlays, MiniHUD text) have already
 * drawn with the extended format. Clear it as soon as the shader pipeline finishes the level.
 */
@Mixin(value = IrisRenderingPipeline.class, remap = false)
public abstract class IrisRenderingPipelineMixin {
    @Inject(method = "finalizeLevelRendering", at = @At("RETURN"))
    private void irislitematicafix$clearLevelRenderState(CallbackInfo ci) {
        ImmediateState.isRenderingLevel = false;
    }
}
