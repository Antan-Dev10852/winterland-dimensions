package antan.winterlanddimensions.dimension.winter

import antan.winterlanddimensions.WinterlandDimensions
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.sound.SoundEvent

object WinterSounds {
    val WIND: SoundEvent = SoundEvent.of(WinterlandDimensions.id("ambient.wind"))

    fun register() {
        Registry.register(Registries.SOUND_EVENT, WIND.id, WIND)
    }
}
