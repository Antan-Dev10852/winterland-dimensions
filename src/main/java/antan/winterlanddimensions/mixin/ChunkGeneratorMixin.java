package antan.winterlanddimensions.mixin;

import antan.winterlanddimensions.dimension.winter.WinterDimension;
import antan.winterlanddimensions.dimension.winter.WinterTransformer;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
    @Inject(method = "generateFeatures", at = @At("TAIL"))
    private void winterland$winterize(StructureWorldAccess world, Chunk chunk, StructureAccessor structureAccessor, CallbackInfo ci) {
        if (WinterDimension.isWinter(world.toServerWorld())) {
            WinterTransformer.INSTANCE.apply(world, chunk, (ChunkGenerator) (Object) this);
        }
    }
}
