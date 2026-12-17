package joshxviii.plantz.block.entity

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.PlantCondenserBlock
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.PlantCondenserData
import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.inventory.PlantCondenserMenu
import joshxviii.plantz.platform.PazMenuProvider
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

class PlantCondenserBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
    val outerSlots: Int = DEFAULT_OUTER_SLOTS,
) : BlockEntity(PazBlocks.PLANT_CONDENSER_BLOCK_ENTITY, worldPosition, blockState), PazMenuProvider<PlantCondenserData> {

    companion object {
        const val DEFAULT_OUTER_SLOTS = 6
        const val SUN_PER_TIER = 32
        const val CENTER_SLOT = 0
        const val SYNC_AVAILABLE_SUN = 0
        const val SYNC_BATTERY_COUNT = 1
        const val SYNC_SIZE = 2

        fun sunCost(tier: PlantTier): Int = SUN_PER_TIER * (tier.value + 1)
    }

    private val syncedData = object : ContainerData {
        override fun get(index: Int): Int {
            val level = level ?: return 0
            return when (index) {
                SYNC_AVAILABLE_SUN -> SolarPower.getSun(level, blockPos).coerceAtMost(Short.MAX_VALUE.toInt())
                SYNC_BATTERY_COUNT -> SolarPower.findBatteries(level, blockPos).size
                else -> 0
            }
        }
        override fun set(index: Int, value: Int) {}
        override fun getCount(): Int = SYNC_SIZE
    }

    private var viewers = 0

    fun startOpen() {
        viewers++
        updateOpen()
    }

    fun stopOpen() {
        viewers = (viewers - 1).coerceAtLeast(0)
        updateOpen()
    }

    private fun updateOpen() {
        val level = level ?: return
        val state = blockState
        if (!state.`is`(PazBlocks.PLANT_CONDENSER_BLOCK)) return
        val open = viewers > 0
        if (state.getValue(PlantCondenserBlock.OPEN) != open) level.setBlock(blockPos, state.setValue(PlantCondenserBlock.OPEN, open), 3)
    }

    private fun openingData() = PlantCondenserData(blockPos, outerSlots)

    override fun getScreenOpeningData(player: ServerPlayer): PlantCondenserData = openingData()
    override fun getDisplayName(): Component = Component.translatable("block.plantz.plant_condenser")
    override fun createMenu(containerId: Int, inventory: Inventory, player: Player): AbstractContainerMenu =
        PlantCondenserMenu(containerId, inventory, openingData(), ContainerLevelAccess.create(level!!, blockPos), syncedData)
}
