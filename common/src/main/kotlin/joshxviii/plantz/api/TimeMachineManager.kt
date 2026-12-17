package joshxviii.plantz.api

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazWorldGen
import joshxviii.plantz.block.TimeMachineBlock
import joshxviii.plantz.block.TimeMachineState
import joshxviii.plantz.block.TimePortalBlock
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
                Level.RESOURCE_KEY_CODEC.listOf().fieldOf("members").forGetter { it.members.toList() },
                Codec.INT.optionalFieldOf("remaining_ticks", 0).forGetter { it.remainingTicks }
            ).apply(instance) { pos, facing, members, remaining ->
                TimeMachineLink(pos, facing, members.toMutableSet(), remaining)
            }
        })
        val CODEC: Codec<TimeMachineManager> = LINK_CODEC.listOf().fieldOf("machines").codec().xmap(
            { entries -> TimeMachineManager(entries.associateBy { it.pos }.toMutableMap()) },
            { manager -> manager.links.values.toList() }
        )
        val TYPE = SavedDataType(pazResource("time_machines"), ::TimeMachineManager, CODEC, DataFixTypes.LEVEL)

        const val PORTAL_ROOM_SIZE = 2.5f
        const val ACTIVATION_SUN_COST = 512
        const val ACTIVE_DURATION_TICKS = 10 * 60 * 20
        const val SCAN_INTERVAL = 5
    }

    private val removing = mutableSetOf<BlockPos>()

    internal class TimeMachineLink(
        val pos: BlockPos,
        val facing: Direction,
        val members: MutableSet<ResourceKey<Level>>,
        var remainingTicks: Int = 0,
    ) {
        var connected: Boolean = false
        var storedSun: Int = 0
        var sunLevel: Int = 0
        val isActive: Boolean get() = remainingTicks > 0
    }

    internal fun register(machine: TimeMachineBlockEntity): TimeMachineLink {
        val level = machine.level as ServerLevel
        val link = links.getOrPut(machine.blockPos) {
            setDirty()
            TimeMachineLink(machine.blockPos, machine.blockState.getValue(TimeMachineBlock.FACING), mutableSetOf())
        }
        if (link.members.add(level.dimension())) setDirty()
        return link
    }

    fun changed() = setDirty()

    fun activate(machine: TimeMachineBlockEntity): Boolean {
        val server = (machine.level as? ServerLevel)?.server ?: return false
        val link = register(machine)
        if (link.isActive) return false
        val loaded = loadedMachines(server, link)
        val source = loaded.firstOrNull {
            !PazWorldGen.isTimeDimension((it.level as ServerLevel).dimension()) &&
                SolarPower.getSun(it.level!!, link.pos) >= ACTIVATION_SUN_COST
        } ?: return false
        if (!SolarPower.consumeSun(source.level!!, link.pos, ACTIVATION_SUN_COST)) return false
        link.remainingTicks = ACTIVE_DURATION_TICKS
        setDirty()
        scan(loaded, link)
        loaded.forEach { applyState(it, link) }
        return true
    }

    fun deactivate(machine: TimeMachineBlockEntity): Boolean {
        val server = (machine.level as? ServerLevel)?.server ?: return false
        val link = register(machine)
        if (!link.isActive) return false
        link.remainingTicks = 0
        setDirty()
        loadedMachines(server, link).forEach { applyState(it, link) }
        return true
    }

    fun tick(server: MinecraftServer) {
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED)
        for (link in links.values.toList()) {
            val loaded = loadedMachines(server, link)
            if (loaded.isEmpty()) continue
            if (server.tickCount % SCAN_INTERVAL == 0) scan(loaded, link)
            if (link.remainingTicks > 0) {
                link.remainingTicks--
                setDirty()
            }
            loaded.forEach { applyState(it, link) }
        }
    }

    private fun scan(loaded: List<TimeMachineBlockEntity>, link: TimeMachineLink) {
        val sources = loaded.filter { !PazWorldGen.isTimeDimension((it.level as ServerLevel).dimension()) }
        if (sources.isEmpty()) return
        val batteries = sources.map { SolarPower.findBatteries(it.level!!, link.pos) }
        link.connected = batteries.any { it.isNotEmpty() }
        link.storedSun = batteries.maxOfOrNull { list -> list.sumOf { it.getStoredSun() } } ?: 0
        link.sunLevel = batteries.flatten().maxOfOrNull { it.getSunLevel() } ?: 0
    }

    private fun loadedMachines(server: MinecraftServer, link: TimeMachineLink): List<TimeMachineBlockEntity> =
        link.members.toList().mapNotNull { dimension ->
            val level = server.getLevel(dimension) ?: return@mapNotNull null
            val chunkX = SectionPos.blockToSectionCoord(link.pos.x)
            val chunkZ = SectionPos.blockToSectionCoord(link.pos.z)
            val chunk = level.chunkSource.getChunkNow(chunkX, chunkZ)
            (chunk?.getBlockEntity(link.pos) as? TimeMachineBlockEntity)?.takeUnless { it.isRemoved }
        }

    private fun applyState(machine: TimeMachineBlockEntity, link: TimeMachineLink) {
        val state = if (link.isActive) TimeMachineState.ACTIVE else TimeMachineState.INACTIVE
        machine.applySharedState(state, link.sunLevel, link.facing, link.remainingTicks, link.storedSun, link.connected)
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
            link.members.remove(level.dimension())
            if (level.dimension() == Level.OVERWORLD) {
                for (dimension in link.members.toList().filter(PazWorldGen::isTimeDimension)) {
                    val target = level.server.getLevel(dimension) ?: continue
                    target.getChunkAt(pos)
                    if (target.getBlockState(pos).`is`(PazBlocks.TIME_MACHINE)) {
                        target.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())
                    }
                    removePortal(target, pos)
                    link.members.remove(dimension)
                }
            }
            if (link.members.isEmpty()) links.remove(pos)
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
