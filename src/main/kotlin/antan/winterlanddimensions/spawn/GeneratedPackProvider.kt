package antan.winterlanddimensions.spawn

import antan.winterlanddimensions.dimension.safari.SafariWorldgenGenerator
import net.minecraft.resource.DirectoryResourcePack
import net.minecraft.resource.ResourcePackInfo
import net.minecraft.resource.ResourcePackPosition
import net.minecraft.resource.ResourcePackProfile
import net.minecraft.resource.ResourcePackProvider
import net.minecraft.resource.ResourcePackSource
import net.minecraft.resource.ResourceType
import net.minecraft.text.Text
import java.nio.file.Files
import java.util.Optional
import java.util.function.Consumer

class GeneratedPackProvider : ResourcePackProvider {
    override fun register(profileAdder: Consumer<ResourcePackProfile>) {
        val root = SafariSpawnGenerator.packRoot
        SafariSpawnGenerator.ensurePackMeta()
        SafariWorldgenGenerator.generate(root)
        if (!Files.isDirectory(root)) return
        val info = ResourcePackInfo(
            "winterlanddimensions/generated",
            Text.literal("Winterland Dimensions Generated"),
            ResourcePackSource.BUILTIN,
            Optional.empty()
        )
        val profile = ResourcePackProfile.create(
            info,
            DirectoryResourcePack.DirectoryBackedFactory(root),
            ResourceType.SERVER_DATA,
            ResourcePackPosition(true, ResourcePackProfile.InsertionPosition.TOP, false)
        )
        if (profile != null) profileAdder.accept(profile)
    }
}
