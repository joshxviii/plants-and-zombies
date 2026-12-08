package joshxviii.plantz.item

import net.minecraft.network.codec.ByteBufCodecs
import joshxviii.plantz.platform.PazPlatform
import joshxviii.plantz.platform.PazMenuProvider
import joshxviii.plantz.inventory.LetterMenu
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

class LetterItem(properties: Properties) : Item(properties) {

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        if (!level.isClientSide && player is ServerPlayer) {
            val handIndex = if (hand == InteractionHand.MAIN_HAND) 0 else 1
            PazPlatform.openMenu(player, object : PazMenuProvider<Int> {
                override fun getDisplayName(): Component = Component.translatable("gui.plantz.letter")

                override fun createMenu(
                    containerId: Int,
                    inventory: Inventory,
                    player: Player
                ): AbstractContainerMenu = LetterMenu(containerId, inventory, handIndex)

                override fun getScreenOpeningData(player: ServerPlayer): Int = handIndex
            }, ByteBufCodecs.INT)
        }
        player.awardStat(Stats.ITEM_USED.get(this))
        return InteractionResult.SUCCESS
    }

}