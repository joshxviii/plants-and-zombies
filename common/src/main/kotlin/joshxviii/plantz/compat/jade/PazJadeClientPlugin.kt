package joshxviii.plantz.compat.jade

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.SunBatteryBlock
import joshxviii.plantz.entity.plant.Plant
import joshxviii.plantz.gui.ZombieRaidOverlay
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import snownee.jade.api.BlockAccessor
import snownee.jade.api.EntityAccessor
import snownee.jade.api.IEntityComponentProvider
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IWailaClientRegistration
import snownee.jade.api.IWailaPlugin
import snownee.jade.api.ITooltip
import snownee.jade.api.JadeIds
import snownee.jade.api.TooltipPosition
import snownee.jade.api.WailaPlugin
import snownee.jade.api.config.IPluginConfig
import snownee.jade.api.ui.Rect2f
import snownee.jade.impl.ui.TextElementImpl

object PlantTierNameProvider : IEntityComponentProvider {
    override fun getUid(): Identifier = pazResource("plant_tier_name")
    override fun getDefaultPriority(): Int = 10101

    override fun appendTooltip(tooltip: ITooltip, accessor: EntityAccessor, config: IPluginConfig) {
        val plant = accessor.entity as? Plant ?: return
        if (plant.customName == null || plant.tier.value <= 0) return
        val id = Identifier.fromNamespaceAndPath("jade", "object_name")

        tooltip.replace(id, Component.translatable("item.plantz.seed_packet.description", plant.name.copy().withStyle(ChatFormatting.WHITE), plant.tier.title))
    }
}

@WailaPlugin
class PazJadeClientPlugin : IWailaPlugin {
    override fun registerClient(registration: IWailaClientRegistration) {
        registration.registerProgressClient(SunBatteryProgress)
        registration.registerEntityComponent(PlantTierNameProvider, Plant::class.java)
        registration.addRayTraceCallback { result, accessor, accessor1 ->
            if ((accessor as? BlockAccessor)?.blockState?.`is`(PazBlocks.SUN_BATTERY_BLOCK) == true) accessor.serverData.remove(JadeIds.UNIVERSAL_ITEM_STORAGE.toString())
            return@addRayTraceCallback accessor
        }

        registration.addTooltipCollectedCallback { element, accessor ->
            ZombieRaidOverlay.getHudBounds()?.let {
                element.y = it.bottom()
            }
        }
    }
}