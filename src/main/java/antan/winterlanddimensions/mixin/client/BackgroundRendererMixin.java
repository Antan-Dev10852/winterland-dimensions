package antan.winterlanddimensions.mixin.client;

import antan.winterlanddimensions.client.safari.ClientSafariEffects;
import antan.winterlanddimensions.client.winter.ClientWinterEffects;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void winterland$applyFog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (fogType != BackgroundRenderer.FogType.FOG_TERRAIN || camera.getSubmersionType() != CameraSubmersionType.NONE) {
            return;
        }
        float[] fog = ClientWinterEffects.fog(viewDistance);
        if (fog == null) {
            fog = ClientSafariEffects.fog(viewDistance);
        }
        if (fog == null) {
            return;
        }
        RenderSystem.setShaderFogStart(Math.min(RenderSystem.getShaderFogStart(), fog[0]));
        RenderSystem.setShaderFogEnd(Math.min(RenderSystem.getShaderFogEnd(), fog[1]));
    }
}
