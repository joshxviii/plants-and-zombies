package joshxviii.plantz.block

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.entity.SolarMonitorBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

class SolarMonitorBlock(properties: Properties) : BaseEntityBlock(properties) {
    companion object {
        val FACING: EnumProperty<Direction> = HorizontalDirectionalBlock.FACING
        val ACTIVE: BooleanProperty = BooleanProperty.create("active")

        private val SHAPES: Map<Direction, VoxelShape> = Shapes.rotateHorizontal(box(1.0, 0.0, 3.0, 15.0, 14.0, 16.0))

        fun isConnectionFace(state: BlockState, face: Direction): Boolean =
            face == Direction.DOWN || face == state.getValue(FACING).opposite
    }

    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false))
    }

    override fun newBlockEntity(worldPosition: BlockPos, blockState: BlockState): BlockEntity =
        SolarMonitorBlockEntity(worldPosition, blockState)

    override fun <T : BlockEntity> getTicker(level: Level, blockState: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? =
        if (!level.isClientSide && type == PazBlocks.SOLAR_MONITOR_ENTITY) {
            BlockEntityTicker { world, pos, state, entity -> SolarMonitorBlockEntity.tick(world, pos, state, entity as SolarMonitorBlockEntity) }
        } else null

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING, ACTIVE)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
        SHAPES.getValue(state.getValue(FACING))
}
