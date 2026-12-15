package joshxviii.plantz.entity.plant

import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazDamageTypes
import joshxviii.plantz.PazSounds
import joshxviii.plantz.entity.plant.ExplosivePlant.Companion.scaledExplosion
import net.minecraft.core.Holder
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.util.random.WeightedList
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.Level

class ExplodeONut(type: EntityType<out Plant>, level: Level) : WallNut(type, level) {

    override fun tickDeath() {
        if (lastDamageSource?.directEntity != null && deathTime == 0) explode()
        else super.tickDeath()
    }

    override fun doPush(entity: Entity) {
        super.doPush(entity)
        if (rolling && entity !is Plant) explode()
    }

    override fun causeFallDamage(fallDistance: Double, damageModifier: Float, damageSource: DamageSource): Boolean {
        val result = super.causeFallDamage(fallDistance, damageModifier, damageSource)
        if (rolling && fallDistance > 12.0) explode()
        return result
    }

    fun explode(
        radius: Float = 4.0f,
        sound: Holder.Reference<SoundEvent> = PazSounds.PLANT_EXPLODE,
        damageType: ResourceKey<DamageType> = PazDamageTypes.PLANT_EXPLODE
    ) {
        val level = level() as? ServerLevel ?: return
        detonateBlast(
            radius = radius,
            damage = getAttributeValue(Attributes.ATTACK_DAMAGE).toFloat(),
            damageType = damageType,
        )
        level.playSound(null, x, y, z, sound.value(), SoundSource.BLOCKS, 4f, 0.7f)
        scaledExplosion()
        restorePumpkinFromArmor()
        discard()
    }
}
