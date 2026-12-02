package antan.winterlanddimensions.mixin.structure;

import antan.winterlanddimensions.structure.ExternalStructures;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Structure.class)
public abstract class StructureMixin {
    @Inject(method = "getValidBiomes", at = @At("RETURN"), cancellable = true)
    private void winterland$extendBiomes(CallbackInfoReturnable<RegistryEntryList<Biome>> cir) {
        cir.setReturnValue(ExternalStructures.extend((Structure) (Object) this, cir.getReturnValue()));
    }
}
