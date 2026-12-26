package dev.kmokhov.irislitematicafix.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import fi.dy.masa.litematica.render.schematic.WorldRendererSchematic;
import net.irisshaders.iris.api.v0.IrisApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Litematica binds its own LINEAR/LINEAR sampler for Sampler0. Vanilla's {@code sampleNearest}
 * shader snaps UVs to texel centres so LINEAR still looks pixel-crisp, but with an Iris shader pack
 * the substituted terrain program samples the atlas directly: LINEAR magnification turns the
 * schematic blocks into a bilinear blur. Sodium's world terrain uses FilterMode.NEAREST for the
 * same sampler, so use the NEAREST clamp-to-edge sampler while a shader pack is active.
 */
@Mixin(value = WorldRendererSchematic.class, remap = false)
public abstract class WorldRendererSchematicMixin {
    @Inject(method = "getGpuSampler", at = @At("HEAD"), cancellable = true)
    private void irislitematicafix$useNearestSamplerUnderShaders(CallbackInfoReturnable<GpuSampler> cir) {
        if (IrisApi.getInstance().isShaderPackInUse()) {
            cir.setReturnValue(RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        }
    }
}
