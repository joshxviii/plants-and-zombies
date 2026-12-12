package joshxviii.plantz.entity

import joshxviii.plantz.TrailParticleOptions
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.Vec3

data class TrailEffect(
    val width: Float = 0.35f,
    val color: Int = 0xFFFFFF,
    val lifetime: Int = 10,
    val deadzone: Float = 0.09f
) {
    fun emit(entity: Entity, widthScale: Float = 1f, yOffset: Double = entity.bbHeight * 0.5) {
        val level = entity.level()
        if (!level.isClientSide) return

        val from = Vec3(entity.xOld, entity.yOld + yOffset, entity.zOld)
        val to = Vec3(entity.x, entity.y + yOffset, entity.z)
        if (from.distanceToSqr(to) < deadzone * deadzone) return

        level.addParticle(
            TrailParticleOptions(to, color, width * widthScale, lifetime.coerceAtLeast(1)),
            from.x, from.y, from.z,
            0.0, 0.0, 0.0
        )
    }
}
