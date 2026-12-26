package dev.kmokhov.irislitematicafix.mixin;

import dev.kmokhov.irislitematicafix.SchematicLightFix;
import fi.dy.masa.litematica.render.schematic.block.FluidModelRendererSchematic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Caps Litematica's fake block-light channel on schematic fluid vertices while an Iris shader pack
 * is active (fluids bypass {@code BufferBuilderSchematic.addSchematicVertex}).
 */
@Mixin(value = FluidModelRendererSchematic.class, remap = false)
public abstract class FluidModelRendererSchematicMixin {
    // vertexWithOffset(BufferBuilderSchematic builder, float x, float y, float z,
    //                  int color, float u, float v, int lightCoords)
    @ModifyVariable(method = "vertexWithOffset", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int irislitematicafix$capFakeBlockLight(int lightCoords) {
        return SchematicLightFix.capFakeBlockLight(lightCoords);
    }
}
