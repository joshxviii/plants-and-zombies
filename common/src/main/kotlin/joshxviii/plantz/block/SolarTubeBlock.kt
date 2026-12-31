package joshxviii.plantz.block

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazTags
import joshxviii.plantz.api.SolarPower
import joshxviii.plantz.block.entity.SunBatteryBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.SimpleWaterloggedBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.level.pathfinder.PathComputationType
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

enum class TubeConnection(private val key: String) : StringRepresentable {
    NONE("none"),
    TUBE("tube"),
    OUTLET("outlet");

    val isConnected: Boolean get() = this != NONE

    override fun getSerializedName(): String = key
}

class SolarTubeBlock(properties: Properties) : Block(properties), SimpleWaterloggedBlock {
    companion object {
        const val MAX_NETWORK_SIZE = 128

        val CONNECTIONS: Map<Direction, EnumProperty<TubeConnection>> = mapOf(
            Direction.NORTH to EnumProperty.create("north", TubeConnection::class.java),
            Direction.EAST to EnumProperty.create("east", TubeConnection::class.java),
            Direction.SOUTH to EnumProperty.create("south", TubeConnection::class.java),
            Direction.WEST to EnumProperty.create("west", TubeConnection::class.java),
            Direction.UP to EnumProperty.create("up", TubeConnection::class.java),
            Direction.DOWN to EnumProperty.create("down", TubeConnection::class.java),
        )

        val WATERLOGGED: BooleanProperty = BlockStateProperties.WATERLOGGED

        private val CORE_SHAPE: VoxelShape = box(5.0, 5.0, 5.0, 11.0, 11.0, 11.0)

        private val ARM_SHAPES: Map<Direction, VoxelShape> = mapOf(
            Direction.NORTH to box(5.0, 5.0, 0.0, 11.0, 11.0, 5.0),
            Direction.SOUTH to box(5.0, 5.0, 11.0, 11.0, 11.0, 16.0),
            Direction.WEST to box(0.0, 5.0, 5.0, 5.0, 11.0, 11.0),
            Direction.EAST to box(11.0, 5.0, 5.0, 16.0, 11.0, 11.0),
            Direction.DOWN to box(5.0, 0.0, 5.0, 11.0, 5.0, 11.0),
            Direction.UP to box(5.0, 11.0, 5.0, 11.0, 16.0, 11.0),
        )

        private val HEAD_SHAPES: Map<Direction, VoxelShape> = mapOf(
            Direction.NORTH to box(4.0, 4.0, 0.0, 12.0, 12.0, 2.0),
            Direction.SOUTH to box(4.0, 4.0, 14.0, 12.0, 12.0, 16.0),
            Direction.WEST to box(0.0, 4.0, 4.0, 2.0, 12.0, 12.0),
            Direction.EAST to box(14.0, 4.0, 4.0, 16.0, 12.0, 12.0),
            Direction.DOWN to box(4.0, 0.0, 4.0, 12.0, 2.0, 12.0),
            Direction.UP to box(4.0, 14.0, 4.0, 12.0, 16.0, 12.0),
        )

        fun connectionProperty(direction: Direction): EnumProperty<TubeConnection> = CONNECTIONS.getValue(direction)

        fun isNode(state: BlockState): Boolean = state.block is SolarTubeBlock || state.block is SolarConverterBlock

        fun getConnection(level: LevelReader, pos: BlockPos, direction: Direction, neighbour: BlockState): TubeConnection {
            val neighbourPos = pos.relative(direction)
            return when {
                isNode(neighbour) -> TubeConnection.TUBE
                neighbour.`is`(PazBlocks.SUN_BATTERY_BLOCK) ->
                    if ((neighbour.block as SunBatteryBlock).getConnectedDirection(neighbour) == direction) TubeConnection.OUTLET else TubeConnection.NONE
                neighbour.`is`(PazBlocks.SOLAR_MONITOR) ->
                    if (SolarMonitorBlock.isConnectionFace(neighbour, direction.opposite)) TubeConnection.OUTLET else TubeConnection.NONE
                neighbour.`is`(PazTags.BlockTags.SUN_BATTERY_COMPATIBLE) ->
                    if (canSupportCenter(level, neighbourPos, direction.opposite)) TubeConnection.OUTLET else TubeConnection.NONE
                else -> TubeConnection.NONE
            }
        }

        fun collectBatteries(level: Level, start: BlockPos, into: MutableMap<BlockPos, SunBatteryBlockEntity>) {
            val visited = hashSetOf(start.immutable())
            val queue = ArrayDeque<BlockPos>()
            queue.add(start.immutable())
            while (queue.isNotEmpty()) {
                val pos = queue.removeFirst()
                val state = level.getBlockState(pos)
                if (!isNode(state)) continue
                for (direction in Direction.entries) {
                    if (state.block is SolarTubeBlock && !state.getValue(connectionProperty(direction)).isConnected) continue
                    val next = pos.relative(direction)
                    if (!level.hasChunkAt(next)) continue
                    val nextState = level.getBlockState(next)
                    if (isNode(nextState)) {
                        if (state.block is SolarConverterBlock && nextState.block is SolarTubeBlock && !nextState.getValue(connectionProperty(direction.opposite)).isConnected) continue
                        if (visited.size < MAX_NETWORK_SIZE && visited.add(next)) queue.add(next)
                    } else if (nextState.`is`(PazBlocks.SUN_BATTERY_BLOCK)) {
                        SolarPower.attachedBattery(level, next, pos)?.let { into[next] = it }
                    }
                }
            }
        }
    }

    init {
        var state = stateDefinition.any().setValue(WATERLOGGED, false)
        for (direction in Direction.entries) state = state.setValue(connectionProperty(direction), TubeConnection.NONE)
        registerDefaultState(state)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        for (direction in Direction.entries) builder.add(connectionProperty(direction))
        builder.add(WATERLOGGED)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
        val level = context.level
        val pos = context.clickedPos
        var state = defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).`is`(Fluids.WATER))
        for (direction in Direction.entries) {
            state = state.setValue(connectionProperty(direction), getConnection(level, pos, direction, level.getBlockState(pos.relative(direction))))
        }
        return state
    }

    override fun updateShape(
        state: BlockState,
        level: LevelReader,
        ticks: ScheduledTickAccess,
        pos: BlockPos,
        directionToNeighbour: Direction,
        neighbourPos: BlockPos,
        neighbourState: BlockState,
        random: RandomSource
    ): BlockState {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level))
        return state.setValue(connectionProperty(directionToNeighbour), getConnection(level, pos, directionToNeighbour, neighbourState))
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        var shape = CORE_SHAPE
        for (direction in Direction.entries) {
            when (state.getValue(connectionProperty(direction))) {
                TubeConnection.NONE -> {}
                TubeConnection.TUBE -> shape = Shapes.or(shape, ARM_SHAPES.getValue(direction))
                TubeConnection.OUTLET -> shape = Shapes.or(shape, ARM_SHAPES.getValue(direction), HEAD_SHAPES.getValue(direction))
            }
        }
        return shape
    }

    override fun getFluidState(state: BlockState): FluidState {
        return if (state.getValue(WATERLOGGED)) Fluids.WATER.getSource(false) else super.getFluidState(state)
    }

    override fun propagatesSkylightDown(state: BlockState): Boolean = state.fluidState.isEmpty

    override fun isPathfindable(state: BlockState, type: PathComputationType): Boolean = false
}
