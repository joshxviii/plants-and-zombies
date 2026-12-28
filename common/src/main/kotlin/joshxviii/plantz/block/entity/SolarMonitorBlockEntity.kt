package joshxviii.plantz.block.entity

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.api.SolarDisplaySource
import joshxviii.plantz.api.SolarDisplayState
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.block.SolarMonitorBlock
import net.minecraft.core.BlockPos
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
) : BlockEntity(PazBlocks.SOLAR_MONITOR_ENTITY, worldPosition, blockState), SolarDisplaySource {

    companion object {
        const val REFRESH_INTERVAL = 10L
        const val DISCONNECTED = -1

        fun tick(level: Level, pos: BlockPos, state: BlockState, monitor: SolarMonitorBlockEntity) {
            if (Math.floorMod(level.gameTime + pos.asLong(), REFRESH_INTERVAL) == 0L) monitor.refresh(level, pos, state)
        }
    }

    override val solarDisplay = SolarDisplayState().also { it.update(DISCONNECTED, true) }

    private fun refresh(level: Level, pos: BlockPos, state: BlockState) {
        val batteries = SolarPower.findBatteries(level, pos) { SolarMonitorBlock.isConnectionFace(state, it) }
        val connected = batteries.isNotEmpty()
        val sun = if (connected) batteries.sumOf { it.getStoredSun() } else DISCONNECTED
        if (solarDisplay.update(sun, true)) {
            setChanged()
            level.sendBlockUpdated(pos, state, state, 3)
        }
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
