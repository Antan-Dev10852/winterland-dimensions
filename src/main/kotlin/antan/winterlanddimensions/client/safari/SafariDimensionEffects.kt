package antan.winterlanddimensions.client.safari

import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.client.render.DimensionEffects

@Environment(EnvType.CLIENT)
class SafariDimensionEffects : DimensionEffects.Overworld() {
    override fun getCloudsHeight(): Float = ClientSafariEffects.cloudHeight()
}
