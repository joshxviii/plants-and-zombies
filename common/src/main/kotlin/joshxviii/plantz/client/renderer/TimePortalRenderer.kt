package joshxviii.plantz.client.renderer

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import joshxviii.plantz.block.TimePortalBlock
import joshxviii.plantz.block.entity.TimePortalBlockEntity
import joshxviii.plantz.pazResource
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class TimePortalRenderer() : BlockEntityRenderer<TimePortalBlockEntity, TimePortalRenderSate> {

    companion object {
        const val PORTAL_COLOR = 0xFFFFFF
    }

    override fun createRenderState(): TimePortalRenderSate = TimePortalRenderSate()
    override fun extractRenderState(
        blockEntity: TimePortalBlockEntity,
        state: TimePortalRenderSate,
        partialTicks: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        state.portalTime = blockEntity.tickCount
        state.gameTime = (blockEntity.level?.gameTime ?: 0L) + partialTicks.toDouble()
        state.facing = blockEntity.blockState.getValue(TimePortalBlock.FACING)

        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress)
    }

    override fun submit(state: TimePortalRenderSate, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        submitPortal(state, poseStack, collector, camera)
    }

    fun submitPortal(
        state: TimePortalRenderSate,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState
    ) {
        if (state.portalTime <= 0) return
        TimePortalTexture.update(state.gameTime)
        val renderType = RenderTypes.beaconBeam(TimePortalTexture.ID, true)
        val open = Mth.lerp((state.portalTime / 20f.toDouble()).coerceIn(0.0, 1.0).pow(0.6), 0.0, 1.0)

        val s = 3f
        val a = (open * 255).toInt()
        val color = (a shl 24) or PORTAL_COLOR

        poseStack.pushPose()
        poseStack.translate(0.5f, 0.5f, 0.5f)
        poseStack.rotate(Axis.YP.rotationDegrees(state.facing.toYRot()))

        poseStack.scale(s, s, s)
        poseStack.rotate(Axis.YP.rotation(cos(Math.PI * state.portalTime/40f).toFloat() * 0.01f))
        collector.submitCustomGeometry(poseStack, renderType) { pose, buffer ->
            RenderingUtils.plane(pose, buffer, state.lightCoords, color = color)
        }
        poseStack.rotate(Axis.YP.rotationDegrees(180.0f))
        collector.submitCustomGeometry(poseStack, renderType) { pose, buffer ->
            RenderingUtils.plane(pose, buffer, state.lightCoords, color = color)
        }

        poseStack.popPose()
    }

}

object TimePortalTexture {
    const val TEXELS = 48
    const val TICKS_PER_UNIT = 24.0
    const val TINT = 0x00daf5

    val ID: Identifier = pazResource("dynamic/time_portal")
    private val BACKGROUND = pazResource("textures/block/time_machine/portal0.png")
    private val FOREGROUND = pazResource("textures/block/time_machine/portal1.png")

    private var texture: DynamicTexture? = null
    private var background: NativeImage? = null
    private var foreground: NativeImage? = null
    private var lastTime = Double.NaN

    fun update(gameTime: Double) {
        val minecraft = Minecraft.getInstance()
        val dynamic = texture ?: DynamicTexture({ "time_portal" }, TEXELS, TEXELS, false).also {
            minecraft.textureManager.register(ID, it)
            texture = it
        }
        if (gameTime == lastTime) return
        lastTime = gameTime
        val back = background ?: load(BACKGROUND).also { background = it }
        val front = foreground ?: load(FOREGROUND).also { foreground = it }
        val pixels = dynamic.pixels ?: return
        val t = gameTime / TICKS_PER_UNIT
        for (y in 0 until TEXELS) {
            for (x in 0 until TEXELS) {
                pixels.setPixel(x, y, shade(x.toDouble() / TEXELS, y.toDouble() / TEXELS, t, back, front))
            }
        }
        dynamic.upload()
    }

    fun release() {
        texture?.let { Minecraft.getInstance().textureManager.release(ID) }
        texture = null
        background?.close()
        foreground?.close()
        background = null
        foreground = null
        lastTime = Double.NaN
    }

    private fun load(id: Identifier): NativeImage =
        Minecraft.getInstance().resourceManager.getResourceOrThrow(id).open().use { NativeImage.read(it) }

    private fun hash(x: Double, y: Double): Double {
        val v = sin(x * 127.1 + y * 311.7) * 43758.5453
        return v - floor(v)
    }

    private fun noise(x: Double, y: Double): Double {
        val ix = floor(x)
        val iy = floor(y)
        val fx = x - ix
        val fy = y - iy
        val a = hash(ix, iy)
        val b = hash(ix + 1.0, iy)
        val c = hash(ix, iy + 1.0)
        val d = hash(ix + 1.0, iy + 1.0)
        val ux = fx * fx * (3.0 - 2.0 * fx)
        val uy = fy * fy * (3.0 - 2.0 * fy)
        return mix(mix(a, b, ux), mix(c, d, ux), uy)
    }

    private fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t

    private fun smoothstep(e0: Double, e1: Double, x: Double): Double {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0.0, 1.0)
        return t * t * (3.0 - 2.0 * t)
    }

    private fun sample(image: NativeImage, u: Double, v: Double, repeat: Boolean): Int {
        var px = floor(u * image.width).toInt()
        var py = floor(v * image.height).toInt()
        if (repeat) {
            px = Math.floorMod(px, image.width)
            py = Math.floorMod(py, image.height)
        } else {
            px = px.coerceIn(0, image.width - 1)
            py = py.coerceIn(0, image.height - 1)
        }
        return image.getPixel(px, py)
    }

    private fun channel(argb: Int, shift: Int) = ((argb ushr shift) and 0xFF) / 255.0

    private fun shade(u: Double, v: Double, t: Double, back: NativeImage, front: NativeImage): Int {
        val uvx = u * 2.0 - 1.0
        val uvy = v * 2.0 - 1.0
        val r = sqrt(uvx * uvx + uvy * uvy)
        val angle = atan2(uvy, uvx)
        val dirX = cos(angle)
        val dirY = sin(angle)

        val swirlFast = angle + (1.0 - r) * (1.8 + sin(t * 0.7) * 0.4) + t * 0.35
        val rippleInner = sin(r * 14.0 - t * 3.0) * 0.04 * (1.0 - r)

        val swirlSlow = angle + (1.0 - r) * 0.9 + t * 0.12
        val edgeFactor = smoothstep(0.45, 0.95, r)

        val slow1 = swirlSlow
        val slow2 = swirlSlow * 2.0
        val slow3 = swirlSlow * 3.0
        val slow4 = swirlSlow * 4.0

        val bentPhase = r * 18.0 - slow3 - t * 1.1
        var rippleOuter = sin(bentPhase) * 0.035 * edgeFactor
        rippleOuter += sin(r * 9.0 + slow1 - t * 0.55) * 0.02 * edgeFactor
        rippleOuter += sin(r * 11.0 - slow2 - t * 0.8) * 0.012 * edgeFactor

        val rWarp = r + rippleOuter

        val radius = 0.92
        val circle = 1.0 - smoothstep(radius - 0.10, radius, rWarp)
        if (circle < 0.001) return 0

        val ripple = rippleInner + rippleOuter * 0.35
        val warpedX = cos(swirlFast) * (r + ripple)
        val warpedY = sin(swirlFast) * (r + ripple)
        val tuvX = warpedX * 0.5 + 0.5
        val tuvY = warpedY * 0.5 + 0.5

        val shift = noise(tuvX * 6.0 + t, tuvY * 6.0 + t) * 0.03
        val backColor = sample(back, tuvX + shift, tuvY + shift, false)
        val frontColor = sample(front, tuvX * 1.4 + t * 0.05, tuvY * 1.4 - t * 0.03, true)

        val n = noise(warpedX * 5.0 + t * 0.5, warpedY * 5.0 + t * 0.5)
        val energy = smoothstep(0.65, 0.95, n + 1.0) * (1.0 - r)

        var rim = smoothstep(0.50, 0.90, rWarp) * smoothstep(1.02, 0.78, rWarp)
        var rimWave = 0.5 + 0.5 * sin(slow4 + t * 0.8)
        rimWave = mix(1.0, rimWave, edgeFactor)
        val rimBend = 0.5 + 0.5 * sin(r * 12.0 - slow2 - t * 0.85)
        rim *= (rim * rimWave * mix(1.0, rimBend, 0.65)).pow(1.15)

        val tintR = ((TINT shr 16) and 0xFF) / 255.0
        val tintG = ((TINT shr 8) and 0xFF) / 255.0
        val tintB = (TINT and 0xFF) / 255.0

        val mixAmount = 0.45 + energy * 0.35
        val brightness = 0.7 + energy * 1.2
        val rimNoise = noise(dirX * (2.0 + r * 4.0) + t * 0.15, dirY * (2.0 + r * 4.0) + t * 0.15)

        fun component(shiftBits: Int, tint: Double): Double {
            var c = mix(channel(backColor, shiftBits), channel(frontColor, shiftBits), mixAmount)
            c *= tint * brightness
            c += tint * rim * 1.55
            c += energy * 0.25
            c += tint * rim * rimNoise * 0.45
            return c.coerceIn(0.0, 1.0)
        }

        val alpha = (circle * (0.55 + energy * 0.35 + rim * 0.5)).coerceIn(0.0, 1.0)
        if (alpha < 0.4) return 0

        val red = (component(16, tintR) * 255.0 + 0.5).toInt()
        val green = (component(8, tintG) * 255.0 + 0.5).toInt()
        val blue = (component(0, tintB) * 255.0 + 0.5).toInt()
        return ((alpha * 255.0 + 0.5).toInt() shl 24) or (red shl 16) or (green shl 8) or blue
    }
}

class TimePortalRenderSate : BlockEntityRenderState() {
    var portalTime: Int = 0
    var gameTime: Double = 0.0
    var facing: Direction = Direction.NORTH
}