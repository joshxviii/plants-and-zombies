package joshxviii.plantz.client.renderer.solar

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import joshxviii.plantz.api.SolarDisplaySource
import joshxviii.plantz.client.gui.Fonts
import joshxviii.plantz.client.gui.SolarTooltip
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

enum class DisplaySide(private val rotate: (PoseStack) -> Unit) {
    FRONT({ }),
    BACK({ it.rotate(Axis.YP.rotationDegrees(180f)) }),
    LEFT({ it.rotate(Axis.YP.rotationDegrees(-90f)) }),
    RIGHT({ it.rotate(Axis.YP.rotationDegrees(90f)) }),
    TOP({ it.rotate(Axis.XP.rotationDegrees(-90f)) }),
    BOTTOM({ it.rotate(Axis.XP.rotationDegrees(90f)) });

    fun apply(poseStack: PoseStack) = rotate(poseStack)
}

enum class DisplayAlign { LEFT, CENTER, RIGHT }

enum class DisplayValue { COST, TOTAL }

data class SolarDisplayFace(
    val side: DisplaySide,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val z: Float = 0f,
    val align: DisplayAlign = DisplayAlign.CENTER,
    val maxScale: Float = Float.MAX_VALUE,
    val glyphHeight: Float = 7f,
    val emissive: Boolean = true,
    val font: Identifier? = Fonts.DOT_DISPLAY,
)

open class SolarDisplayRenderState : BlockEntityRenderState() {
    var facing: Direction = Direction.NORTH
    var connected: Boolean = false
    var total: Int = 0
    var cost: Int? = null
    var enough: Boolean = false
    var display: SolarDisplay? = null
}

class SolarDisplay(private val faces: List<SolarDisplayFace>, private val value: DisplayValue = DisplayValue.COST) {

    fun submit(state: SolarDisplayRenderState, poseStack: PoseStack, collector: SubmitNodeCollector) {
        if (!state.connected) return
        val number = if (value == DisplayValue.TOTAL) state.total else state.cost ?: 0
        val font = Minecraft.getInstance().font
        val color = ARGB.opaque(if (state.enough) SolarTooltip.SUN_COLOR else SolarTooltip.WARNING_COLOR)
        for (face in faces) submitFace(face, state, number, poseStack, collector, font, color)
    }

    private fun submitFace(
        face: SolarDisplayFace,
        state: SolarDisplayRenderState,
        number: Int,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        font: Font,
        color: Int
    ) {
        val sequence = Component.literal(number.toString()).visualOrderText
        val textWidth = font.width(sequence).toFloat().coerceAtLeast(1f)
        val scale = minOf(face.maxScale, face.width / textWidth, face.height / face.glyphHeight)
        val x = face.x + when (face.align) {
            DisplayAlign.LEFT -> 0f
            DisplayAlign.CENTER -> (face.width - textWidth * scale) / 2f
            DisplayAlign.RIGHT -> face.width - textWidth * scale
        }
        val y = face.y + (face.height - face.glyphHeight * scale) / 2f
        val light = if (face.emissive) LightCoordsUtil.FULL_BRIGHT else state.lightCoords

        poseStack.pushPose()
        poseStack.translate(0.5, 0.5, 0.5)
        poseStack.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot()))
        face.side.apply(poseStack)
        poseStack.translate(0.0, 0.0, ((8f + face.z) / 16f + 0.002f).toDouble())
        poseStack.translate(-0.5, 0.5, 0.0)
        poseStack.scale(1f / 16f, -1f / 16f, 1f / 16f)
        poseStack.translate(x, y, 0f)
        poseStack.scale(scale, scale, 1f)
        collector.submitText(poseStack, 0f, 0f, sequence, false, Font.DisplayMode.POLYGON_OFFSET, light, color, 0, 0)
        poseStack.popPose()
    }
}

object SolarDebugLabel {
    fun submit(state: SolarDisplayRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val minecraft = Minecraft.getInstance()
        if (!minecraft.debugEntries.isOverlayVisible) return
        val hit = minecraft.hitResult as? BlockHitResult ?: return
        if (hit.blockPos != state.blockPos) return
        val lines = mutableListOf<String>()
        if (state.connected) {
            lines.add("Total: ${state.total}")
            lines.add("Cost: ${state.cost ?: "not set"}")
        }
        else lines.add("Disconnected")
        val font = minecraft.font
        val color = ARGB.opaque(if (state.enough) SolarTooltip.SUN_COLOR else if (state.connected) SolarTooltip.WARNING_COLOR else 0xAAAAAA)
        lines.forEachIndexed { index, line ->
            val sequence = Component.literal(line).visualOrderText
            poseStack.pushPose()
            poseStack.translate(0.5, 1.35 + (lines.size - 1 - index) * 0.12, 0.5)
            poseStack.rotate(camera.orientation)
            poseStack.scale(0.02f, -0.02f, 0.02f)
            collector.submitText(poseStack, -font.width(sequence) / 2f, 0f, sequence, false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, color, 0x80000000.toInt(), 0)
            poseStack.popPose()
        }
    }
}

class SolarDisplayRenderer<T> : BlockEntityRenderer<T, SolarDisplayRenderState> where T : BlockEntity, T : SolarDisplaySource {

    override fun createRenderState(): SolarDisplayRenderState = SolarDisplayRenderState()

    override fun extractRenderState(
        blockEntity: T,
        state: SolarDisplayRenderState,
        partialTicks: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress)
        SolarDisplays.extract(blockEntity, blockEntity, state)
    }

    override fun submit(
        state: SolarDisplayRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState
    ) {
        state.display?.submit(state, poseStack, collector)
        SolarDebugLabel.submit(state, poseStack, collector, camera)
    }
}
