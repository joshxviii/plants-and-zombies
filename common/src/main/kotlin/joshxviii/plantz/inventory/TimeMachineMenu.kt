package joshxviii.plantz.inventory

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazMenus
import joshxviii.plantz.api.TimeMachineManager
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack

class TimeMachineMenu(
    containerId: Int,
    val inventory: Inventory,
    val blockPos: BlockPos,
    private val syncedData: ContainerData = SimpleContainerData(SYNC_SIZE),
) : AbstractContainerMenu(PazMenus.TIME_MACHINE_MENU, containerId), SolarMenu {

    companion object {
        const val BUTTON_ADD_TIME = 0
        const val BUTTON_DEACTIVATE = 1
        const val SYNC_REMAINING_SECONDS = 0
        const val SYNC_STORED_SUN = 1
        const val SYNC_CONNECTED = 2
        const val SYNC_SIZE = 3
    }

    init {
        addStandardInventorySlots(inventory, 24, 101)
        addDataSlots(syncedData)
    }

    val remainingTicks: Int get() = syncedData.get(SYNC_REMAINING_SECONDS) * 20
    val storedSun: Int get() = syncedData.get(SYNC_STORED_SUN)
    override val requiredSun: Int get() = TimeMachineManager.ADD_TIME_SUN_COST
    override val availableSun: Int get() = storedSun
    val isConnected: Boolean get() = syncedData.get(SYNC_CONNECTED) != 0
    val isActive: Boolean get() = remainingTicks > 0

    val canAddTime: Boolean
        get() = isConnected && storedSun >= TimeMachineManager.ADD_TIME_SUN_COST && remainingTicks < TimeMachineManager.MAX_ACTIVE_TICKS

    override fun clickMenuButton(player: Player, buttonId: Int): Boolean {
        val machine = player.level().getBlockEntity(blockPos) as? TimeMachineBlockEntity ?: return false
        return when (buttonId) {
            BUTTON_ADD_TIME -> machine.tryAddTime()
            BUTTON_DEACTIVATE -> machine.tryDeactivate()
            else -> false
        }
    }

    override fun quickMoveStack(player: Player, slotIndex: Int): ItemStack = ItemStack.EMPTY

    override fun stillValid(player: Player): Boolean =
        player.level().getBlockState(blockPos).`is`(PazBlocks.TIME_MACHINE) &&
            player.distanceToSqr(blockPos.x + 0.5, blockPos.y + 0.5, blockPos.z + 0.5) <= 64.0
}
