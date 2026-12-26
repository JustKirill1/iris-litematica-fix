package dev.kmokhov.irislitematicafix;

import fi.dy.masa.litematica.config.Configs;
import net.irisshaders.iris.api.v0.IrisApi;

public final class SchematicLightFix {
    // Litematica's fake lighting writes block light 15 (full torch) into every schematic vertex.
    // Vanilla's lightmap takes max(block, sky) so that is just fullbright, but Iris shader packs
    // add separate block light on top of sun/sky light, blowing out daytime colours. Capping the
    // fake block-light channel keeps ghosts readable at night without the daylight overexposure.
    private static final int MAX_FAKE_BLOCK_LIGHT = 10 * 16;

    private SchematicLightFix() {
    }

    public static int capFakeBlockLight(int lightCoords) {
        if (!IrisApi.getInstance().isShaderPackInUse()
                || !Configs.Visuals.ENABLE_SCHEMATIC_FAKE_LIGHTING.getBooleanValue()) {
            return lightCoords;
        }

        // Both nibble-packed and smooth light coords store block brightness in the low byte
        // (level * 16, 0..240) and sky brightness in bits 16..23.
        int blockLight = lightCoords & 0xFF;
        if (blockLight <= MAX_FAKE_BLOCK_LIGHT) {
            return lightCoords;
        }

        return (lightCoords & ~0xFF) | MAX_FAKE_BLOCK_LIGHT;
    }
}
