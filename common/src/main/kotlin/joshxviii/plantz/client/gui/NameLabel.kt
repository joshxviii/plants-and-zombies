package joshxviii.plantz.client.gui

import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.pazResource
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier

class NameLabel(
    private val plate: Plate? = null,
    private val color: Int = 0xFF3F2A14.toInt(),
) {
    class Plate(val texture: Identifier, val width: Int, val height: Int)

    fun extract(graphics: GuiGraphicsExtractor, font: Font, name: Component, tier: PlantTier?, x: Int, y: Int, areaWidth: Int, mouseX: Int, mouseY: Int) {
        plate?.let {
            graphics.blit(RenderPipelines.GUI_TEXTURED, it.texture, x + (areaWidth - it.width) / 2, y - 1, 0f, 0f, it.width, it.height, it.width, it.height)
        }

        val nameWidth = font.width(name)
        val overflow = nameWidth - areaWidth
        val textX = if (overflow > 0) x - scrollOffset(overflow) else x + (areaWidth - nameWidth) / 2
        graphics.enableScissor(x, y, x + areaWidth, y + font.lineHeight)
        graphics.text(font, name.visualOrderText, textX, y, color, false)
        graphics.disableScissor()

        if (tier != null) tierIcon(graphics, font, tier, x, y + SUBTITLE_OFFSET, mouseX, mouseY)
    }

    private fun scrollOffset(overflow: Int): Int {
        val move = overflow / SCROLL_PX_PER_MS
        val cycle = 2 * (HOLD_MS + move)
        val t = System.currentTimeMillis().toDouble() % cycle
        return when {
            t < HOLD_MS -> 0
            t < HOLD_MS + move -> ((t - HOLD_MS) / move * overflow).toInt()
            t < 2 * HOLD_MS + move -> overflow
            else -> (overflow - (t - 2 * HOLD_MS - move) / move * overflow).toInt()
        }
    }

    companion object {
        const val TIER_ICON_WIDTH = 15
        const val TIER_ICON_HEIGHT = 9
        private val TIER_ICONS = PlantTier.entries.associateWith { pazResource("textures/gui/almanac/tier_${it.value + 1}.png") }

        fun tierIcon(graphics: GuiGraphicsExtractor, font: Font, tier: PlantTier, x: Int, y: Int, mouseX: Int, mouseY: Int) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TIER_ICONS.getValue(tier), x, y, 0f, 0f, TIER_ICON_WIDTH, TIER_ICON_HEIGHT, TIER_ICON_WIDTH, TIER_ICON_HEIGHT)
            if (mouseX in x until x + TIER_ICON_WIDTH && mouseY in y until y + TIER_ICON_HEIGHT)
                graphics.setComponentTooltipForNextFrame(font, listOf(tier.displayName), mouseX, mouseY)
        }

        private const val HOLD_MS = 1000.0
        private const val SCROLL_PX_PER_MS = 0.02
        private const val SUBTITLE_OFFSET = 10
    }
}
