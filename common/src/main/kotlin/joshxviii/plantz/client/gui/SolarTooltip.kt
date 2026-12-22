package joshxviii.plantz.client.gui

import joshxviii.plantz.PazItems
import joshxviii.plantz.inventory.SolarMenu
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component

object SolarTooltip {
    const val SUN_COLOR = 0xFFDF66
    const val WARNING_COLOR = 0xFF5555

    fun create(required: Int, available: Int, header: Component? = null): Tooltip {
        val sun = Component.translatable("gui.plantz.stored_sun", available, required)
            .withStyle { it.withColor(if (available >= required) SUN_COLOR else WARNING_COLOR) }
        return Tooltip.create(header?.copy()?.append("\n")?.append(sun) ?: sun)
    }

    fun create(menu: SolarMenu, header: Component? = null): Tooltip = create(menu.requiredSun, menu.availableSun, header)
}

fun AbstractWidget.setSolarTooltip(menu: SolarMenu?) = setTooltip(menu?.let { SolarTooltip.create(it) })
