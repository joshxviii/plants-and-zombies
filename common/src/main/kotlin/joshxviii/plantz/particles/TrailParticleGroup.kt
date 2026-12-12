package joshxviii.plantz.particles

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import joshxviii.plantz.pazResource
import net.minecraft.client.Camera
import net.minecraft.client.particle.ParticleEngine
import net.minecraft.client.particle.ParticleGroup
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.culling.Frustum
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState
import net.minecraft.world.phys.Vec3
import kotlin.math.sqrt

/**
 * Renders every [TrailParticle] as one camera-facing quad.
 *
 * Segments of a trail are spawned one per tick, so segment N's tail is segment N-1's head. A segment's head is sized
 * for its own age and its tail for its age + 1, which makes neighbouring segments meet and the trail taper smoothly.
 */
class TrailParticleGroup(engine: ParticleEngine) : ParticleGroup<TrailParticle>(engine) {
    companion object {
        val TRAIL = RenderType.create(
            "trail",
            RenderSetup.builder(RenderPipelines.BEACON_BEAM_TRANSLUCENT)
                .withTexture("Sampler0", pazResource("textures/particle/trail.png"))
                .createRenderSetup()
        )
        private const val FULL_BRIGHT = 15728880
    }

    private class Segment(
        val start: Vec3, val end: Vec3,
        val headScale: Float, val tailScale: Float,
        val width: Float, val color: Int
    )

    override fun extractRenderState(frustum: Frustum, camera: Camera, partialTickTime: Float): ParticleGroupRenderState {
        val cameraPos = camera.position()
        val segments = ArrayList<Segment>(particles.size)
        for (p in particles) {
            if (!p.isAlive) continue
            val age = p.ageTicks + partialTickTime
            val life = p.lifeTicks.toFloat()
            val head = (1f - age / life).coerceIn(0f, 1f)
            val tail = (1f - (age + 1f) / life).coerceIn(0f, 1f)
            if (head <= 0f) continue
            segments.add(Segment(p.startPos.subtract(cameraPos), p.endPos.subtract(cameraPos), head, tail, p.width, p.color))
        }
        return State(segments)
    }

    private class State(val segments: List<Segment>) : ParticleGroupRenderState {
        override fun submit(collector: SubmitNodeCollector, camera: CameraRenderState) {
            if (segments.isEmpty()) return
            collector.submitCustomGeometry(PoseStack(), TRAIL) { _, buffer ->
                for (s in segments) drawSegment(buffer, s)
            }
        }

        private fun drawSegment(buffer: VertexConsumer, s: Segment) {
            // positions are camera-relative, so the midpoint doubles as the view direction
            val dx = s.end.x - s.start.x
            val dy = s.end.y - s.start.y
            val dz = s.end.z - s.start.z
            val vx = (s.start.x + s.end.x) * 0.5
            val vy = (s.start.y + s.end.y) * 0.5
            val vz = (s.start.z + s.end.z) * 0.5
            var sx = dy * vz - dz * vy
            var sy = dz * vx - dx * vz
            var sz = dx * vy - dy * vx
            val len = sqrt(sx * sx + sy * sy + sz * sz)
            if (len < 1.0E-6) return
            sx /= len; sy /= len; sz /= len

            val r = ((s.color shr 16) and 0xFF) / 255f
            val g = ((s.color shr 8) and 0xFF) / 255f
            val b = (s.color and 0xFF) / 255f

            val hh = s.width * 0.5 * s.headScale
            val th = s.width * 0.5 * s.tailScale

            // front and back faces, so culling can't hide the ribbon
            vertex(buffer, s.end.x - sx * hh, s.end.y - sy * hh, s.end.z - sz * hh, r, g, b, s.headScale, 0f, 0f)
            vertex(buffer, s.end.x + sx * hh, s.end.y + sy * hh, s.end.z + sz * hh, r, g, b, s.headScale, 1f, 0f)
            vertex(buffer, s.start.x + sx * th, s.start.y + sy * th, s.start.z + sz * th, r, g, b, s.tailScale, 1f, 1f)
            vertex(buffer, s.start.x - sx * th, s.start.y - sy * th, s.start.z - sz * th, r, g, b, s.tailScale, 0f, 1f)

            vertex(buffer, s.end.x + sx * hh, s.end.y + sy * hh, s.end.z + sz * hh, r, g, b, s.headScale, 1f, 0f)
            vertex(buffer, s.end.x - sx * hh, s.end.y - sy * hh, s.end.z - sz * hh, r, g, b, s.headScale, 0f, 0f)
            vertex(buffer, s.start.x - sx * th, s.start.y - sy * th, s.start.z - sz * th, r, g, b, s.tailScale, 0f, 1f)
            vertex(buffer, s.start.x + sx * th, s.start.y + sy * th, s.start.z + sz * th, r, g, b, s.tailScale, 1f, 1f)
        }

        private fun vertex(
            buffer: VertexConsumer,
            x: Double, y: Double, z: Double,
            r: Float, g: Float, b: Float, a: Float,
            u: Float, v: Float
        ) {
            buffer.addVertex(x.toFloat(), y.toFloat(), z.toFloat())
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setUv1(0, 0)
                .setNormal(0f, 1f, 0f)
                .setLight(FULL_BRIGHT)
        }
    }
}
