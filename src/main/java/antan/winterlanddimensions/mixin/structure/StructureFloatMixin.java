package antan.winterlanddimensions.mixin.structure;

import antan.winterlanddimensions.structure.ExternalStructures;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(Structure.class)
public abstract class StructureFloatMixin {
    @Inject(method = "getValidStructurePosition", at = @At("RETURN"), cancellable = true)
    private void winterland$noFloating(Structure.Context context, CallbackInfoReturnable<Optional<Structure.StructurePosition>> cir) {
        Optional<Structure.StructurePosition> result = cir.getReturnValue();
        if (result.isEmpty() || !ExternalStructures.INSTANCE.isCustomSource(context.biomeSource())) {
            return;
        }
        int x = result.get().position().getX();
        int z = result.get().position().getZ();
        int y = result.get().position().getY();
        int ground = context.chunkGenerator().getHeightOnGround(x, z, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig());
        if (y > ground + ExternalStructures.INSTANCE.maxFloatHeight()) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
