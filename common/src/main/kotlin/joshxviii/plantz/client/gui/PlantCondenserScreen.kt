package joshxviii.plantz.client.gui

import joshxviii.plantz.PazItems
import joshxviii.plantz.client.gui.almanac.PlantProfile
import joshxviii.plantz.inventory.PlantCondenserMenu
import joshxviii.plantz.pazResource
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import net.minecraft.world.entity.player.Inventory

class PlantCondenserScreen(
    val menu: PlantCondenserMenu,
    val inventory: Inventory,
    title: Component,
) : AbstractContainerScreen<PlantCondenserMenu>(menu, inventory, title, PlantCondenserMenu.IMAGE_WIDTH, PlantCondenserMenu.IMAGE_HEIGHT) {

    companion object {
        val BACKGROUND: Identifier = pazResource("textures/gui/plant_condenser/background.png")
        val SLOT: Identifier = pazResource("textures/gui/plant_condenser/slot.png")
        val SLOT_OVERLAY: Identifier = pazResource("textures/gui/plant_condenser/slot_overlay.png")
        val BUTTON: Identifier = pazResource("textures/gui/plant_condenser/condense_button.png")
        val BUTTON_DISABLED: Identifier = pazResource("textures/gui/plant_condenser/condense_button_disabled.png")

        private const val INFO_LEFT = 123
        private const val INFO_TOP = 9
        private const val INFO_WIDTH = 124
        private const val BUTTON_X = 50
        private const val BUTTON_Y = 97
        private const val COST_X = 71
        private const val COST_Y = 99
        private const val BUTTON_SIZE = 20
        private const val TEXT_COLOR = 0xFF404040.toInt()
        private const val WARNING_COLOR = 0xFFB3261E.toInt()
    }

    override fun init() {
        super.init()
        addRenderableWidget(
            PazButton(
                leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE,
                { minecraft.gameMode?.handleInventoryButtonClick(menu.containerId, PlantCondenserMenu.BUTTON_CONDENSE) },
                BUTTON, BUTTON, BUTTON_DISABLED,
                { menu.status == PlantCondenserMenu.Status.READY }
            )
        )
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, xm: Int, ym: Int) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, xm: Int, ym: Int, a: Float) {
        val xo = leftPos
        val yo = topPos

        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, xo, yo, 0f, 0f, imageWidth, imageHeight, 256, 256)

        val count = menu.requiredSlots
        val unlocked = !menu.centerStack.isEmpty
        if (unlocked && !menu.tier.isMax) for (i in 0 until count) {
            val x = xo + PlantCondenserMenu.ringX(count, i) - 1
            val y = yo + PlantCondenserMenu.ringY(count, i) - 1
            graphics.blit(RenderPipelines.GUI_TEXTURED, SLOT, x, y, 0f, 0f, 18, 18, 18, 18)
            graphics.blit(RenderPipelines.GUI_TEXTURED, SLOT_OVERLAY, x, y, 0f, 0f, 18, 18, 18, 18, ARGB.opaque(menu.tier.color))
        }

        val type = PlantCondenserMenu.entityTypeOf(menu.centerStack)
        if (type != null) {
            PlantProfile.extractTierPreview(graphics, type, menu.tier, xo + INFO_LEFT + 4, yo + INFO_TOP + 3, INFO_WIDTH - 8, xm, ym)
            extractCost(graphics, xo + COST_X, yo + COST_Y)
        }
    }

    private fun extractCost(graphics: GuiGraphicsExtractor, left: Int, y: Int) {
        val text = menu.sunCost.toString()
        val blocked = menu.status == PlantCondenserMenu.Status.NO_BATTERY || menu.status == PlantCondenserMenu.Status.NOT_ENOUGH_SUN
        graphics.text(font, text, left + 18, y + 5, if (blocked) WARNING_COLOR else TEXT_COLOR, false)
        graphics.item(PazItems.SUN.defaultInstance, left, y)
    }
}
