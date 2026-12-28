package joshxviii.plantz.client.renderer

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import joshxviii.plantz.block.TimeMachineBlock
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import joshxviii.plantz.client.renderer.solar.SolarDebugLabel
import joshxviii.plantz.client.renderer.solar.SolarDisplayRenderState
import joshxviii.plantz.client.renderer.solar.SolarDisplays
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.core.Direction
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.pow

class TimeMachineRenderer() : BlockEntityRenderer<TimeMachineBlockEntity, TimeMachineRenderSate> {
    override fun createRenderState(): TimeMachineRenderSate {
        return TimeMachineRenderSate()
    }

    override fun extractRenderState(
        blockEntity: TimeMachineBlockEntity,
        state: TimeMachineRenderSate,
        partialTicks: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        state.time = blockEntity.getLevel()!!.gameTime.toFloat()
        state.sunPercent = blockEntity.blockState.getValue(TimeMachineBlock.LEVEL).toFloat() / 15.0f
        state.facing = blockEntity.blockState.getValue(TimeMachineBlock.FACING)
        state.activePortalTime = blockEntity.activeTime
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress)
        SolarDisplays.extract(blockEntity, blockEntity, state)
    }

    override fun submit(
        state: TimeMachineRenderSate,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState
    ) {
        state.display?.submit(state, poseStack, collector)
        SolarDebugLabel.submit(state, poseStack, collector, camera)
    }
}

class TimeMachineRenderSate : SolarDisplayRenderState() {
    var time: Float = 0f
    var sunPercent: Float = 0f
    var activePortalTime: Int = 0
}