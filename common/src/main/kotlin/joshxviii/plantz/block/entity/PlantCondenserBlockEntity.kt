package joshxviii.plantz.block.entity

import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazCriteria
import joshxviii.plantz.api.SolarPowered
import joshxviii.plantz.api.SolarDisplayState
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.item.component.TypedEntityData
import joshxviii.plantz.block.PlantCondenserBlock
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.PlantCondenserData
import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.inventory.PlantCondenserMenu
import joshxviii.plantz.platform.PazMenuProvider
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.NonNullList
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.Containers
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

class PlantCondenserBlockEntity(
    worldPosition: BlockPos,
    blockState: BlockState,
    val outerSlots: Int = DEFAULT_OUTER_SLOTS,
) : BlockEntity(PazBlocks.PLANT_CONDENSER_BLOCK_ENTITY, worldPosition, blockState), PazMenuProvider<PlantCondenserData>, WorldlyContainer, SolarPowered {

    companion object {
        const val DEFAULT_OUTER_SLOTS = 6
        const val CENTER_SLOT = 0
        const val SYNC_AVAILABLE_SUN = 0
        const val SYNC_BATTERY_COUNT = 1
        const val SYNC_COST = 2
        const val SYNC_SIZE = 3

        fun outputSlot(outerSlots: Int): Int = outerSlots + 1

        fun upgraded(stack: ItemStack): ItemStack {
            val entityData = stack.get(DataComponents.ENTITY_DATA) ?: return stack
            val tag = entityData.copyTagWithoutId()
            tag.putInt("tier", PlantTier.tierOf(stack).next().ordinal)
            return stack.copy().also { it.set(DataComponents.ENTITY_DATA, TypedEntityData.of(entityData.type(), tag)) }
        }

        fun referenceStack(container: Container, outerSlots: Int): ItemStack {
            val center = container.getItem(CENTER_SLOT)
            if (!center.isEmpty) return center
            return (1..outerSlots).map { container.getItem(it) }.firstOrNull { !it.isEmpty } ?: ItemStack.EMPTY
        }

        fun requiredSlots(container: Container, outerSlots: Int): Int {
            val reference = referenceStack(container, outerSlots)
            return if (reference.isEmpty) outerSlots else (outerSlots - PlantTier.tierOf(reference).value).coerceAtLeast(1)
        }

        fun canSeedCenter(container: Container, outerSlots: Int, stack: ItemStack): Boolean =
            PlantCondenserMenu.isCondensable(stack) && (1..outerSlots).all {
                val ring = container.getItem(it)
                ring.isEmpty || PlantCondenserMenu.matchesCenter(ring, stack)
            }

        fun canPlaceInSlot(container: Container, outerSlots: Int, slot: Int, stack: ItemStack): Boolean {
            val center = container.getItem(CENTER_SLOT)
            val reference = referenceStack(container, outerSlots)
            return when {
                slot == CENTER_SLOT -> if (center.isEmpty) canSeedCenter(container, outerSlots, stack) else PlantCondenserMenu.matchesCenter(center, stack)
                slot in 1..requiredSlots(container, outerSlots) -> !reference.isEmpty && PlantCondenserMenu.matchesCenter(reference, stack)
                else -> false
            }
        }

        fun nextFillSlot(container: Container, outerSlots: Int, stack: ItemStack): Int {
            if (stack.isEmpty) return -1
            val center = container.getItem(CENTER_SLOT)
            if (center.isEmpty) return if (canSeedCenter(container, outerSlots, stack)) CENTER_SLOT else -1
            if (!PlantCondenserMenu.matchesCenter(center, stack)) return -1
            val limit = minOf(stack.maxStackSize, container.maxStackSize)
            var best = -1
            var bestCount = Int.MAX_VALUE
            for (slot in CENTER_SLOT..requiredSlots(container, outerSlots)) {
                val existing = container.getItem(slot)
                if (!existing.isEmpty && !ItemStack.isSameItemSameComponents(existing, stack)) continue
                if (existing.count >= limit) continue
                if (existing.count < bestCount) {
                    best = slot
                    bestCount = existing.count
                }
            }
            return best
        }
    }

    private val items: NonNullList<ItemStack> = NonNullList.withSize(outerSlots + 2, ItemStack.EMPTY)

    override val solarDisplay = SolarDisplayState()
    private var wasPowered = false

    fun onRedstone(powered: Boolean) {
        if (powered && !wasPowered) condense(null)
        if (powered != wasPowered) {
            wasPowered = powered
            setChanged()
        }
    }

    fun analogSignal(): Int {
        val required = requiredSlots(this, outerSlots)
        val total = required + 1
        val filled = (CENTER_SLOT..required).count { !items[it].isEmpty }
        return when (filled) {
            0 -> 0
            total -> 15
            else -> (filled * 14 / total).coerceAtLeast(1)
        }
    }

    fun condense(player: ServerPlayer?): Boolean {
        val level = level as? ServerLevel ?: return false
        val center = items[CENTER_SLOT]
        if (center.isEmpty || !PlantCondenserMenu.isCondensable(center)) return false
        val tier = PlantTier.tierOf(center)
        val ringCount = requiredSlots(this, outerSlots)
        for (i in 1..ringCount) {
            val packet = items[i]
            if (packet.isEmpty || !PlantCondenserMenu.matchesCenter(center, packet)) return false
        }
        val result = upgraded(center.copyWithCount(1))
        val outIndex = outputSlot(outerSlots)
        val output = items[outIndex]
        if (!output.isEmpty && (!ItemStack.isSameItemSameComponents(output, result) || output.count >= output.maxStackSize)) return false
        if (!SolarPower.consumeSun(level, blockPos, PazConfig.PLANT_CONDENSER_COST * (tier.value + 1))) return false
        for (i in CENTER_SLOT..ringCount) {
            val packet = items[i]
            packet.shrink(1)
            if (packet.isEmpty) items[i] = ItemStack.EMPTY
        }
        if (output.isEmpty) items[outIndex] = result else output.grow(1)
        setChanged()
        player?.let { PazCriteria.USE_PLANT_CONDENSER.trigger(it, PlantTier.tierOf(result)) }
        PlantCondenserBlock.pulse(level, blockPos)
        level.playSound(null, blockPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.6f)
        level.playSound(null, blockPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0f, 1.2f)
        return true
    }

    fun refreshDisplay() {
        val level = level as? ServerLevel ?: return
        refreshSolar()
        if (networkConnected != solarDisplay.connected) {
            networkConnected = solarDisplay.connected
            updateOpen()
        }
    }

    override val solarLevel: net.minecraft.world.level.Level? get() = level
    override val solarPos: BlockPos get() = blockPos

    override fun solarCost(): Int? {
        val reference = referenceStack(this, outerSlots)
        if (reference.isEmpty || !PlantCondenserMenu.isCondensable(reference)) return null
        return PazConfig.PLANT_CONDENSER_COST * (PlantTier.tierOf(reference).value + 1)
    }

    fun tickDisplay(level: net.minecraft.world.level.Level) {
        if (Math.floorMod(level.gameTime + blockPos.asLong(), SolarPower.REFRESH_INTERVAL.toLong()) == 0L) refreshDisplay()
    }

    override fun setChanged() {
        super.setChanged()
        refreshDisplay()
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket = ClientboundBlockEntityDataPacket.create(this)

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)

    private val syncedData = object : ContainerData {
        override fun get(index: Int): Int {
            val level = level ?: return 0
            return when (index) {
                SYNC_AVAILABLE_SUN -> SolarPower.getSun(level, blockPos).coerceAtMost(Short.MAX_VALUE.toInt())
                SYNC_BATTERY_COUNT -> SolarPower.findBatteries(level, blockPos).size
                SYNC_COST -> PazConfig.PLANT_CONDENSER_COST
                else -> 0
            }
        }
        override fun set(index: Int, value: Int) {}
        override fun getCount(): Int = SYNC_SIZE
    }

    private var viewers = 0
    private var networkConnected = false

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
        val open = networkConnected || viewers > 0
        if (state.getValue(PlantCondenserBlock.OPEN) != open) level.setBlock(blockPos, state.setValue(PlantCondenserBlock.OPEN, open), 3)
    }

    override fun getContainerSize(): Int = items.size
    override fun isEmpty(): Boolean = items.all { it.isEmpty }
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

    override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this, player)
    override fun clearContent() = items.clear()

    override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = canPlaceInSlot(this, outerSlots, slot, stack)

    override fun getSlotsForFace(side: Direction): IntArray =
        if (side == Direction.DOWN) intArrayOf(outputSlot(outerSlots)) else IntArray(outerSlots + 1) { it }

    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, direction: Direction?): Boolean =
        canPlaceItem(slot, stack) && slot == nextFillSlot(this, outerSlots, stack)

    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, direction: Direction): Boolean =
        slot == outputSlot(outerSlots)

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        super.preRemoveSideEffects(pos, state)
        level?.let { Containers.dropContents(it, pos, items) }
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        ContainerHelper.saveAllItems(output, items)
        output.putBoolean("plantz:Powered", wasPowered)
        solarDisplay.save(output)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        items.clear()
        ContainerHelper.loadAllItems(input, items)
        wasPowered = input.getBooleanOr("plantz:Powered", false)
        solarDisplay.load(input)
    }

    private fun openingData() = PlantCondenserData(blockPos, outerSlots)

    override fun getScreenOpeningData(player: ServerPlayer): PlantCondenserData = openingData()
    override fun getDisplayName(): Component = Component.translatable("block.plantz.plant_condenser")
    override fun createMenu(containerId: Int, inventory: Inventory, player: Player): AbstractContainerMenu =
        PlantCondenserMenu(containerId, inventory, openingData(), ContainerLevelAccess.create(level!!, blockPos), this, syncedData)
}
