package antan.winterlanddimensions.mixin;

import antan.winterlanddimensions.spawn.GeneratedPackProvider;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProvider;
import net.minecraft.resource.VanillaDataPackProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResourcePackManager.class)
public abstract class ResourcePackManagerMixin {
    @Shadow
    @Final
    @Mutable
    private Set<ResourcePackProvider> providers;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void winterland$addGeneratedPack(ResourcePackProvider[] providers, CallbackInfo ci) {
        boolean dataManager = false;
        for (ResourcePackProvider provider : this.providers) {
            if (provider instanceof VanillaDataPackProvider) {
                dataManager = true;
                break;
            }
        }
        if (!dataManager) {
            return;
        }
        Set<ResourcePackProvider> extended = new LinkedHashSet<>(this.providers);
        extended.add(new GeneratedPackProvider());
        this.providers = extended;
    }
}
