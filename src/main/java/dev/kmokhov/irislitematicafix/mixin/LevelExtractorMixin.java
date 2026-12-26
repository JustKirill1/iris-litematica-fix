package dev.kmokhov.irislitematicafix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.irisshaders.iris.vertices.ImmediateState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Litematica builds its schematic chunk meshes inside {@link LevelExtractor#extract}.
 * Iris 1.12.x sets {@link ImmediateState#isRenderingLevel} only for {@code LevelRenderer.render},
 * so with a shader pack those meshes were built in the plain BLOCK vertex format while Iris'
 * terrain programs read them in the extended TERRAIN format (wrong stride: missing/garbled ghosts).
 * Mark the whole extraction as level rendering, as Iris itself should.
 */
@Mixin(value = LevelExtractor.class, remap = false)
public abstract class LevelExtractorMixin {
    @WrapMethod(method = "extract")
    private void irislitematicafix$extendVertexFormatDuringExtract(
            DeltaTracker deltaTracker, Camera camera, float partialTick, Operation<Void> original) {
        boolean previous = ImmediateState.isRenderingLevel;
        ImmediateState.isRenderingLevel = true;
        try {
            original.call(deltaTracker, camera, partialTick);
        } finally {
            ImmediateState.isRenderingLevel = previous;
        }
    }
}
