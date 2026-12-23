package joshxviii.plantz.block

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.block.entity.SolarConverterBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.redstone.Orientation

class SolarConverterBlock(properties: Properties) : BaseEntityBlock(properties) {
    companion object {
        val POWERED: BooleanProperty = BlockStateProperties.POWERED
    }

    init {
        registerDefaultState(stateDefinition.any().setValue(POWERED, false))
    }

    override fun newBlockEntity(worldPosition: BlockPos, blockState: BlockState): BlockEntity =
        SolarConverterBlockEntity(worldPosition, blockState)

    override fun <T : BlockEntity> getTicker(level: Level, blockState: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? =
        if (!level.isClientSide && type == PazBlocks.SOLAR_CONVERTER_ENTITY) {
            BlockEntityTicker { world, pos, state, entity -> SolarConverterBlockEntity.tick(world, pos, state, entity as SolarConverterBlockEntity) }
        } else null

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(POWERED)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState().setValue(POWERED, context.level.hasNeighborSignal(context.clickedPos))

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {
        if (level.isClientSide) return
        val powered = level.hasNeighborSignal(pos)
        if (powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), 2)
    }
}
