package joshxviii.plantz.client.gui

import joshxviii.plantz.PazItems
import joshxviii.plantz.inventory.SolarMenu
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component

object SolarTooltip {
    const val SUN_COLOR = 0xFFDF66
    const val WARNING_COLOR = 0xFF5555

    fun create(required: Int, available: Int): Tooltip =
        Tooltip.create(
            Component.literal("$available / $required ")
                .append(PazItems.SUN.defaultInstance.hoverName)
                .withStyle { it.withColor(if (available >= required) SUN_COLOR else WARNING_COLOR) }
        )

    fun create(menu: SolarMenu): Tooltip = create(menu.requiredSun, menu.availableSun)
}

fun AbstractWidget.setSolarTooltip(menu: SolarMenu?) = setTooltip(menu?.let { SolarTooltip.create(it) })
