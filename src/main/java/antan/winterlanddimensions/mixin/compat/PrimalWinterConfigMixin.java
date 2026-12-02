package antan.winterlanddimensions.mixin.compat;

import antan.winterlanddimensions.compat.PrimalWinterCompat;
import java.util.Collection;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.alcatrazescapee.primalwinter.platform.FabricConfig", remap = false)
public abstract class PrimalWinterConfigMixin {
    @Inject(method = "winterDimensions", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void winterland$restrictDimensions(CallbackInfoReturnable<Collection<RegistryKey<World>>> cir) {
        cir.setReturnValue(PrimalWinterCompat.adjustDimensions(cir.getReturnValue()));
    }
}
