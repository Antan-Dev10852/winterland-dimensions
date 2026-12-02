package antan.winterlanddimensions.mixin;

import antan.winterlanddimensions.safari.SafariAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "dropInventory", at = @At("HEAD"), cancellable = true)
    private void winterland$keepSafariInventory(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity player && SafariAccess.keepsInventory(player)) {
            ci.cancel();
        }
    }
}
