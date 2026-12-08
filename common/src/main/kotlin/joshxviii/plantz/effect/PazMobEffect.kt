package joshxviii.plantz.effect

import net.minecraft.core.particles.ParticleOptions
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity

abstract class PazMobEffect : MobEffect {
    constructor(category: MobEffectCategory, color: Int) : super(category, color)
    constructor(category: MobEffectCategory, color: Int, particleOptions: ParticleOptions) : super(category, color, particleOptions)

    open fun onEffectAdded(effectInstance: MobEffectInstance, entity: LivingEntity) {}
    open fun onEffectStarted(effectInstance: MobEffectInstance, entity: LivingEntity) {}
    open fun onEffectRemoved(effectInstance: MobEffectInstance, entity: LivingEntity) {}
}
