package antan.winterlanddimensions.client.winter

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.winter.WinterDimension
import antan.winterlanddimensions.dimension.winter.WinterSounds
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.client.sound.MovingSoundInstance
import net.minecraft.client.sound.SoundInstance
import net.minecraft.sound.SoundCategory

@Environment(EnvType.CLIENT)
class WindSoundInstance(private val player: ClientPlayerEntity) :
    MovingSoundInstance(WinterSounds.WIND, SoundCategory.AMBIENT, SoundInstance.createRandom()) {

    init {
        repeat = true
        repeatDelay = 0
        relative = true
        attenuationType = SoundInstance.AttenuationType.NONE
        volume = 0.01f
    }

    override fun tick() {
        val cfg = ConfigManager.config.winter.weather
        if (player.isRemoved || !WinterDimension.isWinter(player.world) || !cfg.windAmbience) {
            setDone()
            return
        }
        val sheltered = if (player.world.isSkyVisible(player.blockPos.up())) 1.0f else 0.35f
        volume = (cfg.windVolume * (0.5f + 0.5f * ClientWinterEffects.stormBlend) * sheltered).coerceIn(0.01f, 1.0f)
        pitch = 0.8f + 0.2f * ClientWinterEffects.stormBlend
    }

    override fun shouldAlwaysPlay(): Boolean = true
}
