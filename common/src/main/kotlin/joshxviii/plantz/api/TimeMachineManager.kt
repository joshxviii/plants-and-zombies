package joshxviii.plantz.api

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazWorldGen
import joshxviii.plantz.block.TimeMachineBlock
import joshxviii.plantz.block.TimeMachineState
import joshxviii.plantz.block.TimePortalBlock
import joshxviii.plantz.block.entity.SunBatteryBlockEntity
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import joshxviii.plantz.pazResource
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.SectionPos
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.resources.ResourceKey
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.util.datafix.DataFixTypes
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import java.util.function.Function
import kotlin.collections.forEach

fun ServerLevel.getTimeMachineManager(): TimeMachineManager =
    server.overworld().dataStorage.computeIfAbsent(TimeMachineManager.TYPE)

class TimeMachineManager private constructor(
    private val links: MutableMap<BlockPos, TimeMachineLink> = mutableMapOf()
) : SavedData() {

    companion object {
        private val LINK_CODEC: Codec<TimeMachineLink> = RecordCodecBuilder.create(Function { instance ->
            instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter { it.pos },
                Direction.CODEC.fieldOf("facing").forGetter { it.facing },
                Codec.unboundedMap(Level.RESOURCE_KEY_CODEC, Codec.BOOL).fieldOf("members").forGetter { it.powered },
                Codec.INT.optionalFieldOf("use_fuel_ticks", 0).forGetter { it.useFuelTicks },
                Codec.BOOL.optionalFieldOf("connected", false).forGetter { it.connected },
                Codec.BOOL.optionalFieldOf("has_sun", false).forGetter { it.hasSun },
                Codec.INT.optionalFieldOf("sun_level", 0).forGetter { it.sunLevel }
            ).apply(instance) { pos, facing, members, ticks, connected, hasSun, sunLevel ->
                TimeMachineLink(pos, facing, members.toMutableMap(), ticks, connected, hasSun, sunLevel)
            }
        })
        val CODEC: Codec<TimeMachineManager> = LINK_CODEC.listOf().fieldOf("machines").codec().xmap(
            { entries -> TimeMachineManager(entries.associateBy { it.pos }.toMutableMap()) },
            { manager -> manager.links.values.toList() }
        )
        val TYPE = SavedDataType(pazResource("time_machines"), ::TimeMachineManager, CODEC, DataFixTypes.LEVEL)

        const val PORTAL_ROOM_SIZE = 2.5f
        const val BURN_FUEL_TICK = 38
    }

    private val removing = mutableSetOf<BlockPos>()

    internal class TimeMachineLink(
        val pos: BlockPos,
        val facing: Direction,
        val powered: MutableMap<ResourceKey<Level>, Boolean>,
        var useFuelTicks: Int = 0,
        var connected: Boolean = false,
        var hasSun: Boolean = false,
        var sunLevel: Int = 0
    )

    internal fun register(machine: TimeMachineBlockEntity): TimeMachineLink {
        val level = machine.level as ServerLevel
        val link = links.getOrPut(machine.blockPos) {
            setDirty()
            TimeMachineLink(machine.blockPos, machine.blockState.getValue(TimeMachineBlock.FACING), mutableMapOf())
        }
        if (level.dimension() !in link.powered) {
            link.powered[level.dimension()] = level.hasNeighborSignal(machine.blockPos)
            setDirty()
        }
        return link
    }

    fun changed() = setDirty()

    fun tick(server: MinecraftServer) {
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED)
        for (link in links.values.toList()) {
            val loaded = loadedMachines(server, link)
            if (loaded.isEmpty()) continue
            for (machine in loaded) {
                val level = machine.level as ServerLevel
                val powered = level.hasNeighborSignal(link.pos)
                if (link.powered.put(level.dimension(), powered) != powered) setDirty()
            }
            val sources = loaded.filter { !PazWorldGen.isTimeDimension((it.level as ServerLevel).dimension()) }
            if (sources.isNotEmpty()) {
                val batteries = sources.flatMap { SunBatteryBlockEntity.findAttachedSunBatteries(it.level!!, link.pos) }
                if (batteries.any { it.hasSun(1) } && link.powered.containsValue(true)) {
                    link.useFuelTicks++
                    if (link.useFuelTicks >= BURN_FUEL_TICK) {
                        link.useFuelTicks = 0
                        batteries.first { it.hasSun(1) }.removeSun(1)
                    }
                    setDirty()
                } else if (link.useFuelTicks != 0) {
                    link.useFuelTicks = 0
                    setDirty()
                }
                val connected = batteries.isNotEmpty()
                val hasSun = batteries.any { it.hasSun(1) }
                val sunLevel = batteries.maxOfOrNull { it.getSunLevel() } ?: 0
                if (link.connected != connected || link.hasSun != hasSun || link.sunLevel != sunLevel) {
                    link.connected = connected
                    link.hasSun = hasSun
                    link.sunLevel = sunLevel
                    setDirty()
                }
            }
            loaded.forEach { applyState(it, link) }
        }
    }

    private fun loadedMachines(server: MinecraftServer, link: TimeMachineLink): List<TimeMachineBlockEntity> =
        link.powered.keys.toList().mapNotNull { dimension ->
            val level = server.getLevel(dimension) ?: return@mapNotNull null
            val chunkX = SectionPos.blockToSectionCoord(link.pos.x)
            val chunkZ = SectionPos.blockToSectionCoord(link.pos.z)
            val chunk = level.chunkSource.getChunkNow(chunkX, chunkZ)
            (chunk?.getBlockEntity(link.pos) as? TimeMachineBlockEntity)?.takeUnless { it.isRemoved }
        }

    private fun applyState(machine: TimeMachineBlockEntity, link: TimeMachineLink) {
        val state = if (link.connected && link.hasSun && link.powered.containsValue(true)) TimeMachineState.ACTIVE else TimeMachineState.INACTIVE
        machine.applySharedState(state, link.sunLevel, link.facing)
    }

    fun createDestination(source: TimeMachineBlockEntity, destination: ServerLevel): Boolean {
        val link = register(source)
        val pos = link.pos
        val portalPos = pos.above(2)
        if (!destination.isInWorldBounds(pos) || !destination.isInWorldBounds(portalPos) ||
            !destination.worldBorder.isWithinBounds(pos)) return false
        destination.getChunkAt(pos)
        val existing = destination.getBlockState(pos)
        val portal = destination.getBlockState(portalPos)

        if (!portal.`is`(PazBlocks.TIME_PORTAL) && !portal.canBeReplaced()) {
            carvePortalRoom(destination, portalPos, pos)
        }
        if (!existing.`is`(PazBlocks.TIME_MACHINE) && !destination.setBlockAndUpdate(pos, source.blockState)) return false

        val machine = destination.getBlockEntity(pos) as? TimeMachineBlockEntity ?: return false
        register(machine)
        applyState(machine, link)
        val sourceLevel = source.level ?: return false
        val sourcePortal = sourceLevel.getBlockState(portalPos)
        if (!sourcePortal.`is`(PazBlocks.TIME_PORTAL)) return false
        destination.setBlockAndUpdate(portalPos, sourcePortal.setValue(TimePortalBlock.FACING, link.facing))
        return destination.getBlockState(portalPos).`is`(PazBlocks.TIME_PORTAL)
    }

    private fun carvePortalRoom(level: ServerLevel, center: BlockPos, machinePos: BlockPos) {
        val a = Mth.ceil(PORTAL_ROOM_SIZE)
        for (x in -a..a) for (y in -a..a) for (z in -a..a) {
            if (x * x + y * y + z * z > (Mth.square(PORTAL_ROOM_SIZE))) continue
            val target = center.offset(x, y, z)
            if (target == machinePos && level.getBlockState(target).`is`(PazBlocks.TIME_MACHINE)) continue
            if (!level.getBlockState(target).isAir) {
                level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState())
            }
        }
    }

    fun remove(machine: TimeMachineBlockEntity) {
        val level = machine.level as ServerLevel
        val pos = machine.blockPos
        if (pos in removing) return
        val link = register(machine)
        removing.add(pos)
        try {
            removePortal(level, pos)
            link.powered.remove(level.dimension())
            if (level.dimension() == Level.OVERWORLD) {
                for (dimension in link.powered.keys.toList().filter(PazWorldGen::isTimeDimension)) {
                    val target = level.server.getLevel(dimension) ?: continue
                    target.getChunkAt(pos)
                    if (target.getBlockState(pos).`is`(PazBlocks.TIME_MACHINE)) {
                        target.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())
                    }
                    removePortal(target, pos)
                    link.powered.remove(dimension)
                }
            }
            if (link.powered.isEmpty()) links.remove(pos)
            setDirty()
        } finally {
            removing.remove(pos)
        }
    }

    private fun removePortal(level: ServerLevel, pos: BlockPos) {
        if (level.getBlockState(pos.above(2)).`is`(PazBlocks.TIME_PORTAL)) {
            level.setBlockAndUpdate(pos.above(2), Blocks.AIR.defaultBlockState())
        }
    }
}
