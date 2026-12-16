package joshxviii.plantz.particles

import joshxviii.plantz.client.PazParticles
import joshxviii.plantz.TrailParticleOptions
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.particle.Particle
import net.minecraft.client.particle.ParticleProvider
import net.minecraft.client.particle.ParticleRenderType
import net.minecraft.util.RandomSource
import net.minecraft.world.phys.Vec3

class TrailParticle private constructor(
    level: ClientLevel,
    x: Double, y: Double, z: Double,
    val endPos: Vec3,
    val width: Float,
    val color: Int,
    life: Int
) : Particle(level, x, y, z) {
    val startPos: Vec3 = Vec3(x, y, z)
    val ageTicks: Int get() = age
    val lifeTicks: Int get() = lifetime

    init {
        lifetime = life
        hasPhysics = false
    }

    override fun getGroup(): ParticleRenderType = PazParticles.TRAIL

    class Provider : ParticleProvider<TrailParticleOptions> {
        override fun createParticle(
            options: TrailParticleOptions,
            level: ClientLevel,
            x: Double, y: Double, z: Double,
            vx: Double, vy: Double, vz: Double,
            random: RandomSource
        ): Particle = TrailParticle(level, x, y, z, options.targetPos, options.width, options.color, options.lifeTime)
    }
}
