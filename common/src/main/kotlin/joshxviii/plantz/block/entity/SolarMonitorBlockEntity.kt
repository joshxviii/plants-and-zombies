package joshxviii.plantz.block.entity

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.api.SolarPowered
import joshxviii.plantz.api.SolarDisplayState
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.block.SolarMonitorBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

class SolarMonitorBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
) : BlockEntity(PazBlocks.SOLAR_MONITOR_ENTITY, worldPosition, blockState), SolarPowered {

    companion object {

        fun tick(level: Level, pos: BlockPos, state: BlockState, monitor: SolarMonitorBlockEntity) {
            if (Math.floorMod(level.gameTime + pos.asLong(), SolarPower.REFRESH_INTERVAL.toLong()) == 0L) monitor.refresh(level, pos, state)
        }
    }

    override val solarDisplay = SolarDisplayState()
    override val solarLevel: Level? get() = level
    override val solarPos: BlockPos get() = blockPos

    override fun solarCost(): Int = 0

    override fun solarFaces(): (Direction) -> Boolean = { SolarMonitorBlock.isConnectionFace(blockState, it) }

    private fun refresh(level: Level, pos: BlockPos, state: BlockState) {
        if (refreshSolar()) setChanged()
        val connected = solarDisplay.connected
        if (state.getValue(SolarMonitorBlock.ACTIVE) != connected) {
            level.setBlock(pos, state.setValue(SolarMonitorBlock.ACTIVE, connected), 3)
        }
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket = ClientboundBlockEntityDataPacket.create(this)

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        solarDisplay.save(output)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        solarDisplay.load(input)
    }
}
