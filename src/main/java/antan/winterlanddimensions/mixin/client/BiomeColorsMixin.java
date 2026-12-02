package antan.winterlanddimensions.mixin.client;

import antan.winterlanddimensions.client.safari.ClientSafariEffects;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
    @Inject(method = "getGrassColor", at = @At("RETURN"), cancellable = true)
    private static void winterland$grass(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ClientSafariEffects.tint(pos, cir.getReturnValueI(), false));
    }

    @Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
    private static void winterland$foliage(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ClientSafariEffects.tint(pos, cir.getReturnValueI(), true));
    }
}
