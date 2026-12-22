package joshxviii.plantz.block.entity

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazItems
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.block.SolarConverterBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.NonNullList
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.Containers
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

class SolarConverterBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
) : BlockEntity(PazBlocks.SOLAR_CONVERTER_ENTITY, worldPosition, blockState), WorldlyContainer {

    companion object {
        const val TRANSFER_INTERVAL = 8L
        private val SLOTS = intArrayOf(0)

        fun tick(level: Level, pos: BlockPos, state: BlockState, converter: SolarConverterBlockEntity) {
            if (Math.floorMod(level.gameTime + pos.asLong(), TRANSFER_INTERVAL) != 0L) return
            if (state.getValue(SolarConverterBlock.POWERED)) converter.storeIntoBattery(level, pos)
            else converter.drainFromBattery(level, pos)
        }
    }

    private val items: NonNullList<ItemStack> = NonNullList.withSize(1, ItemStack.EMPTY)

    private fun drainFromBattery(level: Level, pos: BlockPos) {
        if (!items[0].isEmpty) return
        val battery = SolarPower.findBatteries(level, pos, 1).firstOrNull() ?: return
        battery.removeSun(1)
        items[0] = PazItems.SUN.defaultInstance
        setChanged()
    }

    private fun storeIntoBattery(level: Level, pos: BlockPos) {
        val stack = items[0]
        if (stack.isEmpty) return
        val battery = SolarPower.findBatteries(level, pos).firstOrNull { !it.isFull() } ?: return
        battery.addSun(1)
        stack.shrink(1)
        setChanged()
    }

    override fun getContainerSize(): Int = 1
    override fun getMaxStackSize(): Int = 1
    override fun isEmpty(): Boolean = items[0].isEmpty
    override fun getItem(slot: Int): ItemStack = items[slot]

    override fun removeItem(slot: Int, amount: Int): ItemStack {
        val result = ContainerHelper.removeItem(items, slot, amount)
        if (!result.isEmpty) setChanged()
        return result
    }

    override fun removeItemNoUpdate(slot: Int): ItemStack = ContainerHelper.takeItem(items, slot)

    override fun setItem(slot: Int, stack: ItemStack) {
        items[slot] = stack
        stack.limitSize(getMaxStackSize(stack))
        setChanged()
    }

    override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = items[slot].isEmpty && stack.`is`(PazItems.SUN)
    override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this, player)
    override fun clearContent() = items.clear()

    override fun getSlotsForFace(side: Direction): IntArray = SLOTS
    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, direction: Direction?): Boolean = canPlaceItem(slot, stack)
    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, direction: Direction): Boolean = true

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        super.preRemoveSideEffects(pos, state)
        level?.let { Containers.dropContents(it, pos, items) }
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        ContainerHelper.saveAllItems(output, items)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        items.clear()
        ContainerHelper.loadAllItems(input, items)
    }
}
