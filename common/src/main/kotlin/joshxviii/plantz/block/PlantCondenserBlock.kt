package joshxviii.plantz.block

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.entity.PlantCondenserBlockEntity
import joshxviii.plantz.platform.PazPlatform
import joshxviii.plantz.PlantCondenserData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.SimpleWaterloggedBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.level.pathfinder.PathComputationType
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import java.util.function.ToIntFunction

class PlantCondenserBlock(properties: Properties) : BaseEntityBlock(properties), SimpleWaterloggedBlock {
    companion object {
        val FACING: EnumProperty<Direction> = HorizontalDirectionalBlock.FACING
        val WATERLOGGED: BooleanProperty = BlockStateProperties.WATERLOGGED
        val LIT: BooleanProperty = BlockStateProperties.LIT
        val OPEN: BooleanProperty = BlockStateProperties.OPEN

        private val SHAPE: VoxelShape = Shapes.or(
            column(16.0, 0.0, 3.0),
            column(16.0, 10.0, 3.0, 14.0),
        )
        var SHAPES: MutableMap<Direction, VoxelShape> = Shapes.rotateHorizontal(SHAPE)

        val LIGHT_EMISSION: ToIntFunction<BlockState> = { if (it.getValue(LIT)) 8 else 0 }

        const val LIT_TICKS = 20

        fun pulse(level: ServerLevel, pos: BlockPos) {
            val state = level.getBlockState(pos)
            if (!state.`is`(PazBlocks.PLANT_CONDENSER_BLOCK)) return
            level.setBlock(pos, state.setValue(LIT, true), 3)
            level.scheduleTick(pos, state.block, LIT_TICKS)
        }
    }

    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false).setValue(LIT, false).setValue(OPEN, false))
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        val facing = state.getValue(FACING)
        return SHAPES[facing] as VoxelShape
    }
    override fun newBlockEntity(worldPosition: BlockPos, blockState: BlockState): BlockEntity = PlantCondenserBlockEntity(worldPosition, blockState)

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        if (!level.isClientSide) {
            (level.getBlockEntity(pos) as? PlantCondenserBlockEntity)?.let {
                PazPlatform.openMenu(player as ServerPlayer, it, PlantCondenserData.STREAM_CODEC)
            }
        }
        return InteractionResult.SUCCESS
    }

    override fun <T : BlockEntity> getTicker(level: Level, blockState: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? =
        if (!level.isClientSide && type == PazBlocks.PLANT_CONDENSER_BLOCK_ENTITY) {
            BlockEntityTicker { world, _, _, entity -> (entity as PlantCondenserBlockEntity).tickDisplay(world) }
        } else null

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {
        if (level.isClientSide) return
        (level.getBlockEntity(pos) as? PlantCondenserBlockEntity)?.onRedstone(level.hasNeighborSignal(pos))
    }

    override fun hasAnalogOutputSignal(state: BlockState): Boolean = true

    override fun getAnalogOutputSignal(state: BlockState, level: Level, pos: BlockPos, direction: Direction): Int =
        (level.getBlockEntity(pos) as? PlantCondenserBlockEntity)?.analogSignal() ?: 0

    override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), 3)
    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(FACING, rotation.rotate(state.getValue(FACING)))

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING, WATERLOGGED, LIT, OPEN)
    }

    override fun getFluidState(state: BlockState): FluidState =
        if (state.getValue(WATERLOGGED)) Fluids.WATER.getSource(false) else super.getFluidState(state)

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState()
            .setValue(FACING, context.horizontalDirection.opposite)
            .setValue(WATERLOGGED, context.level.getFluidState(context.clickedPos).`is`(Fluids.WATER))

    override fun isPathfindable(state: BlockState, type: PathComputationType): Boolean = false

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
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random)
    }
}
