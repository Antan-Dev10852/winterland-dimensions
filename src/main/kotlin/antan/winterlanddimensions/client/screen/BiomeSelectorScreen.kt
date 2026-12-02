package antan.winterlanddimensions.client.screen

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.network.SelectBiomePayload
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.ButtonTextures
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.tooltip.Tooltip
import net.minecraft.client.gui.widget.TexturedButtonWidget
import net.minecraft.text.Text

@Environment(EnvType.CLIENT)
class BiomeSelectorScreen(typeList: String) : Screen(Text.translatable("screen.winterlanddimensions.biome_selector")) {
    private val types = typeList.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    private val slots = mutableListOf<Triple<String, Int, Int>>()
    private var left = 0
    private var top = 0

    override fun init() {
        left = (width - PANEL_WIDTH) / 2
        top = (height - PANEL_HEIGHT) / 2
        slots.clear()
        types.take(COLUMNS * ROWS).forEachIndexed { index, type ->
            val x = left + GRID_LEFT + (index % COLUMNS) * (BUTTON_WIDTH + GAP)
            val y = top + GRID_TOP + (index / COLUMNS) * (BUTTON_HEIGHT + GAP)
            val button = TexturedButtonWidget(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, BUTTON, { choose(type) }, Text.translatable("biome.${WinterlandDimensions.MOD_ID}.safari_$type"))
            button.setTooltip(Tooltip.of(Text.translatable("guide.${WinterlandDimensions.MOD_ID}.$type")))
            addDrawableChild(button)
            slots.add(Triple(type, x, y))
        }
    }

    private fun choose(type: String) {
        ClientPlayNetworking.send(SelectBiomePayload(type))
        close()
    }

    override fun renderBackground(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.renderBackground(context, mouseX, mouseY, delta)
        context.drawTexture(BACKGROUND, left, top, 0f, 0f, PANEL_WIDTH, PANEL_HEIGHT, 256, 256)
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        context.drawText(textRenderer, title, left + (PANEL_WIDTH - textRenderer.getWidth(title)) / 2, top + 9, TITLE_COLOR, false)
        slots.forEach { (type, x, y) ->
            val color = TYPE_COLORS[type] ?: 0xA8A878
            context.fill(x + 4, y + 4, x + 10, y + BUTTON_HEIGHT - 4, 0xFF000000.toInt() or color)
            val name = Text.translatable("biome.${WinterlandDimensions.MOD_ID}.safari_$type")
            val lines = textRenderer.wrapLines(name, BUTTON_WIDTH - 16).take(2)
            val startY = y + (BUTTON_HEIGHT - lines.size * 9) / 2 + 1
            lines.forEachIndexed { i, line ->
                context.drawText(textRenderer, line, x + 13, startY + i * 9, 0xFFFFFF, true)
            }
        }
    }

    override fun shouldPause(): Boolean = false

    companion object {
        private const val PANEL_WIDTH = 248
        private const val PANEL_HEIGHT = 196
        private const val COLUMNS = 3
        private const val ROWS = 6
        private const val BUTTON_WIDTH = 74
        private const val BUTTON_HEIGHT = 24
        private const val GAP = 4
        private const val GRID_LEFT = 9
        private const val GRID_TOP = 22
        private const val TITLE_COLOR = 0x3A2A10
        private val BACKGROUND = WinterlandDimensions.id("textures/gui/biome_selector.png")
        private val BUTTON = ButtonTextures(
            WinterlandDimensions.id("biome_selector/button"),
            WinterlandDimensions.id("biome_selector/button_highlighted")
        )
        private val TYPE_COLORS = mapOf(
            "normal" to 0xA8A77A, "fire" to 0xEE8130, "water" to 0x6390F0, "electric" to 0xF7D02C,
            "grass" to 0x7AC74C, "ice" to 0x96D9D6, "fighting" to 0xC22E28, "poison" to 0xA33EA1,
            "ground" to 0xE2BF65, "flying" to 0xA98FF3, "psychic" to 0xF95587, "bug" to 0xA6B91A,
            "rock" to 0xB6A136, "ghost" to 0x735797, "dragon" to 0x6F35FC, "dark" to 0x705746,
            "steel" to 0xB7B7CE, "fairy" to 0xD685AD
        )
    }
}
