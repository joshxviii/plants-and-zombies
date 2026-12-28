package joshxviii.plantz.api

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.SolarConverterBlock
import joshxviii.plantz.block.SolarTubeBlock
import joshxviii.plantz.block.SunBatteryBlock
import joshxviii.plantz.block.entity.SunBatteryBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

object SolarPower {

    fun attachedBattery(level: Level, batteryPos: BlockPos, supportPos: BlockPos): SunBatteryBlockEntity? {
        val be = level.getBlockEntity(batteryPos) as? SunBatteryBlockEntity ?: return null
        val state = be.blockState
        if (!state.`is`(PazBlocks.SUN_BATTERY_BLOCK)) return null
        val supportDir = (state.block as SunBatteryBlock).getConnectedDirection(state).opposite
        return if (batteryPos.relative(supportDir) == supportPos) be else null
    }

    fun findBatteries(level: Level, pos: BlockPos, minSun: Int = 0, faces: (Direction) -> Boolean = { true }): List<SunBatteryBlockEntity> {
        val found = LinkedHashMap<BlockPos, SunBatteryBlockEntity>()
        for (dir in Direction.entries) {
            if (!faces(dir)) continue
            val neighbourPos = pos.relative(dir).immutable()
            val neighbourState = level.getBlockState(neighbourPos)
            if (neighbourState.`is`(PazBlocks.SUN_BATTERY_BLOCK)) {
                attachedBattery(level, neighbourPos, pos)?.let { found[neighbourPos] = it }
            } else if (neighbourState.block is SolarTubeBlock && neighbourState.getValue(SolarTubeBlock.connectionProperty(dir.opposite)).isConnected) {
                SolarTubeBlock.collectBatteries(level, neighbourPos, found)
            } else if (neighbourState.block is SolarConverterBlock && SolarTubeBlock.getConnection(level, neighbourPos, dir.opposite, level.getBlockState(pos)).isConnected) {
                SolarTubeBlock.collectBatteries(level, neighbourPos, found)
            }
        }
        return found.values.filter { minSun <= 0 || it.hasSun(minSun) }
    }

    fun findBattery(level: Level, pos: BlockPos, minSun: Int = 0): SunBatteryBlockEntity? =
        findBatteries(level, pos, minSun).firstOrNull()

    fun isConnected(level: Level, pos: BlockPos): Boolean = findBatteries(level, pos).isNotEmpty()

    fun getSun(level: Level, pos: BlockPos): Int = findBatteries(level, pos).sumOf { it.getStoredSun() }

    fun consumeSun(level: Level, pos: BlockPos, amount: Int): Boolean {
        if (amount <= 0) return true
        val batteries = findBatteries(level, pos)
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

interface SolarPowered {
    val solarLevel: Level?
    val solarPos: BlockPos

    fun solarBatteries(minSun: Int = 0): List<SunBatteryBlockEntity> =
        solarLevel?.let { SolarPower.findBatteries(it, solarPos, minSun) } ?: emptyList()

    fun isSolarConnected(): Boolean = solarBatteries().isNotEmpty()

    fun availableSun(): Int = solarBatteries().sumOf { it.getStoredSun() }

    fun consumeSun(amount: Int): Boolean = solarLevel?.let { SolarPower.consumeSun(it, solarPos, amount) } ?: false
}
