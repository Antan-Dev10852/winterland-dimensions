package antan.winterlanddimensions.mixin;

import antan.winterlanddimensions.safari.SafariAccess;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "dropXp", at = @At("HEAD"), cancellable = true, require = 0)
    private void winterland$keepSafariExperience(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity player && SafariAccess.keepsExperience(player)) {
            ci.cancel();
        }
    }
}
