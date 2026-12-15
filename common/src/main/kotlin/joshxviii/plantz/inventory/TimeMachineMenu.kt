package joshxviii.plantz.inventory

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazMenus
import net.minecraft.core.BlockPos
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.AbstractFurnaceMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class TimeMachineMenu(
    containerId: Int,
    val inventory: Inventory,
    val blockPos: BlockPos,
) : AbstractContainerMenu(PazMenus.TIME_MACHINE_MENU, containerId) {

    init {
        addStandardInventorySlots(inventory, 24, 101)
    }

    override fun quickMoveStack(player: Player, slotIndex: Int): ItemStack = ItemStack.EMPTY

    override fun stillValid(player: Player): Boolean =
        player.level().getBlockState(blockPos).`is`(PazBlocks.TIME_MACHINE) &&
            player.distanceToSqr(blockPos.x + 0.5, blockPos.y + 0.5, blockPos.z + 0.5) <= 64.0
}
