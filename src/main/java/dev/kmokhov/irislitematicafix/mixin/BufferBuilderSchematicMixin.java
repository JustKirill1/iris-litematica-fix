package dev.kmokhov.irislitematicafix.mixin;

import dev.kmokhov.irislitematicafix.SchematicLightFix;
import fi.dy.masa.litematica.render.schematic.buffers.BufferBuilderSchematic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Caps Litematica's fake block-light channel on block model vertices while an Iris shader pack is
 * active (see {@link SchematicLightFix}).
 */
@Mixin(value = BufferBuilderSchematic.class, remap = false)
public abstract class BufferBuilderSchematicMixin {
    // addSchematicVertex(float x, float y, float z, int color, float u, float v,
    //                    int overlayCoords, int lightCoords, float nx, float ny, float nz)
    @ModifyVariable(method = "addSchematicVertex", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int irislitematicafix$capFakeBlockLight(int lightCoords) {
        return SchematicLightFix.capFakeBlockLight(lightCoords);
    }
}
