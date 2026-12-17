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

    companion object {
        val BACKGROUND: Identifier = pazResource("textures/gui/time_machine/background.png")
        val BUTTON: Identifier = pazResource("textures/gui/time_machine/activate_button.png")
        val BUTTON_HOVER: Identifier = pazResource("textures/gui/time_machine/activate_button_hover.png")
        val BUTTON_DISABLED: Identifier = pazResource("textures/gui/time_machine/activate_button_disabled.png")

        private const val BUTTON_X = 36
        private const val BUTTON_Y = 34
        private const val BUTTON_SIZE = 20
        private const val COST_X = 62
        private const val COST_Y = 36
        private const val TIMER_X = 152
        private const val TIMER_Y = 50
        private const val TEXT_COLOR = 0xFFFFFFFF.toInt()
        private const val WARNING_COLOR = 0xFFFF5555.toInt()
    }

    override fun init() {
        super.init()
        val xo = (width - imageWidth) / 2
        val yo = (height - imageHeight) / 2
        this.leftPos = xo
        this.topPos = yo
        addRenderableWidget(
            PazButton(
                xo + BUTTON_X, yo + BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE,
                { minecraft.gameMode?.handleInventoryButtonClick(menu.containerId, TimeMachineMenu.BUTTON_ACTIVATE) },
                BUTTON, BUTTON, BUTTON_DISABLED,
                { menu.canActivate }
            )
        )
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, xm: Int, ym: Int) {}

    override fun extractBackground(graphics: GuiGraphicsExtractor, xm: Int, ym: Int, a: Float) {
        val xo = leftPos
        val yo = topPos


        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, xo, yo, 0f, 0f, imageWidth, imageHeight, 256, 256)

        val dimensionName = Component.translatable(minecraft.level?.dimensionTypeRegistration()?.registeredName ?: "").withStyle(ChatFormatting.GREEN)
        val wipText = Component.translatable("container.plantz.time_machine.display", dimensionName).withoutShadow().withStyle(ChatFormatting.RED).withFont(Fonts.DOT_DISPLAY)

        if (hasPower()) drawScrollingText(
            graphics,
            wipText,
            x = xo + 119,
            y = yo + 20,
            displayWidth = 68
        )

        extractCost(graphics, xo + COST_X, yo + COST_Y)
        if (menu.isActive) {
            val timer = Component.literal(formatTime(menu.remainingTicks))
            graphics.text(font, timer, xo + TIMER_X - font.width(timer) / 2, yo + TIMER_Y, TEXT_COLOR, true)
        }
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

    fun drawScrollingText(
        graphics: GuiGraphicsExtractor,
        text: Component,
        x: Int,
        y: Int,
        displayWidth: Int,
        pixelsPerTick: Float = 0.75f,
        gap: Int = 20,
    ) {
        val pixelInterval = 2
        val textWidth = font.width(text)
//FF4545
        val textColor = ARGB.opaque(0xFFFFFF)
        val outlineColor = 0

        if (textWidth <= displayWidth) {
            graphics.outlineText(font, text, x, y, textColor, outlineColor)
            return
        }

        val loopWidth = textWidth + gap
        val scroll = (((activeTime * pixelsPerTick * pixelInterval) % loopWidth) / pixelInterval).toInt() * pixelInterval

        graphics.enableScissor(x, y - 1, x + displayWidth, y + font.lineHeight + 1)

        val x1 = x - scroll
        graphics.text(font, text, x1, y, textColor)
        graphics.text(font, text, x1 + loopWidth, y, textColor)

        graphics.disableScissor()
    }

    override fun containerTick() {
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