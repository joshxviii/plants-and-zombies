package joshxviii.plantz.gui

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier

class NameTierLabel(
    private val plate: Plate? = null,
    private val color: Int = 0xFF3F2A14.toInt(),
) {
    class Plate(val texture: Identifier, val width: Int, val height: Int)

    fun extract(graphics: GuiGraphicsExtractor, font: Font, name: Component, subtitle: Component?, x: Int, y: Int, areaWidth: Int) {
        plate?.let {
            graphics.blit(RenderPipelines.GUI_TEXTURED, it.texture, x + (areaWidth - it.width) / 2, y - 1, 0f, 0f, it.width, it.height, it.width, it.height)
        }

        val nameWidth = font.width(name)
        val overflow = nameWidth - areaWidth
        val textX = if (overflow > 0) x - scrollOffset(overflow) else x + (areaWidth - nameWidth) / 2
        graphics.enableScissor(x, y, x + areaWidth, y + font.lineHeight)
        graphics.text(font, name.visualOrderText, textX, y, color, false)
        graphics.disableScissor()

        if (subtitle != null) {
            val subtitleY = y + SUBTITLE_OFFSET
            graphics.enableScissor(x, subtitleY, x + areaWidth, subtitleY + font.lineHeight)
            graphics.text(font, subtitle.visualOrderText, x, subtitleY, color, true)
            graphics.disableScissor()
        }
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
        private const val HOLD_MS = 1000.0
        private const val SCROLL_PX_PER_MS = 0.02
        private const val SUBTITLE_OFFSET = 11
    }
}
