package joshxviii.plantz.block.entity

import joshxviii.plantz.PazConfig
import joshxviii.plantz.platform.PazMenuProvider
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.TimeMachineData
import joshxviii.plantz.block.TimeMachineBlock
import joshxviii.plantz.block.TimeMachineBlock.Companion.FACING
import joshxviii.plantz.block.TimeMachineBlock.Companion.STATE
import joshxviii.plantz.block.TimeMachineState
import joshxviii.plantz.block.TimePortalBlock
import joshxviii.plantz.inventory.TimeMachineMenu
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.ticks.ContainerSingleItem.BlockContainerSingleItem
import net.minecraft.core.Direction
import net.minecraft.world.Containers
import joshxviii.plantz.PazItems
import joshxviii.plantz.api.SolarPowered
import joshxviii.plantz.api.getTimeMachineManager
import net.minecraft.world.inventory.ContainerData
import kotlin.jvm.optionals.getOrDefault
import joshxviii.plantz.api.SolarDisplaySource
import joshxviii.plantz.api.SolarDisplayState
import joshxviii.plantz.api.TimeMachineManager
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket

class TimeMachineBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState
) : BlockEntity(PazBlocks.TIME_MACHINE_ENTITY, worldPosition, blockState), PazMenuProvider<TimeMachineData>, SolarPowered {
    override val solarDisplay = SolarDisplayState()
    private var wasPowered = false

    var tickCount: Int = 0
    var activeTime: Int = 0
    var remainingTicks: Int = 0
        private set
    var storedSun: Int = 0
        private set
    var batteryConnected: Boolean = false
        private set

    override val solarLevel: Level? get() = level
    override val solarPos: BlockPos get() = blockPos

    private val syncedData = object : ContainerData {
        override fun get(index: Int): Int = when (index) {
            TimeMachineMenu.SYNC_REMAINING_SECONDS -> (remainingTicks + 19) / 20
            TimeMachineMenu.SYNC_STORED_SUN -> storedSun.coerceAtMost(Short.MAX_VALUE.toInt())
            TimeMachineMenu.SYNC_CONNECTED -> if (batteryConnected) 1 else 0
            TimeMachineMenu.SYNC_COST -> PazConfig.TIME_MACHINE_COST
            else -> 0
        }
        override fun set(index: Int, value: Int) {}
        override fun getCount(): Int = TimeMachineMenu.SYNC_SIZE
    }

    companion object {
        fun tick(level: Level, pos: BlockPos, state: BlockState, blockEntity: TimeMachineBlockEntity) {
            blockEntity.tickCount++
            if (state.getValue(STATE) == TimeMachineState.PORTAL) blockEntity.activeTime++
            else blockEntity.activeTime = 0
            if (level is ServerLevel) level.getTimeMachineManager().register(blockEntity)
        }
    }

    override fun getScreenOpeningData(player: ServerPlayer): TimeMachineData = TimeMachineData(blockPos)
    override fun getDisplayName(): Component  = Component.translatable("block.plantz.time_machine")
    override fun createMenu(containerId: Int, inventory: Inventory, player: Player): AbstractContainerMenu = TimeMachineMenu(containerId, inventory, blockPos, syncedData)

    override fun setChanged() {
        super.setChanged()
        (level as? ServerLevel)?.getTimeMachineManager()?.changed()
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        val serverLevel = level as? ServerLevel ?: return
        serverLevel.getTimeMachineManager().remove(this)
    }

    fun onRedstone(powered: Boolean) {
        if (powered && !wasPowered) tryAddTime()
        if (powered != wasPowered) {
            wasPowered = powered
            setChanged()
        }
    }

    fun refreshDisplay() {
        val level = level as? ServerLevel ?: return
        pushSolarState(level, batteryConnected, storedSun)
    }

    override fun solarCost(): Int? =
        if (remainingTicks >= TimeMachineManager.MAX_ACTIVE_TICKS) null else PazConfig.TIME_MACHINE_COST

    override fun refreshSolar(): Boolean = false

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket = ClientboundBlockEntityDataPacket.create(this)

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        output.putBoolean("plantz:Powered", wasPowered)
        solarDisplay.save(output)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        wasPowered = input.getBooleanOr("plantz:Powered", false)
        solarDisplay.load(input)
    }

    fun tryAddTime(): Boolean = (level as? ServerLevel)?.getTimeMachineManager()?.addTime(this) ?: false

    fun tryDeactivate(): Boolean = (level as? ServerLevel)?.getTimeMachineManager()?.deactivate(this) ?: false

    internal fun applySharedState(newState: TimeMachineState, charge: Int, facing: Direction, remaining: Int, sun: Int, connected: Boolean) {
        val level = level as? ServerLevel ?: return
        remainingTicks = remaining
        storedSun = sun
        batteryConnected = connected
        val oldState = blockState.getValue(STATE)
        val newBlockState = blockState.setValue(STATE, newState)
            .setValue(TimeMachineBlock.LEVEL, charge).setValue(FACING, facing)
        if (blockState != newBlockState) {
            if (oldState == TimeMachineState.INACTIVE && newState != TimeMachineState.INACTIVE) playSound(SoundEvents.COPPER_BULB_PLACE)
            else if (oldState != TimeMachineState.INACTIVE && newState == TimeMachineState.INACTIVE) playSound(SoundEvents.CRAFTER_CRAFT, 1.2f)
            level.setBlock(blockPos, newBlockState, 3)
        }
        updatePortal(newState)
        refreshDisplay()
    }

    fun updatePortal(state: TimeMachineState = blockState.getValue(STATE)) {
        val level = level as? ServerLevel ?: return
        val portalPos = blockPos.above().above()
        val portalState = level.getBlockState(portalPos)

        if (state == TimeMachineState.PORTAL) {
            if (portalState.`is`(PazBlocks.TIME_PORTAL)) {
                val facing = blockState.getValue(FACING)
                if (portalState.getValue(TimePortalBlock.FACING) != facing) {
                    level.setBlockAndUpdate(portalPos, portalState.setValue(TimePortalBlock.FACING, facing))
                }
                return
            }
            if (!portalState.canBeReplaced()) return
            playSound(SoundEvents.BEACON_ACTIVATE, 1.9f)
            level.setBlockAndUpdate(portalPos, PazBlocks.TIME_PORTAL.defaultBlockState().setValue(TimePortalBlock.FACING, blockState.getValue(FACING)))
        }
        else if (portalState.`is`(PazBlocks.TIME_PORTAL)) {
            playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.7f)
            level.setBlockAndUpdate(portalPos, Blocks.AIR.defaultBlockState())
        }
    }

    fun playSound(event: SoundEvent, pitch: Float = 1.0f) {
        level?.playSound(null, blockPos, event, SoundSource.BLOCKS, 1.0f, pitch)
    }
}