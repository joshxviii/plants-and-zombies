package joshxviii.plantz.block

import net.minecraft.server.level.ServerPlayer
import joshxviii.plantz.platform.PazPlatform
import joshxviii.plantz.TimeMachineData
import com.mojang.serialization.MapCodec
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazWorldGen
import net.minecraft.world.level.storage.loot.LootParams
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.util.Util
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.level.dimension.DimensionType
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.level.pathfinder.PathComputationType
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import java.util.function.ToIntFunction

class TimeMachineBlock(properties: Properties) : BaseEntityBlock(properties), SimpleWaterloggedBlock  {
    companion object {
        val SHAPE: VoxelShape = Util.make {
            Shapes.or(column(16.0, 0.0, 6.0))
        }
        val BATTERY_SHAPE: VoxelShape = Util.make {
            Shapes.or(
                column(16.0, 0.0, 6.0),
                column(8.0, 0.0, 11.0).move(0.0, 0.125, -0.25),
            )
        }
        var SHAPES: MutableMap<Direction, VoxelShape> = Shapes.rotateHorizontal(SHAPE)
        var BATTERY_SHAPES: MutableMap<Direction, VoxelShape> = Shapes.rotateHorizontal(BATTERY_SHAPE)

        val FACING: EnumProperty<Direction> = HorizontalDirectionalBlock.FACING
        val WATERLOGGED: BooleanProperty = BlockStateProperties.WATERLOGGED
        val LEVEL: IntegerProperty = BlockStateProperties.LEVEL

        val STATE: EnumProperty<TimeMachineState> = EnumProperty.create<TimeMachineState>("time_machine_state", TimeMachineState::class.java)

        val LIGHT_EMISSION: ToIntFunction<BlockState> = { if ( it.getValue(STATE) == TimeMachineState.ACTIVE) 1 else 0 }
    }

    override fun <T : BlockEntity> getTicker(
        level: Level,
        blockState: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (type == PazBlocks.TIME_MACHINE_ENTITY)
            BlockEntityTicker { level, pos, state, blockEntity -> TimeMachineBlockEntity.tick(level, pos, state, blockEntity as TimeMachineBlockEntity) }
        else
            null
    }

    override fun newBlockEntity(worldPosition: BlockPos, blockState: BlockState): BlockEntity = TimeMachineBlockEntity(worldPosition, blockState)

    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false).setValue(STATE, TimeMachineState.INACTIVE))
    }

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        if (!level.isClientSide) {
            (level.getBlockEntity(pos) as? TimeMachineBlockEntity)?.let {
                PazPlatform.openMenu(player as ServerPlayer, it, TimeMachineData.STREAM_CODEC)
            }
        }
        return InteractionResult.SUCCESS
    }

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hitResult: BlockHitResult
    ): InteractionResult {
        return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        val facing = state.getValue(FACING)
        return if (state.getValue(STATE) == TimeMachineState.INACTIVE)
            SHAPES[facing] as VoxelShape
        else
            BATTERY_SHAPES[facing] as VoxelShape
    }

    override fun getDestroyProgress(state: BlockState, player: Player, level: BlockGetter, pos: BlockPos): Float {
        // cannot destroy time machine in any time dimension
        if (PazWorldGen.isTimeDimension(player.level().dimension())) return 0f
        return super.getDestroyProgress(state, player, level, pos)
    }

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {

    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING, WATERLOGGED, STATE, LEVEL)
    }

    override fun getFluidState(state: BlockState): FluidState {
        return if (state.getValue(WATERLOGGED)) Fluids.WATER.getSource(false) else super.getFluidState(state)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
        val replacedFluidState = context.level.getFluidState(context.clickedPos)
        return defaultBlockState()
            .setValue(FACING, context.horizontalDirection)
            .setValue(WATERLOGGED, replacedFluidState.`is`(Fluids.WATER))
            .setValue(LEVEL, 0)
    }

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
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level))
        }
        val resultState = super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random)
        return resultState
    }

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        return super.canSurvive(state, level, pos)
    }

    override fun hasAnalogOutputSignal(state: BlockState): Boolean = state.getValue(LEVEL) > 0
    override fun getAnalogOutputSignal(state: BlockState, level: Level, pos: BlockPos, direction: Direction): Int = if (state.getValue(STATE) == TimeMachineState.ACTIVE) state.getValue(LEVEL) else 0

    override fun getDrops(state: BlockState, params: LootParams.Builder): List<ItemStack> =
        if (PazWorldGen.isTimeDimension(params.level.dimension())) emptyList() else super.getDrops(state, params)
}