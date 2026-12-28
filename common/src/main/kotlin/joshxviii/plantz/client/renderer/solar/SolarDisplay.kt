package joshxviii.plantz.client.renderer.solar

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import joshxviii.plantz.api.SolarDisplaySource
import joshxviii.plantz.client.gui.Fonts
import joshxviii.plantz.client.gui.Fonts.withFont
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.level.block.entity.BlockEntity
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

class SolarDisplayBuilder {
    internal val faces = mutableListOf<SolarDisplayFace>()

    fun face(
        side: DisplaySide,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        z: Float = 0f,
        align: DisplayAlign = DisplayAlign.CENTER,
        maxScale: Float = Float.MAX_VALUE,
        glyphHeight: Float = 7f,
        emissive: Boolean = true,
        font: Identifier? = Fonts.DOT_DISPLAY,
    ) {
        faces += SolarDisplayFace(side, x, y, width, height, z, align, maxScale, glyphHeight, emissive, font)
    }
}

fun solarDisplay(hiddenBelow: Int = 1, builder: SolarDisplayBuilder.() -> Unit): SolarDisplay =
    SolarDisplay(SolarDisplayBuilder().apply(builder).faces.toList(), hiddenBelow)

open class SolarDisplayRenderState : BlockEntityRenderState() {
    var facing: Direction = Direction.NORTH
    var cost: Int = 0
    var enough: Boolean = false
}

class SolarDisplay(private val faces: List<SolarDisplayFace>, private val hiddenBelow: Int = 1) {

    fun extract(blockEntity: BlockEntity, source: SolarDisplaySource, state: SolarDisplayRenderState) {
        state.facing = blockEntity.blockState.getOptionalValue(HorizontalDirectionalBlock.FACING).orElse(Direction.NORTH)
        state.cost = source.solarDisplay.cost
        state.enough = source.solarDisplay.enough
    }

    fun submit(state: SolarDisplayRenderState, poseStack: PoseStack, collector: SubmitNodeCollector) {
        if (state.cost < hiddenBelow) return
        val font = Minecraft.getInstance().font
        val color = ARGB.opaque(if (state.enough) SolarTooltip.SUN_COLOR else SolarTooltip.WARNING_COLOR)
        for (face in faces) submitFace(face, state, poseStack, collector, font, color)
    }

    private fun submitFace(
        face: SolarDisplayFace,
        state: SolarDisplayRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        font: Font,
        color: Int
    ) {
        val base = Component.literal(state.cost.toString())
        val text = base // if (face.font != null) base.withFont(face.font) else base
        val sequence = text.visualOrderText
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

class SolarDisplayRenderer<T>(private val display: SolarDisplay) :
    BlockEntityRenderer<T, SolarDisplayRenderState> where T : BlockEntity, T : SolarDisplaySource {

    override fun createRenderState(): SolarDisplayRenderState = SolarDisplayRenderState()

    override fun extractRenderState(
        blockEntity: T,
        state: SolarDisplayRenderState,
        partialTicks: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress)
        display.extract(blockEntity, blockEntity, state)
    }

    override fun submit(
        state: SolarDisplayRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState
    ) {
        display.submit(state, poseStack, collector)
    }
}
