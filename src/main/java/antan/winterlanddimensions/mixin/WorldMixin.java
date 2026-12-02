package antan.winterlanddimensions.mixin;

import antan.winterlanddimensions.dimension.winter.WinterDimension;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void winterland$forceSnow(float delta, CallbackInfoReturnable<Float> cir) {
        if (WinterDimension.forcesSnow((World) (Object) this)) {
            cir.setReturnValue(1.0f);
        }
    }
}
