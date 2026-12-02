package antan.winterlanddimensions.mixin.structure;

import antan.winterlanddimensions.structure.ExternalStructures;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.world.gen.chunk.placement.StructurePlacement;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructurePlacement.class)
public abstract class StructurePlacementMixin {
    @Inject(method = "shouldGenerate", at = @At("RETURN"), cancellable = true)
    private void winterland$applyFrequency(StructurePlacementCalculator calculator, int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        double frequency = ExternalStructures.frequencyFor(((StructurePlacementCalculatorAccessor) calculator).winterland$getBiomeSource());
        if (frequency >= 1.0) {
            return;
        }
        ChunkRandom random = new ChunkRandom(new CheckedRandom(0L));
        random.setCarverSeed(calculator.getStructureSeed() ^ 0x57A11E5L, chunkX, chunkZ);
        if (random.nextDouble() >= frequency) {
            cir.setReturnValue(false);
        }
    }
}
