package joshxviii.plantz.block.entity

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazComponents
import joshxviii.plantz.PazItems
import joshxviii.plantz.PazSounds
import joshxviii.plantz.block.SunBatteryBlock
import joshxviii.plantz.item.component.StoredSun
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.ticks.ContainerSingleItem.BlockContainerSingleItem

class SunBatteryBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
) : BlockEntity(
    PazBlocks.SUN_BATTERY_BLOCK_ENTITY, worldPosition, blockState
), BlockContainerSingleItem {

    companion object {
        fun findAttachedSunBatteries(level: Level, targetPos: BlockPos, hasSunAmount: Int = 0): List<SunBatteryBlockEntity> =
            Direction.entries.mapNotNull { dir ->
                val batteryPos = targetPos.relative(dir)
                val be = level.getBlockEntity(batteryPos) as? SunBatteryBlockEntity ?: return@mapNotNull null
                val state = be.blockState
                if (!state.`is`(PazBlocks.SUN_BATTERY_BLOCK)) return@mapNotNull null
                val supportDir = (state.block as SunBatteryBlock).getConnectedDirection(state).opposite
                if (batteryPos.relative(supportDir) != targetPos) return@mapNotNull null
                if (hasSunAmount > 0 && !be.hasSun(hasSunAmount)) return@mapNotNull null
                be
            }

        fun findAttachedSunBattery(level: Level, targetPos: BlockPos, hasSunAmount: Int = 0): SunBatteryBlockEntity? =
            findAttachedSunBatteries(level, targetPos, hasSunAmount).firstOrNull()

        fun getSun(level: Level, targetPos: BlockPos): Int =
            findAttachedSunBatteries(level, targetPos).sumOf { it.getStoredSun() }

        fun consumeSun(level: Level, targetPos: BlockPos, amount: Int): Boolean {
            if (amount <= 0) return true
            val batteries = findAttachedSunBatteries(level, targetPos)
            if (batteries.sumOf { it.getStoredSun() } < amount) return false
            var remaining = amount
            for (battery in batteries) {
                val take = minOf(remaining, battery.getStoredSun())
                if (take > 0) battery.removeSun(take)
                remaining -= take
                if (remaining <= 0) break
            }
            return true
        }
    }

    fun getStoredSun(): Int = batteryItem.get(PazComponents.STORED_SUN)?.storedSun ?: 0
    fun getSunLevel(): Int = batteryItem.get(PazComponents.STORED_SUN)?.getLevel() ?: 0

    private var batteryItem: ItemStack = PazItems.SUN_BATTERY.defaultInstance

    fun getStoredSunPercent(): Float {
        return batteryItem.get(PazComponents.STORED_SUN)?.storagePercentage() ?: 0f
    }

    fun addSun(amount: Int) {
        val newStoredSun = batteryItem.get(PazComponents.STORED_SUN)?.addSun(amount) ?: StoredSun(amount)
        batteryItem.set(PazComponents.STORED_SUN, newStoredSun)
        level?.let {
            it.playSound(null, blockPos, PazSounds.SUN_PICKUP, SoundSource.BLOCKS, 0.1f, getStoredSunPercent()+1.3f+(it.random.nextFloat()*0.3f))
        }
        updateLevel(newStoredSun.getLevel())
    }

    fun removeSun(amount: Int) {
        val newStoredSun = batteryItem.get(PazComponents.STORED_SUN)?.removeSun(amount) ?: StoredSun()
        batteryItem.set(PazComponents.STORED_SUN, newStoredSun)
        updateLevel(newStoredSun.getLevel())
    }

    fun hasSun(amount: Int): Boolean = batteryItem.get(PazComponents.STORED_SUN)?.hasSun(amount) ?: false
    fun isFull(): Boolean = batteryItem.get(PazComponents.STORED_SUN)?.isFull() ?: false

    fun updateLevel(sunLevel: Int) {
        level?.setBlock(blockPos, blockState.setValue(SunBatteryBlock.LEVEL, sunLevel), 3)
    }

    override fun canTakeItem(into: Container, slot: Int, itemStack: ItemStack): Boolean {
        return false
    }

    override fun applyImplicitComponents(components: DataComponentGetter) {
        super.applyImplicitComponents(components)
        batteryItem.set(PazComponents.STORED_SUN, components.get(PazComponents.STORED_SUN) ?: StoredSun())
    }

    override fun getContainerBlockEntity(): BlockEntity = this

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        super.preRemoveSideEffects(pos, state)// drops items
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        if (!batteryItem.isEmpty) output.store("BatteryItem", ItemStack.CODEC, batteryItem)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        batteryItem = input.read("BatteryItem", ItemStack.CODEC).orElse(ItemStack.EMPTY)?: ItemStack.EMPTY
    }

    override fun getTheItem(): ItemStack {
        return batteryItem
    }

    override fun setTheItem(itemStack: ItemStack) {
        if (!itemStack.`is`(PazItems.SUN_BATTERY)) return
        batteryItem = itemStack
    }

}