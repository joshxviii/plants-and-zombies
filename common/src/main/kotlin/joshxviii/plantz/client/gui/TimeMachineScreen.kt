package joshxviii.plantz.client.gui

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazItems
import joshxviii.plantz.api.TimeMachineManager
import joshxviii.plantz.block.TimeMachineBlock
import joshxviii.plantz.block.TimeMachineState
import joshxviii.plantz.client.gui.Fonts.withFont
import joshxviii.plantz.inventory.TimeMachineMenu
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.ARGB
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.Slot

class TimeMachineScreen(
    val menu: TimeMachineMenu,
    val inventory: Inventory,
    title: Component,
) : AbstractContainerScreen<TimeMachineMenu>(menu, inventory, title, 208, 183) {

    var activeTime: Int = 0
    private var activateButton: PazButton? = null
    private var deactivateButton: PazButton? = null

    companion object {
        val BACKGROUND: Identifier = pazResource("textures/gui/time_machine/background.png")
        val BUTTON: Identifier = pazResource("textures/gui/time_machine/activate_button.png")
        val BUTTON_DISABLED: Identifier = pazResource("textures/gui/time_machine/activate_button_disabled.png")
        val DEACTIVATE_BUTTON: Identifier = pazResource("textures/gui/time_machine/deactivate_button.png")

        private const val BUTTON_X = 36
        private const val BUTTON_Y = 34
        private const val BUTTON_SIZE = 20
        private const val COST_X = 62
        private const val COST_Y = 36
        private const val DISPLAY_X = 119
        private const val DISPLAY_Y = 20
        private const val TEXT_COLOR = 0xFFFFFFFF.toInt()
        private const val WARNING_COLOR = 0xFFFF5555.toInt()
    }

    override fun init() {
        super.init()
        val xo = (width - imageWidth) / 2
        val yo = (height - imageHeight) / 2
        this.leftPos = xo
        this.topPos = yo
        activateButton = addRenderableWidget(
            PazButton(
                xo + BUTTON_X, yo + BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE,
                { minecraft.gameMode?.handleInventoryButtonClick(menu.containerId, TimeMachineMenu.BUTTON_ACTIVATE) },
                BUTTON, BUTTON, BUTTON_DISABLED,
                { menu.canActivate }
            )
        )
        deactivateButton = addRenderableWidget(
            PazButton(
                xo + BUTTON_X, yo + BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE,
                { minecraft.gameMode?.handleInventoryButtonClick(menu.containerId, TimeMachineMenu.BUTTON_DEACTIVATE) },
                DEACTIVATE_BUTTON, DEACTIVATE_BUTTON, DEACTIVATE_BUTTON
            )
        )
        updateButtons()
    }

    private fun updateButtons() {
        activateButton?.visible = !menu.isActive
        deactivateButton?.visible = menu.isActive
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, xm: Int, ym: Int) {}

    override fun extractBackground(graphics: GuiGraphicsExtractor, xm: Int, ym: Int, a: Float) {
        val xo = leftPos
        val yo = topPos


        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, xo, yo, 0f, 0f, imageWidth, imageHeight, 256, 256)

        if (menu.isActive) {
            val timer = Component.literal(formatTime(menu.remainingTicks)).withoutShadow().withStyle(ChatFormatting.RED).withFont(Fonts.DOT_DISPLAY)
            graphics.outlineText(font, timer, xo + DISPLAY_X, yo + DISPLAY_Y, ARGB.opaque(0xFFFFFF), 0)
        }

        if (!menu.isActive) extractCost(graphics, xo + COST_X, yo + COST_Y)
    }

    private fun extractCost(graphics: GuiGraphicsExtractor, left: Int, y: Int) {
        val blocked = !menu.isActive && !menu.canActivate
        graphics.item(PazItems.SUN.defaultInstance, left, y)
        graphics.text(font, TimeMachineManager.ACTIVATION_SUN_COST.toString(), left + 18, y + 5, if (blocked) WARNING_COLOR else TEXT_COLOR, true)
    }

    private fun formatTime(ticks: Int): String {
        val totalSeconds = (ticks + 19) / 20
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    fun hasPower(): Boolean {
        val state = minecraft.level?.getBlockState(menu.blockPos) ?: return false
        return state.`is`(PazBlocks.TIME_MACHINE) && state.getValue(TimeMachineBlock.STATE) == TimeMachineState.ACTIVE
    }

    override fun containerTick() {
        updateButtons()
        if (hasPower()) {
            activeTime++
            if (activeTime == 1) playPoweredSound()
        }
        else activeTime = 0
    }

    fun playPoweredSound() {
        val sound = SoundEvents.COPPER_BULB_TURN_ON
        minecraft.soundManager.play(SimpleSoundInstance.forUI(sound, 1.0f))
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val xo = leftPos + 152
        val yo = topPos + 28

        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        return super.mouseDragged(event, dx, dy)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (event.isEscape) {
            this.minecraft.player!!.closeContainer()
            return true
        } else return super.keyPressed(event)
    }

    override fun resize(width: Int, height: Int) {
        super.resize(width, height)
    }

}