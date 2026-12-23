package joshxviii.plantz.inventory

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazCriteria
import joshxviii.plantz.PazMenus
import joshxviii.plantz.PlantCondenserData
import joshxviii.plantz.block.PlantCondenserBlock
import joshxviii.plantz.block.entity.PlantCondenserBlockEntity
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.item.SeedPacketItem
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.TypedEntityData
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class PlantCondenserMenu(
    containerId: Int,
    val inventory: Inventory,
    val data: PlantCondenserData,
    private val access: ContainerLevelAccess = ContainerLevelAccess.NULL,
    private val condenser: Container = SimpleContainer(data.outerSlots + 2),
    private val syncedData: ContainerData = SimpleContainerData(PlantCondenserBlockEntity.SYNC_SIZE),
) : AbstractContainerMenu(PazMenus.PLANT_CONDENSER_MENU, containerId), SolarMenu {

    enum class Status { NO_BATTERY, NEEDS_PACKET, OUTPUT_BLOCKED, NOT_ENOUGH_SUN, NEEDS_MORE_PACKETS, READY }

    companion object {
        const val BUTTON_CONDENSE = 0
        const val IMAGE_WIDTH = 256
        const val IMAGE_HEIGHT = 212
        const val RING_CENTER_X = 57
        const val RING_CENTER_Y = 58
        const val MIN_RING_RADIUS = 30
        const val MAX_RING_RADIUS = 44
        const val INVENTORY_TOP = 120
        const val SLOT_SPACING = 20.0
        const val INVENTORY_LEFT = 47
        const val OUTPUT_X = 111
        const val OUTPUT_Y = 50

        fun entityTypeOf(stack: ItemStack): EntityType<*>? =
            if (stack.item is SeedPacketItem) stack.get(DataComponents.ENTITY_DATA)?.type() else null

        fun isCondensable(stack: ItemStack): Boolean = entityTypeOf(stack) != null && !PlantTier.tierOf(stack).isMax

        fun matchesCenter(center: ItemStack, stack: ItemStack): Boolean {
            val type = entityTypeOf(center) ?: return false
            return entityTypeOf(stack) == type && PlantTier.tierOf(stack) == PlantTier.tierOf(center)
        }

        fun ringX(count: Int, index: Int): Int = RING_CENTER_X + (ringRadius(count) * cos(ringAngle(count, index))).roundToInt() - 8
        fun ringY(count: Int, index: Int): Int = RING_CENTER_Y + (ringRadius(count) * sin(ringAngle(count, index))).roundToInt() - 8
        private fun ringAngle(count: Int, index: Int): Double = -PI / 2 + index * 2 * PI / count

        fun ringRadius(outerSlots: Int): Int = ceil(outerSlots * SLOT_SPACING / (2 * PI)).toInt().coerceIn(MIN_RING_RADIUS, MAX_RING_RADIUS)
    }

    val outerSlots: Int = data.outerSlots
    private val layoutCounts: List<Int> = (0 until PlantTier.entries.size - 1).map { (outerSlots - it).coerceAtLeast(1) }.distinct()

    val centerSlot: Slot
    val surroundingSlots: List<Slot>
    val outputSlot: Slot

    private val firstPlayerSlot: Int

    init {
        access.execute { level, pos -> (level.getBlockEntity(pos) as? PlantCondenserBlockEntity)?.startOpen() }
        centerSlot = addSlot(object : Slot(condenser, PlantCondenserBlockEntity.CENTER_SLOT, RING_CENTER_X - 8, RING_CENTER_Y - 8) {
            override fun mayPlace(itemStack: ItemStack): Boolean =
                PlantCondenserBlockEntity.canPlaceInSlot(condenser, outerSlots, PlantCondenserBlockEntity.CENTER_SLOT, itemStack)
        })
        surroundingSlots = layoutCounts.flatMap { count ->
            (0 until count).map { i ->
                addSlot(object : Slot(condenser, 1 + i, ringX(count, i), ringY(count, i)) {
                    override fun mayPlace(itemStack: ItemStack): Boolean = isActive() && matchesCenter(referenceStack, itemStack)
                    override fun isActive(): Boolean = !referenceStack.isEmpty && requiredSlots == count
                })
            }
        }
        outputSlot = addSlot(object : Slot(condenser, PlantCondenserBlockEntity.outputSlot(outerSlots), OUTPUT_X, OUTPUT_Y) {
            override fun mayPlace(itemStack: ItemStack): Boolean = false
        })
        firstPlayerSlot = slots.size
        addStandardInventorySlots(inventory, INVENTORY_LEFT, INVENTORY_TOP)
        addDataSlots(syncedData)
    }

    val centerStack: ItemStack get() = condenser.getItem(PlantCondenserBlockEntity.CENTER_SLOT)
    val referenceStack: ItemStack get() = PlantCondenserBlockEntity.referenceStack(condenser, outerSlots)
    val tier: PlantTier get() = PlantTier.tierOf(referenceStack)
    val sunCost: Int get() = PlantCondenserBlockEntity.sunCost(tier)
    override val requiredSun: Int get() = sunCost
    override val availableSun: Int get() = syncedData.get(PlantCondenserBlockEntity.SYNC_AVAILABLE_SUN)
    val batteryCount: Int get() = syncedData.get(PlantCondenserBlockEntity.SYNC_BATTERY_COUNT)
    val requiredSlots: Int get() = PlantCondenserBlockEntity.requiredSlots(condenser, outerSlots)
    val missingPackets: Int get() = surroundingSlots.count { it.isActive && (it.item.isEmpty || !matchesCenter(referenceStack, it.item)) }
    val outputStack: ItemStack get() = outputSlot.item
    private val preview: ItemStack get() = upgraded(centerStack.copyWithCount(1))
    val outputBlocked: Boolean
        get() = !outputStack.isEmpty &&
            (!ItemStack.isSameItemSameComponents(outputStack, preview) || outputStack.count >= outputStack.maxStackSize)

    val status: Status
        get() = when {
            batteryCount == 0 -> Status.NO_BATTERY
            centerStack.isEmpty || tier.isMax -> Status.NEEDS_PACKET
            outputBlocked -> Status.OUTPUT_BLOCKED
            availableSun < sunCost -> Status.NOT_ENOUGH_SUN
            missingPackets > 0 -> Status.NEEDS_MORE_PACKETS
            else -> Status.READY
        }

    override fun clickMenuButton(player: Player, buttonId: Int): Boolean {
        if (buttonId != BUTTON_CONDENSE || status != Status.READY) return false
        access.execute { level, pos ->
            if (level !is ServerLevel) return@execute
            val cost = sunCost
            val result = preview
            val ringCount = requiredSlots
            if (!SolarPower.consumeSun(level, pos, cost)) return@execute
            consumeOne(PlantCondenserBlockEntity.CENTER_SLOT)
            for (i in 1..ringCount) consumeOne(i)
            val output = outputStack
            if (output.isEmpty) outputSlot.set(result) else output.grow(1)
            (player as? ServerPlayer)?.let { PazCriteria.USE_PLANT_CONDENSER.trigger(it, PlantTier.tierOf(result)) }
            condenser.setChanged()
            PlantCondenserBlock.pulse(level, pos)
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.6f)
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0f, 1.2f)
            broadcastChanges()
        }
        return true
    }

    private fun consumeOne(index: Int) {
        val stack = condenser.getItem(index)
        stack.shrink(1)
        if (stack.isEmpty) condenser.setItem(index, ItemStack.EMPTY)
    }

    private fun upgraded(stack: ItemStack): ItemStack {
        val entityData = stack.get(DataComponents.ENTITY_DATA) ?: return stack
        val tag = entityData.copyTagWithoutId()
        tag.putInt("tier", PlantTier.tierOf(stack).next().ordinal)
        return stack.copy().also { it.set(DataComponents.ENTITY_DATA, TypedEntityData.of(entityData.type(), tag)) }
    }

    override fun quickMoveStack(player: Player, slotIndex: Int): ItemStack {
        val slot = slots[slotIndex]
        if (!slot.hasItem()) return ItemStack.EMPTY
        val stack = slot.item
        if (slotIndex < firstPlayerSlot) {
            val clicked = stack.copy()
            if (!moveItemStackTo(stack, firstPlayerSlot, slots.size, true)) return ItemStack.EMPTY
            if (stack.isEmpty) slot.setByPlayer(ItemStack.EMPTY) else slot.setChanged()
            return clicked
        }
        var moved = false
        while (!stack.isEmpty) {
            val index = PlantCondenserBlockEntity.nextFillSlot(condenser, outerSlots, stack)
            if (index < 0) break
            val existing = condenser.getItem(index)
            if (existing.isEmpty) condenser.setItem(index, stack.split(1)) else {
                existing.grow(1)
                stack.shrink(1)
            }
            moved = true
        }
        if (!moved) return ItemStack.EMPTY
        condenser.setChanged()
        if (stack.isEmpty) slot.setByPlayer(ItemStack.EMPTY) else slot.setChanged()
        return ItemStack.EMPTY
    }

    override fun removed(player: Player) {
        super.removed(player)
        access.execute { level, pos ->
            (level.getBlockEntity(pos) as? PlantCondenserBlockEntity)?.stopOpen()
        }
    }

    override fun stillValid(player: Player): Boolean = stillValid(access, player, PazBlocks.PLANT_CONDENSER_BLOCK)
}
